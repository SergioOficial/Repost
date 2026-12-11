package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PostDraft
import com.example.model.RpostLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rpostDataStore: DataStore<Preferences> by preferencesDataStore(name = "rpost_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LAST_AI_POST_AT_MS = longPreferencesKey("last_ai_post_at_ms")
        val DRAFT_CONTENT = stringPreferencesKey("draft_content")
        val DRAFT_CATEGORY = stringPreferencesKey("draft_category")
        val DRAFT_LINK = stringPreferencesKey("draft_link")
        val DRAFT_LANGUAGE = stringPreferencesKey("draft_language")
        val DRAFT_PROMOTION = booleanPreferencesKey("draft_promotion")
        val DRAFT_POLL_OPTIONS = stringPreferencesKey("draft_poll_options")
        val DRAFT_POLL_HOURS = intPreferencesKey("draft_poll_hours")
    }

    val darkThemeFlow: Flow<Boolean> = context.rpostDataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME] ?: true
    }

    val lastAiPostAtMsFlow: Flow<Long> = context.rpostDataStore.data.map { prefs ->
        prefs[Keys.LAST_AI_POST_AT_MS] ?: 0L
    }

    val draftFlow: Flow<PostDraft> = context.rpostDataStore.data.map { prefs ->
        val rawPoll = prefs[Keys.DRAFT_POLL_OPTIONS].orEmpty()
        val pollOptions = if (rawPoll.isBlank()) emptyList() else rawPoll.split("\u001F")
        PostDraft(
            content = prefs[Keys.DRAFT_CONTENT].orEmpty(),
            category = prefs[Keys.DRAFT_CATEGORY] ?: "Tecnología",
            externalLink = prefs[Keys.DRAFT_LINK].orEmpty(),
            languageCode = prefs[Keys.DRAFT_LANGUAGE] ?: RpostLanguage.ES.code,
            promotion = prefs[Keys.DRAFT_PROMOTION] ?: false,
            pollOptions = pollOptions,
            pollHours = prefs[Keys.DRAFT_POLL_HOURS] ?: 24
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.rpostDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setLastAiPostAtMs(timestampMs: Long) {
        context.rpostDataStore.edit { prefs ->
            prefs[Keys.LAST_AI_POST_AT_MS] = timestampMs
        }
    }

    suspend fun saveDraft(draft: PostDraft) {
        context.rpostDataStore.edit { prefs ->
            prefs[Keys.DRAFT_CONTENT] = draft.content
            prefs[Keys.DRAFT_CATEGORY] = draft.category
            prefs[Keys.DRAFT_LINK] = draft.externalLink
            prefs[Keys.DRAFT_LANGUAGE] = draft.languageCode
            prefs[Keys.DRAFT_PROMOTION] = draft.promotion
            prefs[Keys.DRAFT_POLL_OPTIONS] = draft.pollOptions.joinToString("\u001F")
            prefs[Keys.DRAFT_POLL_HOURS] = draft.pollHours
        }
    }

    suspend fun clearDraft() {
        context.rpostDataStore.edit { prefs ->
            prefs.remove(Keys.DRAFT_CONTENT)
            prefs.remove(Keys.DRAFT_CATEGORY)
            prefs.remove(Keys.DRAFT_LINK)
            prefs.remove(Keys.DRAFT_LANGUAGE)
            prefs.remove(Keys.DRAFT_PROMOTION)
            prefs.remove(Keys.DRAFT_POLL_OPTIONS)
            prefs.remove(Keys.DRAFT_POLL_HOURS)
        }
    }
}
