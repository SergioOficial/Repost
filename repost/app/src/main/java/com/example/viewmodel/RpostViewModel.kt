package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.PreferencesRepository
import com.example.data.RpostRepository
import com.example.model.AccountType
import com.example.model.BadgeHistoryItem
import com.example.model.Comment
import com.example.model.FollowRecord
import com.example.model.HashtagInfo
import com.example.model.MediaType
import com.example.model.NotificationItem
import com.example.model.Post
import com.example.model.PostDraft
import com.example.model.PublicProfile
import com.example.model.ReportReason
import com.example.model.RpostCategories
import com.example.model.RpostLanguage
import com.example.model.StatsProfessional
import com.example.model.TranslationUiState
import com.example.model.UserPrivate
import com.example.model.WhoCanReply
import com.example.model.WhoCanView
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface UsernameAvailability {
    data object Idle : UsernameAvailability
    data object Checking : UsernameAvailability
    data object Available : UsernameAvailability
    data object Taken : UsernameAvailability
    data class Invalid(val reason: String) : UsernameAvailability
}

@OptIn(ExperimentalCoroutinesApi::class)
class RpostViewModel(
    private val repository: RpostRepository,
    private val aiRepository: AiRepository,
    private val preferencesRepository: PreferencesRepository,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "RpostViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error in RpostViewModel", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Error al cargar datos"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    val userPrivateState: StateFlow<UiState<UserPrivate?>> =
        repository.observeUserPrivate(currentUserId).toUiStateFlow()

    val currentProfileState: StateFlow<UiState<PublicProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow()

    val profilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observeDiscoverableProfiles().toUiStateFlow()

    val feedPostsState: StateFlow<UiState<List<Post>>> =
        repository.observeFeedPosts().toUiStateFlow()

    val ownPostsState: StateFlow<UiState<List<Post>>> =
        repository.observeOwnPosts(currentUserId).toUiStateFlow()

    val hashtagsState: StateFlow<UiState<List<HashtagInfo>>> =
        repository.observeHashtags().toUiStateFlow()

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow()

    val followingRecords: StateFlow<List<FollowRecord>> =
        repository.observeFollowsForUser(currentUserId)
            .catch { error ->
                if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) {
                    throw error
                }
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val followerRecords: StateFlow<List<FollowRecord>> =
        repository.observeFollowersForUser(currentUserId)
            .catch { error ->
                if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) {
                    throw error
                }
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val likedTargetIds: StateFlow<Set<String>> =
        repository.observeUserLikes(currentUserId)
            .map { list -> list.map { it.targetId }.toSet() }
            .catch { error ->
                if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) {
                    throw error
                }
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val professionalStats: StateFlow<StatsProfessional?> =
        repository.observeProfessionalStats(currentUserId)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val badgeHistory: StateFlow<List<BadgeHistoryItem>> =
        repository.observeBadgeHistory(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val darkTheme: StateFlow<Boolean> =
        preferencesRepository.darkThemeFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), true)

    val savedDraft: StateFlow<PostDraft> =
        preferencesRepository.draftFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PostDraft())

    // Active Post Detail & Comments
    private val _selectedPostId = MutableStateFlow<String?>(null)
    val commentsState: StateFlow<UiState<List<Comment>>> = _selectedPostId
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(postId)
        }
        .toUiStateFlow(UiState.Success(emptyList()))

    // Translation state keyed by postId
    private val _translations = MutableStateFlow<Map<String, TranslationUiState>>(emptyMap())
    val translations: StateFlow<Map<String, TranslationUiState>> = _translations.asStateFlow()

    // Poll voted cache
    private val _votedPolls = MutableStateFlow<Set<String>>(emptySet())
    val votedPolls: StateFlow<Set<String>> = _votedPolls.asStateFlow()

    // Username check state during registration
    private val _usernameAvailability = MutableStateFlow<UsernameAvailability>(UsernameAvailability.Idle)
    val usernameAvailability: StateFlow<UsernameAvailability> = _usernameAvailability.asStateFlow()

    // Busy & feedback states
    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _aiReplyingPostId = MutableStateFlow<String?>(null)
    val aiReplyingPostId: StateFlow<String?> = _aiReplyingPostId.asStateFlow()

    private val _isAiPosting = MutableStateFlow(false)
    val isAiPosting: StateFlow<Boolean> = _isAiPosting.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureOfficialAccountsAndStarterFeed()
        }
    }

    fun maybeAutoPublishRpostAiPost(
        preferredLanguage: RpostLanguage,
        interestCategories: List<String>,
        currentPosts: List<Post>
    ) {
        if (_isAiPosting.value) return
        viewModelScope.launch {
            val lastAt = preferencesRepository.lastAiPostAtMsFlow.first()
            val now = System.currentTimeMillis()
            val cooldownMs = 3 * 60_000L // Publish fresh @RpostAi post every 3 minutes of active feed use
            if (now - lastAt < cooldownMs) return@launch
            publishRpostAiPostInternal(preferredLanguage, interestCategories, currentPosts, showFeedback = false)
        }
    }

    fun triggerRpostAiPostNow(
        preferredLanguage: RpostLanguage,
        interestCategories: List<String>,
        currentPosts: List<Post>
    ) {
        if (_isAiPosting.value) return
        viewModelScope.launch {
            publishRpostAiPostInternal(preferredLanguage, interestCategories, currentPosts, showFeedback = true)
        }
    }

    private suspend fun publishRpostAiPostInternal(
        preferredLanguage: RpostLanguage,
        interestCategories: List<String>,
        currentPosts: List<Post>,
        showFeedback: Boolean
    ) {
        _isAiPosting.value = true
        try {
            val pool = interestCategories.ifEmpty { RpostCategories.generalCategories }
            val chosenCategory = pool.random()
            val recentAiTexts = currentPosts
                .filter { it.authorId == com.example.model.OfficialIds.RPOST_AI }
                .take(4)
                .map { it.content }

            aiRepository.generateRpostAiPost(
                preferredLanguage = preferredLanguage,
                chosenCategory = chosenCategory,
                recentPostContents = recentAiTexts
            ).onSuccess { generated ->
                repository.publishRpostAiPost(
                    content = generated,
                    language = preferredLanguage,
                    category = chosenCategory
                ).onSuccess {
                    preferencesRepository.setLastAiPostAtMs(System.currentTimeMillis())
                    if (showFeedback) {
                        _snackbarMessage.value = "@RpostAi publicó una nueva actualización"
                    }
                }.onFailure { err ->
                    if (showFeedback) {
                        _snackbarMessage.value = err.localizedMessage ?: "No se pudo publicar con @RpostAi"
                    }
                }
            }.onFailure { err ->
                if (showFeedback) {
                    _snackbarMessage.value = err.localizedMessage ?: "@RpostAi no pudo generar la publicación"
                }
            }
        } finally {
            _isAiPosting.value = false
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectPostForDetail(postId: String?) {
        _selectedPostId.value = postId
        if (!postId.isNullOrBlank()) {
            viewModelScope.launch {
                if (repository.hasUserVotedPoll(postId)) {
                    _votedPolls.update { it + postId }
                }
            }
        }
    }

    fun checkPollVoteStatus(postId: String) {
        if (postId in _votedPolls.value) return
        viewModelScope.launch {
            if (repository.hasUserVotedPoll(postId)) {
                _votedPolls.update { it + postId }
            }
        }
    }

    fun checkUsername(username: String) {
        val clean = username.trim()
        if (clean.length < 3) {
            _usernameAvailability.value = UsernameAvailability.Invalid("Mínimo 3 caracteres")
            return
        }
        if (!clean.matches(Regex("^[a-zA-Z0-9_]{3,30}$"))) {
            _usernameAvailability.value = UsernameAvailability.Invalid("Solo letras, números y _ (sin espacios)")
            return
        }
        viewModelScope.launch {
            _usernameAvailability.value = UsernameAvailability.Checking
            repository.isUsernameAvailable(clean)
                .onSuccess { available ->
                    _usernameAvailability.value =
                        if (available) UsernameAvailability.Available else UsernameAvailability.Taken
                }
                .onFailure {
                    _usernameAvailability.value = UsernameAvailability.Invalid("No se pudo verificar")
                }
        }
    }

    fun isAgeAtLeast13(birthDateIso: String): Boolean {
        val parts = birthDateIso.split("-")
        if (parts.size != 3) return false
        val year = parts[0].toIntOrNull() ?: return false
        val month = parts[1].toIntOrNull() ?: return false
        val day = parts[2].toIntOrNull() ?: return false
        if (month !in 1..12 || day !in 1..31 || year < 1900) return false

        val now = Calendar.getInstance()
        var age = now.get(Calendar.YEAR) - year
        val currentMonth = now.get(Calendar.MONTH) + 1
        val currentDay = now.get(Calendar.DAY_OF_MONTH)
        if (currentMonth < month || (currentMonth == month && currentDay < day)) {
            age--
        }
        return age >= 13
    }

    fun completeOnboarding(
        username: String,
        displayName: String,
        bio: String,
        birthDateIso: String,
        avatarUri: String,
        accountType: AccountType = AccountType.USER,
        defaultLanguage: RpostLanguage,
        interestCategories: List<String>,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (!isAgeAtLeast13(birthDateIso)) {
            _snackbarMessage.value = "Debes tener al menos 13 años para registrarte en RPOST."
            onDone(false)
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            var ok = false
            repository.completeRegistration(
                username = username,
                displayName = displayName,
                bio = bio,
                birthDateIso = birthDateIso,
                avatarUri = avatarUri,
                accountType = accountType,
                defaultLanguage = defaultLanguage,
                interestCategories = interestCategories
            ).onSuccess {
                ok = true
                _snackbarMessage.value = "¡Bienvenido a RPOST! Ya sigues a @RpostOficial."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "No se pudo completar el registro."
            }
            _isSubmitting.value = false
            onDone(ok)
        }
    }

    // --- Auto-Translation with Firestore Cache ---

    fun maybeAutoTranslate(post: Post, userPrefs: UserPrivate?) {
        val prefs = userPrefs ?: return
        if (!prefs.autoTranslateEnabled) return
        val sourceLang = RpostLanguage.fromCode(post.language)
        val targetLang = RpostLanguage.fromCode(prefs.defaultLanguage)
        if (sourceLang == targetLang) return
        if (prefs.understoodLanguages.any { it.equals(sourceLang.code, ignoreCase = true) }) return

        val existing = _translations.value[post.id]
        if (existing != null && (existing.isTranslating || existing.translatedText != null || existing.showingOriginal)) {
            return
        }
        translatePost(post, targetLang, forceTranslate = true)
    }

    fun togglePostTranslation(post: Post, targetLanguage: RpostLanguage) {
        val current = _translations.value[post.id]
        if (current?.translatedText != null) {
            _translations.update { map ->
                map + (post.id to current.copy(showingOriginal = !current.showingOriginal))
            }
        } else {
            translatePost(post, targetLanguage, forceTranslate = true)
        }
    }

    private fun translatePost(post: Post, targetLanguage: RpostLanguage, forceTranslate: Boolean) {
        if (!forceTranslate) return
        val sourceLang = RpostLanguage.fromCode(post.language)
        if (sourceLang == targetLanguage) return

        viewModelScope.launch {
            _translations.update { map ->
                map + (post.id to TranslationUiState(
                    sourceLanguage = sourceLang,
                    targetLanguage = targetLanguage,
                    isTranslating = true
                ))
            }

            // 1. Check Firestore translation cache first
            val cached = repository.getCachedTranslation(post.id, targetLanguage.code)
            if (!cached.isNullOrBlank()) {
                _translations.update { map ->
                    map + (post.id to TranslationUiState(
                        translatedText = cached,
                        sourceLanguage = sourceLang,
                        targetLanguage = targetLanguage,
                        isTranslating = false,
                        showingOriginal = false
                    ))
                }
                return@launch
            }

            // 2. Call Firebase AI Logic Gemini model and store in cache
            aiRepository.translateText(post.content, sourceLang, targetLanguage)
                .onSuccess { translated ->
                    repository.saveCachedTranslation(
                        postId = post.id,
                        sourceLanguageCode = sourceLang.code,
                        targetLanguageCode = targetLanguage.code,
                        translatedText = translated
                    )
                    _translations.update { map ->
                        map + (post.id to TranslationUiState(
                            translatedText = translated,
                            sourceLanguage = sourceLang,
                            targetLanguage = targetLanguage,
                            isTranslating = false,
                            showingOriginal = false
                        ))
                    }
                }
                .onFailure { err ->
                    _translations.update { map ->
                        map + (post.id to TranslationUiState(
                            sourceLanguage = sourceLang,
                            targetLanguage = targetLanguage,
                            isTranslating = false,
                            errorMessage = err.localizedMessage ?: "Error al traducir"
                        ))
                    }
                }
        }
    }

    // --- Post Creation & Drafts ---

    fun publishPost(
        author: PublicProfile,
        content: String,
        language: RpostLanguage,
        category: String,
        isPromotion: Boolean,
        externalLink: String,
        mediaUrls: List<String>,
        mediaType: MediaType,
        pollOptions: List<String>,
        pollDurationHours: Int,
        quotedPost: Post?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.createPost(
                author = author,
                content = content,
                language = language,
                category = category,
                isPromotion = isPromotion,
                externalLink = externalLink,
                mediaUrls = mediaUrls,
                mediaType = mediaType,
                pollOptions = pollOptions,
                pollDurationHours = pollDurationHours,
                quotedPost = quotedPost
            ).onSuccess {
                preferencesRepository.clearDraft()
                _snackbarMessage.value = "Publicación enviada"
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Error al publicar"
            }
            _isSubmitting.value = false
        }
    }

    fun saveDraft(draft: PostDraft) {
        viewModelScope.launch {
            preferencesRepository.saveDraft(draft)
            _snackbarMessage.value = "Borrador guardado"
        }
    }

    fun clearDraft() {
        viewModelScope.launch {
            preferencesRepository.clearDraft()
        }
    }

    // --- Post & Comment Interactions ---

    fun togglePostLike(post: Post, actor: PublicProfile) {
        val liked = post.id in likedTargetIds.value
        viewModelScope.launch {
            repository.togglePostLike(post, actor, liked)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Error en Me gusta" }
        }
    }

    fun toggleCommentLike(postId: String, comment: Comment, actor: PublicProfile) {
        val liked = comment.id in likedTargetIds.value
        viewModelScope.launch {
            repository.toggleCommentLike(postId, comment, actor, liked)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Error en Me gusta" }
        }
    }

    fun submitComment(
        post: Post,
        parentCommentId: String,
        content: String,
        actor: PublicProfile,
        preferredLanguage: RpostLanguage,
        onPosted: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.addComment(post, parentCommentId, content, actor)
                .onSuccess { newCommentId ->
                    onPosted()
                    // Trigger @RpostAi automated response if mentioned
                    if (content.lowercase(Locale.ROOT).contains("@rpostai")) {
                        _aiReplyingPostId.value = post.id
                        aiRepository.generateRpostAiReply(
                            postAuthor = post.authorUsername,
                            postContent = post.content,
                            userQuestion = content,
                            preferredLanguage = preferredLanguage
                        ).onSuccess { aiReply ->
                            repository.postRpostAiReply(post, newCommentId, aiReply)
                        }.onFailure { err ->
                            _snackbarMessage.value = "@RpostAi no pudo responder: ${err.localizedMessage ?: "error"}"
                        }
                        _aiReplyingPostId.value = null
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Error al comentar"
                }
            _isSubmitting.value = false
        }
    }

    fun pinComment(postId: String, comment: Comment) {
        viewModelScope.launch {
            repository.pinComment(postId, comment)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "No se pudo fijar" }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(postId, commentId)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "No se pudo eliminar" }
        }
    }

    fun voteInPoll(post: Post, optionIndex: Int) {
        viewModelScope.launch {
            repository.voteInPoll(post, optionIndex)
                .onSuccess {
                    _votedPolls.update { it + post.id }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "No se pudo registrar tu voto"
                }
        }
    }

    fun sharePost(post: Post, actor: PublicProfile) {
        viewModelScope.launch {
            repository.recordShare(post, actor)
                .onSuccess { _snackbarMessage.value = "Publicación compartida" }
        }
    }

    fun toggleFollow(currentProfile: PublicProfile, targetProfile: PublicProfile) {
        val isFollowing = followingRecords.value.any { it.followingId == targetProfile.userId }
        viewModelScope.launch {
            repository.toggleFollow(currentProfile, targetProfile, isFollowing)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Error al actualizar seguimiento" }
        }
    }

    fun submitReport(postId: String, reason: ReportReason, details: String) {
        viewModelScope.launch {
            repository.submitReport(postId, reason, details)
                .onSuccess { _snackbarMessage.value = "Reporte enviado. Gracias por cuidar RPOST." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "No se pudo enviar el reporte" }
        }
    }

    // --- Settings, Theme, Account Type, Languages ---

    fun toggleDarkTheme(enabled: Boolean, userPrivate: UserPrivate?) {
        viewModelScope.launch {
            preferencesRepository.setDarkTheme(enabled)
            if (userPrivate != null) {
                repository.updateLanguageAndFeedPreferences(
                    defaultLanguage = RpostLanguage.fromCode(userPrivate.defaultLanguage),
                    understoodLanguages = userPrivate.understoodLanguages,
                    autoTranslateEnabled = userPrivate.autoTranslateEnabled,
                    interestCategories = userPrivate.interestCategories,
                    darkTheme = enabled
                )
            }
        }
    }

    fun updateProfile(currentProfile: PublicProfile, displayName: String, bio: String, avatarUri: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.updateProfileDetails(currentProfile, displayName, bio, avatarUri)
                .onSuccess {
                    _snackbarMessage.value = "Perfil actualizado"
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Error al guardar perfil" }
            _isSubmitting.value = false
        }
    }

    fun switchAccountType(currentProfile: PublicProfile, targetType: AccountType) {
        viewModelScope.launch {
            repository.switchAccountType(currentProfile, targetType)
                .onSuccess {
                    _snackbarMessage.value = if (targetType == AccountType.PROFESSIONAL) {
                        "Cuenta cambiada a Profesional (1000 caracteres y estadísticas activas)"
                    } else {
                        "Cuenta cambiada a Usuario estándar"
                    }
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Error al cambiar tipo de cuenta" }
        }
    }

    fun updatePrivacy(whoCanReply: WhoCanReply, whoCanView: WhoCanView, likesPublic: Boolean) {
        viewModelScope.launch {
            repository.updatePrivacySettings(whoCanReply, whoCanView, likesPublic)
                .onSuccess { _snackbarMessage.value = "Privacidad guardada" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Error al guardar privacidad" }
        }
    }

    fun updatePreferences(
        defaultLanguage: RpostLanguage,
        understoodLanguages: List<String>,
        autoTranslateEnabled: Boolean,
        interestCategories: List<String>,
        darkTheme: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            preferencesRepository.setDarkTheme(darkTheme)
            repository.updateLanguageAndFeedPreferences(
                defaultLanguage = defaultLanguage,
                understoodLanguages = understoodLanguages,
                autoTranslateEnabled = autoTranslateEnabled,
                interestCategories = interestCategories,
                darkTheme = darkTheme
            ).onSuccess {
                _translations.value = emptyMap() // Re-evaluate translations with new preferences
                _snackbarMessage.value = "Preferencias guardadas"
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Error al guardar preferencias"
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead(list: List<NotificationItem>) {
        viewModelScope.launch {
            repository.markAllNotificationsRead(list)
        }
    }
}
