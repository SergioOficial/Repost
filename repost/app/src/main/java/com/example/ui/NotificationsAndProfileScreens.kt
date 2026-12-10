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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccountType
import com.example.model.BadgeType
import com.example.model.NotificationItem
import com.example.model.NotificationType
import com.example.model.Post
import com.example.model.PublicProfile
import com.example.model.ReportReason
import com.example.model.RpostLanguage
import com.example.model.TranslationUiState
import com.example.model.UserPrivate
import com.example.ui.theme.BadgeAiPurple
import com.example.ui.theme.BadgeYellow
import com.example.ui.theme.LikeRose
import com.example.ui.theme.RepostEmerald
import com.example.ui.theme.RpostCyan
import com.example.ui.theme.RpostViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    onNotificationClick: (NotificationItem) -> Unit,
    onMarkAllRead: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Notificaciones", style = MaterialTheme.typography.titleLarge) },
            actions = {
                if (notifications.any { !it.read }) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("mark_all_read_button")
                    ) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Marcar leídas")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Sin notificaciones aún", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Cuando alguien dé me gusta, comente o te siga aparecerá aquí.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(notifications, key = { it.id }) { item ->
                    val (icon, tint) = when (item.resolvedType) {
                        NotificationType.LIKE -> Icons.Rounded.Favorite to LikeRose
                        NotificationType.COMMENT -> Icons.AutoMirrored.Rounded.Comment to MaterialTheme.colorScheme.primary
                        NotificationType.FOLLOW -> Icons.Rounded.PersonAdd to MaterialTheme.colorScheme.secondary
                        NotificationType.SHARE -> Icons.Rounded.Share to RepostEmerald
                        NotificationType.QUOTE -> Icons.Rounded.FormatQuote to MaterialTheme.colorScheme.primary
                        NotificationType.BADGE -> Icons.Rounded.Verified to BadgeYellow
                        NotificationType.AI_REPLY -> Icons.Rounded.AutoAwesome to BadgeAiPurple
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNotificationClick(item) }
                            .testTag("notification_item_${item.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (!item.read) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = item.resolvedType.label, tint = tint)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.actorDisplayName,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = item.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatRelativeTime(item.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!item.read) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: PublicProfile,
    isOwnProfile: Boolean,
    isFollowing: Boolean,
    allPosts: List<Post>,
    ownLikedPostIds: Set<String>,
    userPrivate: UserPrivate?,
    votedPolls: Set<String>,
    translations: Map<String, TranslationUiState>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenProDashboard: () -> Unit,
    onOpenFollowers: () -> Unit,
    onOpenFollowing: () -> Unit,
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
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Publicaciones, 1=Respuestas, 2=Multimedia, 3=Me gusta
    val targetLanguage = RpostLanguage.fromCode(userPrivate?.defaultLanguage)

    val userPosts = remember(allPosts, profile.userId) {
        allPosts.filter { it.authorId == profile.userId }
    }
    val tabPosts = remember(userPosts, allPosts, ownLikedPostIds, selectedTab, isOwnProfile) {
        when (selectedTab) {
            0 -> userPosts
            1 -> userPosts.filter { it.quotedPostId.isNotBlank() }
            2 -> userPosts.filter { it.mediaUrls.isNotEmpty() }
            3 -> if (isOwnProfile) allPosts.filter { it.id in ownLikedPostIds } else emptyList()
            else -> userPosts
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("@${profile.username}", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                if (showBackButton) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column {
                    // Cover banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .background(Brush.linearGradient(listOf(RpostViolet, RpostCyan)))
                    )

                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            RpostAvatar(
                                avatarUri = profile.avatarUri,
                                displayName = profile.displayName,
                                size = 72.dp
                            )
                            if (isOwnProfile) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onEditProfile,
                                        modifier = Modifier.testTag("edit_profile_button")
                                    ) {
                                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Editar")
                                    }
                                    Button(
                                        onClick = onOpenProDashboard,
                                        modifier = Modifier.testTag("pro_panel_button")
                                    ) {
                                        Icon(Icons.Rounded.Insights, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (profile.resolvedAccountType == AccountType.PROFESSIONAL) "Modo Pro"
                                            else "Pro"
                                        )
                                    }
                                }
                            } else {
                                if (isFollowing) {
                                    OutlinedButton(
                                        onClick = onToggleFollow,
                                        modifier = Modifier.testTag("profile_unfollow_button")
                                    ) {
                                        Text("Siguiendo")
                                    }
                                } else {
                                    Button(
                                        onClick = onToggleFollow,
                                        modifier = Modifier.testTag("profile_follow_button")
                                    ) {
                                        Text("Seguir")
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profile.displayName, style = MaterialTheme.typography.headlineSmall)
                            if (profile.resolvedBadge != BadgeType.NONE) {
                                Spacer(Modifier.width(6.dp))
                                BadgeIconWithTooltip(badge = profile.resolvedBadge)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "@${profile.username}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (profile.resolvedAccountType == AccountType.PROFESSIONAL) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        "Cuenta Profesional",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (profile.bio.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            StatBlock(
                                value = formatCompactCount(profile.postsCount),
                                label = "Posts",
                                onClick = { selectedTab = 0 }
                            )
                            StatBlock(
                                value = formatCompactCount(profile.followersCount),
                                label = "Seguidores",
                                onClick = { if (isOwnProfile) onOpenFollowers() }
                            )
                            StatBlock(
                                value = formatCompactCount(profile.followingCount),
                                label = "Siguiendo",
                                onClick = { if (isOwnProfile) onOpenFollowing() }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Posts") })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Citas") })
                        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Media") })
                        Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Likes") })
                    }
                }
            }

            if (selectedTab == 3 && !isOwnProfile && !profile.likesPublic) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text("Los Me gusta de esta cuenta son privados", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (tabPosts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No hay elementos en esta pestaña todavía.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(tabPosts, key = { it.id }) { post ->
                    Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                        PostCard(
                            post = post,
                            isLiked = post.id in ownLikedPostIds,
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
}

@Composable
private fun StatBlock(value: String, label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
