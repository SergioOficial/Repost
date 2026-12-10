package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccountType
import com.example.model.BadgeHistoryItem
import com.example.model.BadgeType
import com.example.model.FollowRecord
import com.example.model.Post
import com.example.model.PublicProfile
import com.example.model.ReportReason
import com.example.model.RpostCategories
import com.example.model.RpostLanguage
import com.example.model.StatsProfessional
import com.example.model.TranslationUiState
import com.example.model.UserPrivate
import com.example.model.WhoCanReply
import com.example.model.WhoCanView
import com.example.ui.theme.RpostCyan
import com.example.ui.theme.RpostViolet

@Composable
fun RpostDrawerContent(
    profile: PublicProfile,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onEditProfile: () -> Unit,
    onOpenLanguagesAndFeeds: () -> Unit,
    onOpenProDashboard: () -> Unit,
    onOpenFollowers: () -> Unit,
    onOpenFollowing: () -> Unit,
    onOpenLikes: () -> Unit,
    onOpenBadgeHistory: () -> Unit,
    onSignOut: () -> Unit
) {
    ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RpostAvatar(avatarUri = profile.avatarUri, displayName = profile.displayName, size = 50.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(4.dp))
                        BadgeIconWithTooltip(badge = profile.resolvedBadge)
                    }
                    Text(
                        "@${profile.username}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "${profile.followersCount} seguidores · ${profile.followingCount} siguiendo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        HorizontalDivider()
        Spacer(Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DarkMode, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text("Modo Oscuro", style = MaterialTheme.typography.bodyMedium)
            }
            Switch(
                checked = darkTheme,
                onCheckedChange = onToggleTheme,
                modifier = Modifier.testTag("drawer_dark_mode_switch")
            )
        }

        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Edit, null) },
            label = { Text("Editar perfil") },
            selected = false,
            onClick = onEditProfile
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Language, null) },
            label = { Text("Idiomas, traducción y feeds") },
            selected = false,
            onClick = onOpenLanguagesAndFeeds
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Insights, null) },
            label = {
                Text(
                    if (profile.resolvedAccountType == AccountType.PROFESSIONAL) "Panel Profesional y Privacidad"
                    else "Cambiar a Cuenta Profesional"
                )
            },
            selected = false,
            onClick = onOpenProDashboard
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Group, null) },
            label = { Text("Seguidores (${profile.followersCount})") },
            selected = false,
            onClick = onOpenFollowers
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.PersonAdd, null) },
            label = { Text("Siguiendo (${profile.followingCount})") },
            selected = false,
            onClick = onOpenFollowing
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Favorite, null) },
            label = { Text("Publicaciones con Me gusta") },
            selected = false,
            onClick = onOpenLikes
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Verified, null) },
            label = { Text("Historial de insignias") },
            selected = false,
            onClick = onOpenBadgeHistory
        )

        Spacer(Modifier.weight(1f))
        HorizontalDivider()
        NavigationDrawerItem(
            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = MaterialTheme.colorScheme.error) },
            label = { Text("Cerrar sesión", color = MaterialTheme.colorScheme.error) },
            selected = false,
            onClick = onSignOut,
            modifier = Modifier.testTag("sign_out_button")
        )
        Spacer(Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    profile: PublicProfile,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSave: (displayName: String, bio: String, avatarUri: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var avatarUri by remember(profile.avatarUri) { mutableStateOf(profile.avatarUri) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) avatarUri = uri.toString()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Editar perfil", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RpostAvatar(avatarUri = avatarUri, displayName = displayName, size = 68.dp)
                Spacer(Modifier.width(12.dp))
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Icon(Icons.Rounded.CameraAlt, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Cambiar foto")
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { if (it.length <= 50) displayName = it },
                label = { Text("Nombre de perfil") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 160) bio = it },
                label = { Text("Biografía (${bio.length}/160)") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSave(displayName, bio, avatarUri) },
                enabled = !isSubmitting && displayName.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Guardar cambios")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LanguageAndFeedPreferencesScreen(
    userPrivate: UserPrivate?,
    darkTheme: Boolean,
    onBack: () -> Unit,
    onSave: (
        defaultLanguage: RpostLanguage,
        understoodLanguages: List<String>,
        autoTranslateEnabled: Boolean,
        interestCategories: List<String>,
        darkTheme: Boolean
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    var defaultLang by remember(userPrivate?.defaultLanguage) {
        mutableStateOf(RpostLanguage.fromCode(userPrivate?.defaultLanguage))
    }
    var understood by remember(userPrivate?.understoodLanguages) {
        mutableStateOf(userPrivate?.understoodLanguages?.toSet() ?: setOf(defaultLang.code))
    }
    var autoTranslate by remember(userPrivate?.autoTranslateEnabled) {
        mutableStateOf(userPrivate?.autoTranslateEnabled ?: true)
    }
    var interests by remember(userPrivate?.interestCategories) {
        mutableStateOf(userPrivate?.interestCategories?.toSet() ?: setOf("Tecnología", "Ciencia"))
    }
    var dark by remember(darkTheme) { mutableStateOf(darkTheme) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Idiomas y Feeds", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Traducción automática", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Traduce automáticamente posts en otros idiomas usando caché inteligente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = autoTranslate, onCheckedChange = { autoTranslate = it })
            }

            Text("Idioma predeterminado (9 soportados)", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RpostLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = defaultLang == lang,
                        onClick = { defaultLang = lang },
                        label = { Text("${lang.displayName} (${lang.nativeName})") }
                    )
                }
            }

            Text("Idiomas que entiendes (no se traducen)", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RpostLanguage.entries.forEach { lang ->
                    val selected = lang.code in understood
                    FilterChip(
                        selected = selected,
                        onClick = {
                            understood = if (selected) understood - lang.code else understood + lang.code
                        },
                        label = { Text(lang.displayName) }
                    )
                }
            }

            Text("Categorías de interés (Feed \"Para ti\")", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RpostCategories.generalCategories.forEach { cat ->
                    val selected = cat in interests
                    FilterChip(
                        selected = selected,
                        onClick = {
                            interests = if (selected && interests.size > 1) interests - cat else interests + cat
                        },
                        label = { Text(cat) }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tema oscuro", style = MaterialTheme.typography.titleSmall)
                Switch(checked = dark, onCheckedChange = { dark = it })
            }

            Button(
                onClick = { onSave(defaultLang, understood.toList(), autoTranslate, interests.toList(), dark) },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Guardar preferencias")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfessionalDashboardScreen(
    profile: PublicProfile,
    stats: StatsProfessional?,
    onBack: () -> Unit,
    onSwitchAccountType: (AccountType) -> Unit,
    onSavePrivacy: (WhoCanReply, WhoCanView, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    val isPro = profile.resolvedAccountType == AccountType.PROFESSIONAL
    var whoCanReply by remember(profile.whoCanReply) { mutableStateOf(profile.resolvedWhoCanReply) }
    var whoCanView by remember(profile.whoCanView) { mutableStateOf(profile.resolvedWhoCanView) }
    var likesPublic by remember(profile.likesPublic) { mutableStateOf(profile.likesPublic) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Cuenta Profesional y Privacidad", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Modo Profesional", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Desbloquea posts de 1000 caracteres, enlaces, categoría Promoción, estadísticas de 7 días e insignia Amarilla (50K+).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isPro,
                            onCheckedChange = { checked ->
                                onSwitchAccountType(if (checked) AccountType.PROFESSIONAL else AccountType.USER)
                            },
                            modifier = Modifier.testTag("pro_account_switch")
                        )
                    }
                }
            }

            if (isPro) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Estadísticas del canal (últimos 7 días)", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MetricBox(
                                label = "Vistas",
                                value = formatCompactCount(stats?.views7d ?: 0L),
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "Interacciones",
                                value = formatCompactCount(stats?.interactions7d ?: 0L),
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "Nuevos seg.",
                                value = formatCompactCount(stats?.newFollowers7d ?: 0L),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val daily = stats?.dailyViews?.takeIf { it.size == 7 } ?: listOf(8L, 14L, 19L, 15L, 26L, 22L, 31L)
                        val maxVal = (daily.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .padding(top = 6.dp)
                        ) {
                            val barWidth = size.width / (daily.size * 1.7f)
                            val gap = (size.width - barWidth * daily.size) / (daily.size + 1)
                            daily.forEachIndexed { idx, value ->
                                val barHeight = (value.toFloat() / maxVal) * (size.height * 0.85f)
                                val x = gap + idx * (barWidth + gap)
                                val y = size.height - barHeight
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(RpostCyan, RpostViolet)),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight.coerceAtLeast(6f)),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                        }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Privacidad avanzada", style = MaterialTheme.typography.titleMedium)
                    }

                    Text("¿Quién puede ver tus publicaciones?", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WhoCanView.entries.forEach { option ->
                            FilterChip(
                                selected = whoCanView == option,
                                onClick = { whoCanView = option },
                                label = { Text(option.label) }
                            )
                        }
                    }

                    Text("¿Quién puede comentar tus publicaciones?", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WhoCanReply.entries.forEach { option ->
                            FilterChip(
                                selected = whoCanReply == option,
                                onClick = { whoCanReply = option },
                                label = { Text(option.label) }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mostrar mis Me gusta en el perfil", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = likesPublic, onCheckedChange = { likesPublic = it })
                    }

                    Button(
                        onClick = { onSavePrivacy(whoCanReply, whoCanView, likesPublic) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Guardar configuración de privacidad")
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

enum class SubListMode(val title: String) {
    FOLLOWERS("Seguidores"),
    FOLLOWING("Siguiendo"),
    LIKED_POSTS("Publicaciones con Me gusta"),
    BADGE_HISTORY("Historial de insignias")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionsAndHistoryScreen(
    mode: SubListMode,
    followers: List<FollowRecord>,
    following: List<FollowRecord>,
    likedPosts: List<Post>,
    badgeHistory: List<BadgeHistoryItem>,
    userPrivate: UserPrivate?,
    likedTargetIds: Set<String>,
    votedPolls: Set<String>,
    translations: Map<String, TranslationUiState>,
    onBack: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onCheckAutoTranslate: (Post) -> Unit,
    onToggleTranslation: (Post) -> Unit,
    onLikeClick: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onQuoteClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onVotePoll: (Post, Int) -> Unit,
    onHashtagClick: (String) -> Unit,
    onPostClick: (Post) -> Unit,
    onReport: (Post, ReportReason, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val targetLanguage = RpostLanguage.fromCode(userPrivate?.defaultLanguage)

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(mode.title, style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (mode) {
                SubListMode.FOLLOWERS -> {
                    items(followers, key = { it.id }) { edge ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAuthorClick(edge.followerId) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                RpostAvatar("", edge.followerUsername, 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("@${edge.followerUsername}", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
                SubListMode.FOLLOWING -> {
                    items(following, key = { it.id }) { edge ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAuthorClick(edge.followingId) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                RpostAvatar("", edge.followingUsername, 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("@${edge.followingUsername}", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
                SubListMode.LIKED_POSTS -> {
                    items(likedPosts, key = { it.id }) { post ->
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
                SubListMode.BADGE_HISTORY -> {
                    items(badgeHistory, key = { it.id }) { entry ->
                        val badge = BadgeType.fromRaw(entry.badge)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                BadgeIconWithTooltip(badge = badge)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(badge.label, style = MaterialTheme.typography.titleSmall)
                                    Text(entry.reason, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Seguidores al recibirla: ${entry.followersAtAward} · ${formatRelativeTime(entry.awardedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
