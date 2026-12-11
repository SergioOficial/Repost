package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.HashtagInfo
import com.example.model.Post
import com.example.model.PublicProfile
import com.example.model.ReportReason
import com.example.model.RpostLanguage
import com.example.model.TranslationUiState
import com.example.model.UserPrivate
import com.example.ui.theme.RpostCyan
import com.example.ui.theme.RpostViolet
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    posts: List<Post>,
    currentProfile: PublicProfile,
    userPrivate: UserPrivate?,
    followingIds: Set<String>,
    likedTargetIds: Set<String>,
    votedPolls: Set<String>,
    translations: Map<String, TranslationUiState>,
    darkTheme: Boolean,
    isAiPosting: Boolean,
    onAutoPublishAiPost: () -> Unit,
    onTriggerAiPostNow: () -> Unit,
    onOpenDrawer: () -> Unit,
    onToggleTheme: () -> Unit,
    onCheckAutoTranslate: (Post) -> Unit,
    onToggleTranslation: (Post) -> Unit,
    onLikeClick: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onQuoteClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onVotePoll: (Post, Int) -> Unit,
    onAuthorClick: (String) -> Unit,
    onHashtagClick: (String) -> Unit,
    onPostClick: (Post) -> Unit,
    onReport: (Post, ReportReason, String) -> Unit
) {
    LaunchedEffect(Unit) {
        onAutoPublishAiPost()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Para ti, 1 = Siguiendo
    val targetLanguage = RpostLanguage.fromCode(userPrivate?.defaultLanguage)
    val interests = userPrivate?.interestCategories?.toSet().orEmpty()

    val displayedPosts = remember(posts, selectedTab, followingIds, interests, currentProfile.userId) {
        val base = when (selectedTab) {
            1 -> posts.filter { it.authorId in followingIds || it.authorId == currentProfile.userId }
            else -> {
                val filtered = posts.filter { post ->
                    post.authorId == currentProfile.userId ||
                        post.authorId in followingIds ||
                        post.category in interests ||
                        post.authorId.startsWith("rpost_")
                }
                filtered.ifEmpty { posts }
            }
        }
        base.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Brush.linearGradient(listOf(RpostViolet, RpostCyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "R",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RPOST", style = MaterialTheme.typography.titleLarge)
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("drawer_menu_button")
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Abrir menú")
                }
            },
            actions = {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (darkTheme) "Cambiar a tema claro" else "Cambiar a tema oscuro"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Para ti") },
                modifier = Modifier.testTag("tab_for_you")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Siguiendo") },
                modifier = Modifier.testTag("tab_following")
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "@RpostAi activo en tu feed",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AssistChip(
                    onClick = onTriggerAiPostNow,
                    enabled = !isAiPosting,
                    label = {
                        Text(if (isAiPosting) "Generando..." else "Nuevo post @RpostAi")
                    },
                    leadingIcon = {
                        if (isAiPosting) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    modifier = Modifier.testTag("rpost_ai_publish_button")
                )
            }
        }

        if (displayedPosts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.AutoGraph,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (selectedTab == 1) "Aún no hay publicaciones de cuentas seguidas"
                        else "Tu feed está listo para nuevas ideas",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Explora tendencias o crea tu primer RPOST con el botón +.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedPosts, key = { it.id }) { post ->
                    PostCard(
                        post = post,
                        isLiked = post.id in likedTargetIds,
                        hasVotedPoll = post.id in votedPolls,
                        translationState = translations[post.id],
                        userTargetLanguage = targetLanguage,
                        onAppearCheckAutoTranslate = { onCheckAutoTranslate(post) },
                        onToggleTranslation = { onToggleTranslation(post) },
                        onLikeClick = { onLikeClick(post) },
                        onCommentClick = { onCommentClick(post) },
                        onQuoteClick = { onQuoteClick(post) },
                        onShareClick = { onShareClick(post) },
                        onVotePoll = { opt -> onVotePoll(post, opt) },
                        onAuthorClick = onAuthorClick,
                        onHashtagClick = onHashtagClick,
                        onPostClick = { onPostClick(post) },
                        onReport = { reason, details -> onReport(post, reason, details) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    posts: List<Post>,
    profiles: List<PublicProfile>,
    hashtags: List<HashtagInfo>,
    currentProfile: PublicProfile,
    userPrivate: UserPrivate?,
    followingIds: Set<String>,
    likedTargetIds: Set<String>,
    votedPolls: Set<String>,
    translations: Map<String, TranslationUiState>,
    onToggleFollow: (PublicProfile) -> Unit,
    onCheckAutoTranslate: (Post) -> Unit,
    onToggleTranslation: (Post) -> Unit,
    onLikeClick: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onQuoteClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onVotePoll: (Post, Int) -> Unit,
    onAuthorClick: (String) -> Unit,
    onHashtagClick: (String) -> Unit,
    onPostClick: (Post) -> Unit,
    onReport: (Post, ReportReason, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedLangFilter by remember { mutableStateOf<String?>(null) }
    val targetLanguage = RpostLanguage.fromCode(userPrivate?.defaultLanguage)

    val nowMs = System.currentTimeMillis()
    val oneDayMs = 24L * 3600L * 1000L
    val sevenDaysMs = 7L * oneDayMs

    val trending24h = remember(hashtags, nowMs) {
        val recent = hashtags.filter { info ->
            val t = info.lastUsedAt?.toDate()?.time ?: nowMs
            (nowMs - t) <= oneDayMs
        }
        (recent.ifEmpty { hashtags }).sortedByDescending { it.usageCount }.take(10)
    }

    val matchingProfiles = remember(profiles, searchQuery) {
        val q = searchQuery.trim().removePrefix("@").lowercase(Locale.ROOT)
        if (q.isBlank()) profiles.take(8)
        else profiles.filter {
            it.usernameLower.contains(q) || it.displayName.lowercase(Locale.ROOT).contains(q)
        }
    }

    val filteredPosts = remember(posts, searchQuery, selectedLangFilter, nowMs) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        posts.filter { post ->
            val langMatches = selectedLangFilter == null || post.language.equals(selectedLangFilter, ignoreCase = true)
            val textMatches = if (q.isBlank()) {
                true
            } else if (q.startsWith("#")) {
                val tagQ = q.removePrefix("#")
                post.hashtags.any { it.contains(tagQ) } || post.content.lowercase(Locale.ROOT).contains(q)
            } else {
                post.content.lowercase(Locale.ROOT).contains(q) ||
                    post.authorUsername.lowercase(Locale.ROOT).contains(q) ||
                    post.authorDisplayName.lowercase(Locale.ROOT).contains(q) ||
                    post.hashtags.any { it.contains(q) }
            }
            val recentWeek = q.isNotBlank() || ((nowMs - (post.createdAt?.toDate()?.time ?: nowMs)) <= sevenDaysMs)
            langMatches && textMatches && recentWeek
        }.sortedByDescending { post ->
            if (searchQuery.isBlank()) {
                post.likesCount + post.commentsCount * 2L + post.quotesCount * 2L + post.sharesCount
            } else {
                post.createdAt?.toDate()?.time ?: 0L
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Explorar", style = MaterialTheme.typography.titleLarge) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar texto, #hashtags o @usuarios") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
            }

            // Language Filter Chips (9 languages)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedLangFilter == null,
                            onClick = { selectedLangFilter = null },
                            label = { Text("Todos los idiomas") }
                        )
                    }
                    items(RpostLanguage.entries) { lang ->
                        FilterChip(
                            selected = selectedLangFilter == lang.code,
                            onClick = {
                                selectedLangFilter = if (selectedLangFilter == lang.code) null else lang.code
                            },
                            label = { Text(lang.displayName) }
                        )
                    }
                }
            }

            // Trending 24h Hashtags
            if (trending24h.isNotEmpty() && searchQuery.isBlank()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Whatshot,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Tendencias (24h)", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(trending24h, key = { it.tag }) { tagInfo ->
                            Card(
                                modifier = Modifier
                                    .width(160.dp)
                                    .clickable { onHashtagClick(tagInfo.tag) }
                                    .testTag("trending_tag_${tagInfo.tag}"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "#${tagInfo.tag}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${tagInfo.usageCount} usos",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = "Último: ${formatRelativeTime(tagInfo.lastUsedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Users
            if (matchingProfiles.isNotEmpty()) {
                item {
                    Text(
                        text = if (searchQuery.isBlank()) "Cuentas destacadas" else "Usuarios",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(matchingProfiles, key = { it.userId }) { profile ->
                            val isFollowing = profile.userId in followingIds
                            Card(
                                modifier = Modifier
                                    .width(205.dp)
                                    .clickable { onAuthorClick(profile.userId) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RpostAvatar(
                                            avatarUri = profile.avatarUri,
                                            displayName = profile.displayName,
                                            size = 38.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = profile.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                BadgeIconWithTooltip(badge = profile.resolvedBadge)
                                            }
                                            Text(
                                                text = "@${profile.username}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "${formatCompactCount(profile.followersCount)} seguidores",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (profile.userId != currentProfile.userId) {
                                        Spacer(Modifier.height(8.dp))
                                        if (isFollowing) {
                                            OutlinedButton(
                                                onClick = { onToggleFollow(profile) },
                                                modifier = Modifier.fillMaxWidth().height(38.dp)
                                            ) {
                                                Text("Siguiendo", style = MaterialTheme.typography.labelSmall)
                                            }
                                        } else {
                                            Button(
                                                onClick = { onToggleFollow(profile) },
                                                modifier = Modifier.fillMaxWidth().height(38.dp)
                                            ) {
                                                Text("Seguir", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (searchQuery.isBlank()) "Populares de la semana" else "Publicaciones",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            items(filteredPosts, key = { it.id }) { post ->
                PostCard(
                    post = post,
                    isLiked = post.id in likedTargetIds,
                    hasVotedPoll = post.id in votedPolls,
                    translationState = translations[post.id],
                    userTargetLanguage = targetLanguage,
                    onAppearCheckAutoTranslate = { onCheckAutoTranslate(post) },
                    onToggleTranslation = { onToggleTranslation(post) },
                    onLikeClick = { onLikeClick(post) },
                    onCommentClick = { onCommentClick(post) },
                    onQuoteClick = { onQuoteClick(post) },
                    onShareClick = { onShareClick(post) },
                    onVotePoll = { opt -> onVotePoll(post, opt) },
                    onAuthorClick = onAuthorClick,
                    onHashtagClick = onHashtagClick,
                    onPostClick = { onPostClick(post) },
                    onReport = { reason, details -> onReport(post, reason, details) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HashtagExploreScreen(
    tag: String,
    hashtagInfo: HashtagInfo?,
    posts: List<Post>,
    userPrivate: UserPrivate?,
    likedTargetIds: Set<String>,
    votedPolls: Set<String>,
    translations: Map<String, TranslationUiState>,
    onBack: () -> Unit,
    onCheckAutoTranslate: (Post) -> Unit,
    onToggleTranslation: (Post) -> Unit,
    onLikeClick: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onQuoteClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onVotePoll: (Post, Int) -> Unit,
    onAuthorClick: (String) -> Unit,
    onHashtagClick: (String) -> Unit,
    onPostClick: (Post) -> Unit,
    onReport: (Post, ReportReason, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val targetLanguage = RpostLanguage.fromCode(userPrivate?.defaultLanguage)
    val matchingPosts = remember(posts, tag) {
        posts.filter { tag.lowercase(Locale.ROOT) in it.hashtags }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }
    val formattedLastUsed = remember(hashtagInfo?.lastUsedAt) {
        val ts = hashtagInfo?.lastUsedAt
        if (ts == null) "Reciente"
        else SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(ts.toDate().time))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("#$tag", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("hashtag_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("#$tag", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Usado ${hashtagInfo?.usageCount ?: matchingPosts.size.toLong()} veces · Último uso: $formattedLastUsed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(matchingPosts, key = { it.id }) { post ->
                PostCard(
                    post = post,
                    isLiked = post.id in likedTargetIds,
                    hasVotedPoll = post.id in votedPolls,
                    translationState = translations[post.id],
                    userTargetLanguage = targetLanguage,
                    onAppearCheckAutoTranslate = { onCheckAutoTranslate(post) },
                    onToggleTranslation = { onToggleTranslation(post) },
                    onLikeClick = { onLikeClick(post) },
                    onCommentClick = { onCommentClick(post) },
                    onQuoteClick = { onQuoteClick(post) },
                    onShareClick = { onShareClick(post) },
                    onVotePoll = { opt -> onVotePoll(post, opt) },
                    onAuthorClick = onAuthorClick,
                    onHashtagClick = onHashtagClick,
                    onPostClick = { onPostClick(post) },
                    onReport = { reason, details -> onReport(post, reason, details) }
                )
            }
        }
    }
}
