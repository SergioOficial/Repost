package com.example.data

import android.util.Log
import com.example.model.RpostLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "RpostAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiRepository {

    private fun buildTranslatorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are a precise social media translator for RPOST. " +
                        "Translate the user's post naturally into the requested target language. " +
                        "Preserve all #hashtags, @mentions, emojis, and URLs intact. " +
                        "Output ONLY the translated text with zero explanations or quotes."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun buildAssistantModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are @RpostAi, the official AI assistant inside the RPOST social network. " +
                        "A user mentioned you in a comment thread to ask a question about a post. " +
                        "Answer clearly, concisely, and helpfully in the same language as the user's question. " +
                        "Keep replies under 420 characters, friendly, and directly grounded in the post context."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTranslator by lazy {
        buildTranslatorModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackTranslator by lazy {
        buildTranslatorModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryAssistant by lazy {
        buildAssistantModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackAssistant by lazy {
        buildAssistantModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun translateText(
        text: String,
        sourceLanguage: RpostLanguage,
        targetLanguage: RpostLanguage
    ): Result<String> {
        return try {
            val prompt = "Source language: ${sourceLanguage.nativeName} (${sourceLanguage.code})\n" +
                "Target language: ${targetLanguage.nativeName} (${targetLanguage.code})\n" +
                "Post text:\n$text"

            val translated = runWithFallback(primaryTranslator, fallbackTranslator) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }

            if (translated.isBlank()) {
                Result.failure(IllegalStateException("El traductor devolvió una respuesta vacía."))
            } else {
                Result.success(translated)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out", e)
            Result.failure(Exception("Tiempo de espera agotado al traducir. Intenta de nuevo."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateRpostAiReply(
        postAuthor: String,
        postContent: String,
        userQuestion: String,
        preferredLanguage: RpostLanguage
    ): Result<String> {
        return try {
            val prompt = "Original post by @$postAuthor:\n\"$postContent\"\n\n" +
                "User comment mentioning @RpostAi:\n\"$userQuestion\"\n\n" +
                "Default user language: ${preferredLanguage.nativeName}. Reply in the language of the user comment."

            val reply = runWithFallback(primaryAssistant, fallbackAssistant) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }

            if (reply.isBlank()) {
                Result.failure(IllegalStateException("@RpostAi no pudo generar una respuesta."))
            } else {
                Result.success(reply.take(980))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "@RpostAi reply timed out", e)
            Result.failure(Exception("Tiempo de espera agotado al consultar a @RpostAi."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "@RpostAi reply failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateRpostAiPost(
        preferredLanguage: RpostLanguage,
        chosenCategory: String,
        recentPostContents: List<String>
    ): Result<String> {
        return try {
            val avoidBlock = if (recentPostContents.isEmpty()) "" else {
                "Avoid repeating these recent posts:\n" +
                    recentPostContents.take(4).joinToString("\n") { "- ${it.take(120)}" }
            }
            val prompt = "Write one original, engaging micro-post for RPOST as @RpostAi.\n" +
                "Category: $chosenCategory\n" +
                "Language: ${preferredLanguage.nativeName} (${preferredLanguage.code})\n" +
                "Rules: Under 240 characters, include 1 or 2 relevant lowercase #hashtags, no quotes around the post, no preamble.\n" +
                avoidBlock

            val generated = runWithFallback(primaryAssistant, fallbackAssistant) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }

            if (generated.isBlank()) {
                Result.failure(IllegalStateException("@RpostAi no generó contenido."))
            } else {
                Result.success(generated.take(280))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "@RpostAi post generation timed out", e)
            Result.failure(Exception("Tiempo de espera agotado al generar publicación de @RpostAi."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "@RpostAi post generation failed", e)
            Result.failure(e)
        }
    }
}
