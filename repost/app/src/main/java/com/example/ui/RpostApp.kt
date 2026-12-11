package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AiRepository
import com.example.data.PreferencesRepository
import com.example.data.RpostRepository
import com.example.data.signOutUser
import com.example.model.PendingRegistrationDraft
import com.example.model.Post
import com.example.model.PublicProfile
import com.example.model.RpostLanguage
import com.example.ui.theme.RpostTheme
import com.example.viewmodel.RpostViewModel
import com.example.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

sealed interface RpostRoute {
    data object Home : RpostRoute
    data object Explore : RpostRoute
    data class Composer(val quotedPostId: String? = null) : RpostRoute
    data object Notifications : RpostRoute
    data class Profile(val userId: String) : RpostRoute
    data class PostDetail(val postId: String) : RpostRoute
    data class Hashtag(val tag: String) : RpostRoute
    data object EditProfile : RpostRoute
    data object LanguagePreferences : RpostRoute
    data object ProfessionalDashboard : RpostRoute
    data class ConnectionsList(val mode: SubListMode) : RpostRoute
}

@Composable
fun RpostAuthenticatedApp(
    currentUserId: String,
    googleEmailHint: String = "",
    googleDisplayNameHint: String = "",
    pendingDraft: PendingRegistrationDraft? = null,
    onConsumePendingDraft: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: RpostViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                RpostViewModel(
                    repository = RpostRepository(db),
                    aiRepository = AiRepository(),
                    preferencesRepository = PreferencesRepository(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val userPrivateState by viewModel.userPrivateState.collectAsStateWithLifecycle()
    val currentProfileState by viewModel.currentProfileState.collectAsStateWithLifecycle()
    val usernameAvailability by viewModel.usernameAvailability.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    RpostTheme(darkTheme = darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                currentProfileState is UiState.Loading || userPrivateState is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                currentProfileState is UiState.Error -> {
                    val err = (currentProfileState as UiState.Error).message
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("No pudimos cargar tu perfil", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(16.dp))
                        OutlinedButton(onClick = {
                            signOutUser(credentialManager, scope)
                        }) {
                            Text("Cerrar sesión")
                        }
                    }
                }
                else -> {
                    val profile = (currentProfileState as? UiState.Success)?.data
                    val userPrivate = (userPrivateState as? UiState.Success)?.data

                    if (profile == null || userPrivate?.onboardingCompleted != true) {
                        var autoSubmittingDraft by remember { mutableStateOf(false) }
                        var draftAttempted by remember { mutableStateOf(false) }

                        LaunchedEffect(pendingDraft) {
                            if (pendingDraft != null && !draftAttempted) {
                                draftAttempted = true
                                autoSubmittingDraft = true
                                viewModel.completeOnboarding(
                                    username = pendingDraft.username,
                                    displayName = pendingDraft.displayName,
                                    bio = pendingDraft.bio,
                                    birthDateIso = pendingDraft.birthDateIso,
                                    avatarUri = pendingDraft.avatarUri,
                                    accountType = pendingDraft.accountType,
                                    defaultLanguage = pendingDraft.defaultLanguage,
                                    interestCategories = pendingDraft.interestCategories
                                ) { ok ->
                                    autoSubmittingDraft = false
                                    if (ok) {
                                        onConsumePendingDraft()
                                    }
                                }
                            }
                        }

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) }
                        ) { padding ->
                            Box(modifier = Modifier.padding(padding)) {
                                if (autoSubmittingDraft) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator()
                                            Spacer(Modifier.height(12.dp))
                                            Text("Creando tu cuenta en RPOST...", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                } else {
                                    OnboardingWizardScreen(
                                        initialDraft = pendingDraft,
                                        googleEmailHint = googleEmailHint,
                                        googleDisplayNameHint = googleDisplayNameHint,
                                        usernameAvailability = usernameAvailability,
                                        isSubmitting = isSubmitting,
                                        isAgeValid = viewModel::isAgeAtLeast13,
                                        onCheckUsername = viewModel::checkUsername,
                                        onCompleteRegistration = { u, d, b, birth, avatar, accType, lang, cats ->
                                            viewModel.completeOnboarding(
                                                username = u,
                                                displayName = d,
                                                bio = b,
                                                birthDateIso = birth,
                                                avatarUri = avatar,
                                                accountType = accType,
                                                defaultLanguage = lang,
                                                interestCategories = cats
                                            ) { ok ->
                                                if (ok) onConsumePendingDraft()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        LaunchedEffect(Unit) {
                            if (pendingDraft != null) {
                                onConsumePendingDraft()
                            }
                        }
                        RpostMainShell(
                            viewModel = viewModel,
                            currentProfile = profile,
                            userPrivate = userPrivate,
                            darkTheme = darkTheme,
                            snackbarHostState = snackbarHostState,
                            onSignOut = { signOutUser(credentialManager, scope) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RpostMainShell(
    viewModel: RpostViewModel,
    currentProfile: PublicProfile,
    userPrivate: com.example.model.UserPrivate?,
    darkTheme: Boolean,
    snackbarHostState: SnackbarHostState,
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    val feedPostsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val ownPostsState by viewModel.ownPostsState.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val hashtagsState by viewModel.hashtagsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val followingRecords by viewModel.followingRecords.collectAsStateWithLifecycle()
    val followerRecords by viewModel.followerRecords.collectAsStateWithLifecycle()
    val likedTargetIds by viewModel.likedTargetIds.collectAsStateWithLifecycle()
    val translations by viewModel.translations.collectAsStateWithLifecycle()
    val votedPolls by viewModel.votedPolls.collectAsStateWithLifecycle()
    val savedDraft by viewModel.savedDraft.collectAsStateWithLifecycle()
    val professionalStats by viewModel.professionalStats.collectAsStateWithLifecycle()
    val badgeHistory by viewModel.badgeHistory.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val aiReplyingPostId by viewModel.aiReplyingPostId.collectAsStateWithLifecycle()
    val isAiPosting by viewModel.isAiPosting.collectAsStateWithLifecycle()

    val publicPosts = (feedPostsState as? UiState.Success)?.data.orEmpty()
    val ownPosts = (ownPostsState as? UiState.Success)?.data.orEmpty()
    val allPosts = remember(publicPosts, ownPosts) {
        (publicPosts + ownPosts).distinctBy { it.id }
    }
    val allProfiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val allHashtags = (hashtagsState as? UiState.Success)?.data.orEmpty()
    val allNotifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = remember(allNotifications) { allNotifications.count { !it.read } }
    val followingIds = remember(followingRecords) { followingRecords.map { it.followingId }.toSet() }
    val targetLanguage = RpostLanguage.fromCode(userPrivate?.defaultLanguage)

    val backStack = remember { mutableStateListOf<RpostRoute>(RpostRoute.Home) }
    val currentRoute = backStack.lastOrNull() ?: RpostRoute.Home

    fun navigateTo(route: RpostRoute) {
        if (route == RpostRoute.Home || route == RpostRoute.Explore || route == RpostRoute.Notifications ||
            (route is RpostRoute.Profile && route.userId == currentProfile.userId && backStack.size == 1)
        ) {
            backStack.clear()
            backStack.add(route)
        } else {
            backStack.add(route)
        }
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else {
            backStack[0] = RpostRoute.Home
        }
    }

    val showBottomBar = currentRoute is RpostRoute.Home ||
        currentRoute is RpostRoute.Explore ||
        currentRoute is RpostRoute.Notifications ||
        (currentRoute is RpostRoute.Profile && currentRoute.userId == currentProfile.userId)

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentRoute is RpostRoute.Home,
        drawerContent = {
            RpostDrawerContent(
                profile = currentProfile,
                darkTheme = darkTheme,
                onToggleTheme = { enabled -> viewModel.toggleDarkTheme(enabled, userPrivate) },
                onEditProfile = {
                    scope.launch { drawerState.close() }
                    navigateTo(RpostRoute.EditProfile)
                },
                onOpenLanguagesAndFeeds = {
                    scope.launch { drawerState.close() }
                    navigateTo(RpostRoute.LanguagePreferences)
                },
                onOpenProDashboard = {
                    scope.launch { drawerState.close() }
                    navigateTo(RpostRoute.ProfessionalDashboard)
                },
                onOpenFollowers = {
                    scope.launch { drawerState.close() }
                    navigateTo(RpostRoute.ConnectionsList(SubListMode.FOLLOWERS))
                },
                onOpenFollowing = {
                    scope.launch { drawerState.close() }
                    navigateTo(RpostRoute.ConnectionsList(SubListMode.FOLLOWING))
                },
                onOpenLikes = {
                    scope.launch { drawerState.close() }
                    navigateTo(RpostRoute.ConnectionsList(SubListMode.LIKED_POSTS))
                },
                onOpenBadgeHistory = {
                    scope.launch { drawerState.close() }
                    navigateTo(RpostRoute.ConnectionsList(SubListMode.BADGE_HISTORY))
                },
                onSignOut = {
                    scope.launch { drawerState.close() }
                    onSignOut()
                }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            selected = currentRoute is RpostRoute.Home,
                            onClick = { navigateTo(RpostRoute.Home) },
                            icon = {
                                Icon(
                                    if (currentRoute is RpostRoute.Home) Icons.Rounded.Home else Icons.Outlined.Home,
                                    contentDescription = "Inicio"
                                )
                            },
                            label = { Text("Inicio") },
                            modifier = Modifier.testTag("nav_home")
                        )
                        NavigationBarItem(
                            selected = currentRoute is RpostRoute.Explore,
                            onClick = { navigateTo(RpostRoute.Explore) },
                            icon = {
                                Icon(
                                    if (currentRoute is RpostRoute.Explore) Icons.Rounded.Explore else Icons.Outlined.Explore,
                                    contentDescription = "Explorar"
                                )
                            },
                            label = { Text("Explorar") },
                            modifier = Modifier.testTag("nav_explore")
                        )
                        NavigationBarItem(
                            selected = false,
                            onClick = { navigateTo(RpostRoute.Composer()) },
                            icon = {
                                Icon(
                                    Icons.Rounded.AddCircle,
                                    contentDescription = "Crear publicación",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            label = { Text("Crear") },
                            modifier = Modifier.testTag("nav_create")
                        )
                        NavigationBarItem(
                            selected = currentRoute is RpostRoute.Notifications,
                            onClick = { navigateTo(RpostRoute.Notifications) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge { Text(unreadCount.coerceAtMost(99).toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        if (currentRoute is RpostRoute.Notifications) Icons.Rounded.Notifications else Icons.Outlined.Notifications,
                                        contentDescription = "Notificaciones"
                                    )
                                }
                            },
                            label = { Text("Alertas") },
                            modifier = Modifier.testTag("nav_notifications")
                        )
                        NavigationBarItem(
                            selected = currentRoute is RpostRoute.Profile && currentRoute.userId == currentProfile.userId,
                            onClick = { navigateTo(RpostRoute.Profile(currentProfile.userId)) },
                            icon = {
                                Icon(
                                    if (currentRoute is RpostRoute.Profile) Icons.Rounded.Person else Icons.Outlined.Person,
                                    contentDescription = "Perfil"
                                )
                            },
                            label = { Text("Perfil") },
                            modifier = Modifier.testTag("nav_profile")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                    when (currentRoute) {
                        is RpostRoute.Home -> {
                            HomeFeedScreen(
                                posts = allPosts,
                                currentProfile = currentProfile,
                                userPrivate = userPrivate,
                                followingIds = followingIds,
                                likedTargetIds = likedTargetIds,
                                votedPolls = votedPolls,
                                translations = translations,
                                darkTheme = darkTheme,
                                isAiPosting = isAiPosting,
                                onAutoPublishAiPost = {
                                    viewModel.maybeAutoPublishRpostAiPost(
                                        preferredLanguage = targetLanguage,
                                        interestCategories = userPrivate?.interestCategories.orEmpty(),
                                        currentPosts = allPosts
                                    )
                                },
                                onTriggerAiPostNow = {
                                    viewModel.triggerRpostAiPostNow(
                                        preferredLanguage = targetLanguage,
                                        interestCategories = userPrivate?.interestCategories.orEmpty(),
                                        currentPosts = allPosts
                                    )
                                },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onToggleTheme = { viewModel.toggleDarkTheme(!darkTheme, userPrivate) },
                                onCheckAutoTranslate = { post ->
                                    viewModel.maybeAutoTranslate(post, userPrivate)
                                    viewModel.checkPollVoteStatus(post.id)
                                },
                                onToggleTranslation = { post ->
                                    viewModel.togglePostTranslation(post, targetLanguage)
                                },
                                onLikeClick = { post -> viewModel.togglePostLike(post, currentProfile) },
                                onCommentClick = { post ->
                                    viewModel.selectPostForDetail(post.id)
                                    navigateTo(RpostRoute.PostDetail(post.id))
                                },
                                onQuoteClick = { post -> navigateTo(RpostRoute.Composer(quotedPostId = post.id)) },
                                onShareClick = { post -> viewModel.sharePost(post, currentProfile) },
                                onVotePoll = { post, opt -> viewModel.voteInPoll(post, opt) },
                                onAuthorClick = { uid -> navigateTo(RpostRoute.Profile(uid)) },
                                onHashtagClick = { tag -> navigateTo(RpostRoute.Hashtag(tag)) },
                                onPostClick = { post ->
                                    viewModel.selectPostForDetail(post.id)
                                    navigateTo(RpostRoute.PostDetail(post.id))
                                },
                                onReport = { post, reason, details ->
                                    viewModel.submitReport(post.id, reason, details)
                                }
                            )
                        }

                        is RpostRoute.Explore -> {
                            ExploreScreen(
                                posts = allPosts,
                                profiles = allProfiles,
                                hashtags = allHashtags,
                                currentProfile = currentProfile,
                                userPrivate = userPrivate,
                                followingIds = followingIds,
                                likedTargetIds = likedTargetIds,
                                votedPolls = votedPolls,
                                translations = translations,
                                onToggleFollow = { target -> viewModel.toggleFollow(currentProfile, target) },
                                onCheckAutoTranslate = { post ->
                                    viewModel.maybeAutoTranslate(post, userPrivate)
                                    viewModel.checkPollVoteStatus(post.id)
                                },
                                onToggleTranslation = { post -> viewModel.togglePostTranslation(post, targetLanguage) },
                                onLikeClick = { post -> viewModel.togglePostLike(post, currentProfile) },
                                onCommentClick = { post ->
                                    viewModel.selectPostForDetail(post.id)
                                    navigateTo(RpostRoute.PostDetail(post.id))
                                },
                                onQuoteClick = { post -> navigateTo(RpostRoute.Composer(quotedPostId = post.id)) },
                                onShareClick = { post -> viewModel.sharePost(post, currentProfile) },
                                onVotePoll = { post, opt -> viewModel.voteInPoll(post, opt) },
                                onAuthorClick = { uid -> navigateTo(RpostRoute.Profile(uid)) },
                                onHashtagClick = { tag -> navigateTo(RpostRoute.Hashtag(tag)) },
                                onPostClick = { post ->
                                    viewModel.selectPostForDetail(post.id)
                                    navigateTo(RpostRoute.PostDetail(post.id))
                                },
                                onReport = { post, reason, details ->
                                    viewModel.submitReport(post.id, reason, details)
                                }
                            )
                        }

                        is RpostRoute.Composer -> {
                            val quoted = allPosts.firstOrNull { it.id == currentRoute.quotedPostId }
                            PostComposerScreen(
                                author = currentProfile,
                                userPrivate = userPrivate,
                                savedDraft = savedDraft,
                                quotedPost = quoted,
                                isSubmitting = isSubmitting,
                                extractHashtags = { text ->
                                    val regex = Regex("#([\\p{L}\\p{N}_]{1,50})")
                                    regex.findAll(text).map { it.groupValues[1].lowercase() }.distinct().toList()
                                },
                                onPublish = { content, lang, cat, promo, link, media, mediaType, pollOpts, pollHrs ->
                                    viewModel.publishPost(
                                        author = currentProfile,
                                        content = content,
                                        language = lang,
                                        category = cat,
                                        isPromotion = promo,
                                        externalLink = link,
                                        mediaUrls = media,
                                        mediaType = mediaType,
                                        pollOptions = pollOpts,
                                        pollDurationHours = pollHrs,
                                        quotedPost = quoted,
                                        onSuccess = { popBack() }
                                    )
                                },
                                onSaveDraft = viewModel::saveDraft,
                                onCancel = { popBack() }
                            )
                        }

                        is RpostRoute.PostDetail -> {
                            val post = allPosts.firstOrNull { it.id == currentRoute.postId }
                            if (post == null) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Publicación no encontrada")
                                        Spacer(Modifier.height(8.dp))
                                        Button(onClick = { popBack() }) { Text("Volver") }
                                    }
                                }
                            } else {
                                val comments = (commentsState as? UiState.Success)?.data.orEmpty()
                                PostDetailScreen(
                                    post = post,
                                    comments = comments,
                                    currentProfile = currentProfile,
                                    userPrivate = userPrivate,
                                    likedTargetIds = likedTargetIds,
                                    votedPolls = votedPolls,
                                    translations = translations,
                                    isAiReplying = aiReplyingPostId == post.id,
                                    isSubmittingComment = isSubmitting,
                                    onBack = { popBack() },
                                    onCheckAutoTranslate = { p -> viewModel.maybeAutoTranslate(p, userPrivate) },
                                    onToggleTranslation = { p -> viewModel.togglePostTranslation(p, targetLanguage) },
                                    onLikePost = { p -> viewModel.togglePostLike(p, currentProfile) },
                                    onQuotePost = { p -> navigateTo(RpostRoute.Composer(quotedPostId = p.id)) },
                                    onSharePost = { p -> viewModel.sharePost(p, currentProfile) },
                                    onVotePoll = { p, opt -> viewModel.voteInPoll(p, opt) },
                                    onAuthorClick = { uid -> navigateTo(RpostRoute.Profile(uid)) },
                                    onHashtagClick = { tag -> navigateTo(RpostRoute.Hashtag(tag)) },
                                    onReport = { p, reason, details -> viewModel.submitReport(p.id, reason, details) },
                                    onSubmitComment = { parentId, text, onDone ->
                                        viewModel.submitComment(
                                            post = post,
                                            parentCommentId = parentId,
                                            content = text,
                                            actor = currentProfile,
                                            preferredLanguage = targetLanguage,
                                            onPosted = onDone
                                        )
                                    },
                                    onLikeComment = { c -> viewModel.toggleCommentLike(post.id, c, currentProfile) },
                                    onPinComment = { c -> viewModel.pinComment(post.id, c) },
                                    onDeleteComment = { c -> viewModel.deleteComment(post.id, c.id) }
                                )
                            }
                        }

                        is RpostRoute.Hashtag -> {
                            val tagInfo = allHashtags.firstOrNull { it.tag.equals(currentRoute.tag, ignoreCase = true) }
                            HashtagExploreScreen(
                                tag = currentRoute.tag,
                                hashtagInfo = tagInfo,
                                posts = allPosts,
                                userPrivate = userPrivate,
                                likedTargetIds = likedTargetIds,
                                votedPolls = votedPolls,
                                translations = translations,
                                onBack = { popBack() },
                                onCheckAutoTranslate = { p -> viewModel.maybeAutoTranslate(p, userPrivate) },
                                onToggleTranslation = { p -> viewModel.togglePostTranslation(p, targetLanguage) },
                                onLikeClick = { p -> viewModel.togglePostLike(p, currentProfile) },
                                onCommentClick = { p ->
                                    viewModel.selectPostForDetail(p.id)
                                    navigateTo(RpostRoute.PostDetail(p.id))
                                },
                                onQuoteClick = { p -> navigateTo(RpostRoute.Composer(quotedPostId = p.id)) },
                                onShareClick = { p -> viewModel.sharePost(p, currentProfile) },
                                onVotePoll = { p, opt -> viewModel.voteInPoll(p, opt) },
                                onAuthorClick = { uid -> navigateTo(RpostRoute.Profile(uid)) },
                                onHashtagClick = { tag -> navigateTo(RpostRoute.Hashtag(tag)) },
                                onPostClick = { p ->
                                    viewModel.selectPostForDetail(p.id)
                                    navigateTo(RpostRoute.PostDetail(p.id))
                                },
                                onReport = { p, reason, details -> viewModel.submitReport(p.id, reason, details) }
                            )
                        }

                        is RpostRoute.Notifications -> {
                            NotificationsScreen(
                                notifications = allNotifications,
                                onNotificationClick = { item ->
                                    viewModel.markNotificationRead(item.id)
                                    if (item.postId.isNotBlank()) {
                                        viewModel.selectPostForDetail(item.postId)
                                        navigateTo(RpostRoute.PostDetail(item.postId))
                                    } else if (item.actorId.isNotBlank()) {
                                        navigateTo(RpostRoute.Profile(item.actorId))
                                    }
                                },
                                onMarkAllRead = { viewModel.markAllNotificationsRead(allNotifications) }
                            )
                        }

                        is RpostRoute.Profile -> {
                            val targetProfile = if (currentRoute.userId == currentProfile.userId) {
                                currentProfile
                            } else {
                                allProfiles.firstOrNull { it.userId == currentRoute.userId } ?: currentProfile
                            }
                            val isOwn = targetProfile.userId == currentProfile.userId
                            ProfileScreen(
                                profile = targetProfile,
                                isOwnProfile = isOwn,
                                isFollowing = targetProfile.userId in followingIds,
                                allPosts = allPosts,
                                ownLikedPostIds = likedTargetIds,
                                userPrivate = userPrivate,
                                votedPolls = votedPolls,
                                translations = translations,
                                showBackButton = backStack.size > 1,
                                onBack = { popBack() },
                                onToggleFollow = { viewModel.toggleFollow(currentProfile, targetProfile) },
                                onEditProfile = { navigateTo(RpostRoute.EditProfile) },
                                onOpenProDashboard = { navigateTo(RpostRoute.ProfessionalDashboard) },
                                onOpenFollowers = { navigateTo(RpostRoute.ConnectionsList(SubListMode.FOLLOWERS)) },
                                onOpenFollowing = { navigateTo(RpostRoute.ConnectionsList(SubListMode.FOLLOWING)) },
                                onCheckAutoTranslate = { p -> viewModel.maybeAutoTranslate(p, userPrivate) },
                                onToggleTranslation = { p -> viewModel.togglePostTranslation(p, targetLanguage) },
                                onLikeClick = { p -> viewModel.togglePostLike(p, currentProfile) },
                                onCommentClick = { p ->
                                    viewModel.selectPostForDetail(p.id)
                                    navigateTo(RpostRoute.PostDetail(p.id))
                                },
                                onQuoteClick = { p -> navigateTo(RpostRoute.Composer(quotedPostId = p.id)) },
                                onShareClick = { p -> viewModel.sharePost(p, currentProfile) },
                                onVotePoll = { p, opt -> viewModel.voteInPoll(p, opt) },
                                onAuthorClick = { uid -> navigateTo(RpostRoute.Profile(uid)) },
                                onHashtagClick = { tag -> navigateTo(RpostRoute.Hashtag(tag)) },
                                onPostClick = { p ->
                                    viewModel.selectPostForDetail(p.id)
                                    navigateTo(RpostRoute.PostDetail(p.id))
                                },
                                onReport = { p, reason, details -> viewModel.submitReport(p.id, reason, details) }
                            )
                        }

                        is RpostRoute.EditProfile -> {
                            EditProfileScreen(
                                profile = currentProfile,
                                isSubmitting = isSubmitting,
                                onBack = { popBack() },
                                onSave = { name, bio, avatar ->
                                    viewModel.updateProfile(currentProfile, name, bio, avatar) {
                                        popBack()
                                    }
                                }
                            )
                        }

                        is RpostRoute.LanguagePreferences -> {
                            LanguageAndFeedPreferencesScreen(
                                userPrivate = userPrivate,
                                darkTheme = darkTheme,
                                onBack = { popBack() },
                                onSave = { defLang, understood, autoTrans, interests, dark ->
                                    viewModel.updatePreferences(defLang, understood, autoTrans, interests, dark) {
                                        popBack()
                                    }
                                }
                            )
                        }

                        is RpostRoute.ProfessionalDashboard -> {
                            ProfessionalDashboardScreen(
                                profile = currentProfile,
                                stats = professionalStats,
                                onBack = { popBack() },
                                onSwitchAccountType = { type -> viewModel.switchAccountType(currentProfile, type) },
                                onSavePrivacy = { reply, view, likesPub ->
                                    viewModel.updatePrivacy(reply, view, likesPub)
                                }
                            )
                        }

                        is RpostRoute.ConnectionsList -> {
                            val likedPosts = remember(allPosts, likedTargetIds) {
                                allPosts.filter { it.id in likedTargetIds }
                            }
                            ConnectionsAndHistoryScreen(
                                mode = currentRoute.mode,
                                followers = followerRecords,
                                following = followingRecords,
                                likedPosts = likedPosts,
                                badgeHistory = badgeHistory,
                                userPrivate = userPrivate,
                                likedTargetIds = likedTargetIds,
                                votedPolls = votedPolls,
                                translations = translations,
                                onBack = { popBack() },
                                onAuthorClick = { uid -> navigateTo(RpostRoute.Profile(uid)) },
                                onCheckAutoTranslate = { p -> viewModel.maybeAutoTranslate(p, userPrivate) },
                                onToggleTranslation = { p -> viewModel.togglePostTranslation(p, targetLanguage) },
                                onLikeClick = { p -> viewModel.togglePostLike(p, currentProfile) },
                                onCommentClick = { p ->
                                    viewModel.selectPostForDetail(p.id)
                                    navigateTo(RpostRoute.PostDetail(p.id))
                                },
                                onQuoteClick = { p -> navigateTo(RpostRoute.Composer(quotedPostId = p.id)) },
                                onShareClick = { p -> viewModel.sharePost(p, currentProfile) },
                                onVotePoll = { p, opt -> viewModel.voteInPoll(p, opt) },
                                onHashtagClick = { tag -> navigateTo(RpostRoute.Hashtag(tag)) },
                                onPostClick = { p ->
                                    viewModel.selectPostForDetail(p.id)
                                    navigateTo(RpostRoute.PostDetail(p.id))
                                },
                                onReport = { p, reason, details -> viewModel.submitReport(p.id, reason, details) }
                            )
                        }
                    }
                }
            }
        }
    }
}
