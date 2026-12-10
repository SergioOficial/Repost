package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BadgeType
import com.example.model.MediaType
import com.example.model.Post
import com.example.model.ReportReason
import com.example.model.RpostLanguage
import com.example.model.TranslationUiState
import com.example.ui.theme.BadgeAiPurple
import com.example.ui.theme.BadgeBlue
import com.example.ui.theme.BadgeBrown
import com.example.ui.theme.BadgeGreen
import com.example.ui.theme.BadgeRed
import com.example.ui.theme.BadgeWhite
import com.example.ui.theme.BadgeWhiteBorder
import com.example.ui.theme.BadgeYellow
import com.example.ui.theme.LikeRose
import com.example.ui.theme.RepostEmerald
import com.example.ui.theme.RpostCyan
import com.example.ui.theme.RpostViolet
import com.google.firebase.Timestamp
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RpostAvatar(
    avatarUri: String,
    displayName: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    when (avatarUri) {
        "builtin:rpost_oficial" -> {
            Image(
                painter = painterResource(id = R.drawable.img_rpost_oficial_avatar_1796833514215),
                contentDescription = "Avatar de Rpost Oficial",
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .border(1.5.dp, BadgeWhiteBorder, shape),
                contentScale = ContentScale.Crop
            )
        }
        "builtin:rpost_ai" -> {
            Image(
                painter = painterResource(id = R.drawable.img_rpost_ai_avatar_1796833514878),
                contentDescription = "Avatar de Rpost AI",
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .border(1.5.dp, BadgeAiPurple, shape),
                contentScale = ContentScale.Crop
            )
        }
        else -> {
            if (avatarUri.isNotBlank()) {
                AsyncImage(
                    model = avatarUri,
                    contentDescription = "Avatar de $displayName",
                    modifier = modifier
                        .size(size)
                        .clip(shape)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), shape),
                    contentScale = ContentScale.Crop
                )
            } else {
                val initials = displayName.trim().split(" ")
                    .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                    .take(2)
                    .joinToString("")
                    .ifBlank { "R" }
                Box(
                    modifier = modifier
                        .size(size)
                        .clip(shape)
                        .background(
                            Brush.linearGradient(listOf(RpostViolet, RpostCyan))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun BadgeIconWithTooltip(
    badge: BadgeType,
    modifier: Modifier = Modifier
) {
    if (badge == BadgeType.NONE) return
    var showTooltip by remember { mutableStateOf(false) }

    val tint = when (badge) {
        BadgeType.BROWN -> BadgeBrown
        BadgeType.BLUE -> BadgeBlue
        BadgeType.RED -> BadgeRed
        BadgeType.YELLOW -> BadgeYellow
        BadgeType.GREEN -> BadgeGreen
        BadgeType.WHITE -> BadgeWhite
        BadgeType.AI -> BadgeAiPurple
        BadgeType.NONE -> Color.Transparent
    }

    val icon = when (badge) {
        BadgeType.AI -> Icons.Rounded.AutoAwesome
        else -> Icons.Rounded.Verified
    }

    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(
                if (badge == BadgeType.WHITE) Color(0xFF0F172A)
                else tint.copy(alpha = 0.14f)
            )
            .clickable { showTooltip = true }
            .testTag("badge_icon_${badge.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = badge.label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }

    if (showTooltip) {
        AlertDialog(
            onDismissRequest = { showTooltip = false },
            icon = {
                Icon(
                    imageVector = icon,
                    contentDescription = badge.label,
                    tint = if (badge == BadgeType.WHITE) BadgeWhiteBorder else tint,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text(badge.label) },
            text = { Text(badge.description) },
            confirmButton = {
                TextButton(onClick = { showTooltip = false }) {
                    Text("Entendido")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(
    post: Post,
    isLiked: Boolean,
    hasVotedPoll: Boolean,
    translationState: TranslationUiState?,
    userTargetLanguage: RpostLanguage,
    onAppearCheckAutoTranslate: () -> Unit,
    onToggleTranslation: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onQuoteClick: () -> Unit,
    onShareClick: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onAuthorClick: (String) -> Unit,
    onHashtagClick: (String) -> Unit,
    onPostClick: () -> Unit,
    onReport: (ReportReason, String) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(post.id) {
        onAppearCheckAutoTranslate()
    }

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var showMenu by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val likeTint by animateColorAsState(
        targetValue = if (isLiked) LikeRose else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "likeTint"
    )

    val displayText = if (translationState != null &&
        translationState.translatedText != null &&
        !translationState.showingOriginal
    ) {
        translationState.translatedText
    } else {
        post.content
    }

    val sourceLang = RpostLanguage.fromCode(post.language)
    val canTranslate = sourceLang != userTargetLanguage

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onPostClick() }
            .testTag("post_card_${post.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RpostAvatar(
                    avatarUri = post.authorAvatarUri,
                    displayName = post.authorDisplayName,
                    size = 44.dp,
                    modifier = Modifier.clickable { onAuthorClick(post.authorId) }
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAuthorClick(post.authorId) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (post.resolvedBadge != BadgeType.NONE) {
                            Spacer(modifier = Modifier.width(4.dp))
                            BadgeIconWithTooltip(badge = post.resolvedBadge)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "@${post.authorUsername}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = " · ${formatRelativeTime(post.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("post_menu_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Más opciones",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        if (canTranslate) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (translationState?.translatedText != null && !translationState.showingOriginal)
                                            "Ver texto original"
                                        else
                                            "Traducir a ${userTargetLanguage.nativeName}"
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Translate, contentDescription = null)
                                },
                                onClick = {
                                    showMenu = false
                                    onToggleTranslation()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Reportar publicación") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                showMenu = false
                                showReportDialog = true
                            }
                        )
                    }
                }
            }

            // Category & Promotion chips
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = post.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (post.promotion) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = BadgeYellow.copy(alpha = 0.18f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = "Promoción",
                                tint = BadgeYellow,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Promoción",
                                style = MaterialTheme.typography.labelSmall,
                                color = BadgeYellow
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = sourceLang.code.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Translation indicator pill
            if (translationState?.isTranslating == true) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "🌐 Traduciendo del ${sourceLang.displayName}...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            } else if (translationState?.translatedText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.clickable { onToggleTranslation() }
                ) {
                    Text(
                        text = if (translationState.showingOriginal) {
                            "Mostrando original (${sourceLang.displayName}) · Ver traducción"
                        } else {
                            "🌐 Traducido del ${sourceLang.displayName} · Ver original"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else if (canTranslate) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "🌐 Traducir del ${sourceLang.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .clickable { onToggleTranslation() }
                        .padding(vertical = 2.dp)
                )
            }

            // Content with clickable #hashtags and @mentions
            Spacer(modifier = Modifier.height(8.dp))
            RichPostText(
                text = displayText,
                onHashtagClick = onHashtagClick,
                onPostClick = onPostClick
            )

            // External link (Professional feature)
            if (post.externalLink.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching { uriHandler.openUri(post.externalLink) }
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = "Enlace externo",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = post.externalLink,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Media grid (up to 4 images or 1 video)
            if (post.mediaUrls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                if (post.resolvedMediaType == MediaType.VIDEO) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0F172A)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = post.mediaUrls.first(),
                            contentDescription = "Video adjunto",
                            modifier = Modifier.fillMaxWidth().height(180.dp),
                            contentScale = ContentScale.Crop
                        )
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleFilled,
                            contentDescription = "Reproducir video",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(52.dp)
                        )
                    }
                } else {
                    val urls = post.mediaUrls.take(4)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        urls.forEach { uri ->
                            AsyncImage(
                                model = uri,
                                contentDescription = "Imagen de publicación",
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(if (urls.size == 1) 16f / 9f else 1f)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }

            // Poll
            if (post.hasPoll) {
                Spacer(modifier = Modifier.height(10.dp))
                PollSection(
                    post = post,
                    hasVoted = hasVotedPoll,
                    onVote = onVotePoll
                )
            }

            // Quoted Post preview
            if (post.quotedPostId.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = post.quotedPostAuthor.ifBlank { "@usuario" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = post.quotedPostContent,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Action Bar
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionCounterButton(
                    icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    count = post.likesCount,
                    tint = likeTint,
                    contentDescription = "Me gusta",
                    testTag = "like_button_${post.id}",
                    onClick = onLikeClick
                )
                ActionCounterButton(
                    icon = Icons.AutoMirrored.Rounded.Comment,
                    count = post.commentsCount,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = "Comentar",
                    testTag = "comment_button_${post.id}",
                    onClick = onCommentClick
                )
                ActionCounterButton(
                    icon = Icons.Rounded.FormatQuote,
                    count = post.quotesCount,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = "Citar",
                    testTag = "quote_button_${post.id}",
                    onClick = onQuoteClick
                )
                ActionCounterButton(
                    icon = Icons.Rounded.Share,
                    count = post.sharesCount,
                    tint = RepostEmerald.copy(alpha = 0.85f),
                    contentDescription = "Compartir",
                    testTag = "share_button_${post.id}",
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${post.authorDisplayName} (@${post.authorUsername}) en RPOST:\n${post.content}"
                            )
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Compartir publicación"))
                        }
                        onShareClick()
                    }
                )
            }
        }
    }

    if (showReportDialog) {
        ReportPostDialog(
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                showReportDialog = false
                onReport(reason, details)
            }
        )
    }
}

@Composable
private fun RichPostText(
    text: String,
    onHashtagClick: (String) -> Unit,
    onPostClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val baseColor = MaterialTheme.colorScheme.onSurface

    val annotated = remember(text, primaryColor, secondaryColor, baseColor) {
        buildAnnotatedString {
            val tokenRegex = Regex("([#@][\\p{L}\\p{N}_]+)")
            var lastIndex = 0
            for (match in tokenRegex.findAll(text)) {
                if (match.range.first > lastIndex) {
                    withStyle(SpanStyle(color = baseColor)) {
                        append(text.substring(lastIndex, match.range.first))
                    }
                }
                val token = match.value
                if (token.startsWith("#")) {
                    val raw = token.drop(1).lowercase(Locale.ROOT)
                    val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
                        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                        .replace(Regex("[^a-z0-9_]"), "")
                    pushStringAnnotation(tag = "HASHTAG", annotation = normalized)
                    withStyle(SpanStyle(color = secondaryColor, fontWeight = FontWeight.SemiBold)) {
                        append(token)
                    }
                    pop()
                } else {
                    withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
                        append(token)
                    }
                }
                lastIndex = match.range.last + 1
            }
            if (lastIndex < text.length) {
                withStyle(SpanStyle(color = baseColor)) {
                    append(text.substring(lastIndex))
                }
            }
        }
    }

    ClickableText(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge,
        onClick = { offset ->
            val tagAnn = annotated.getStringAnnotations(tag = "HASHTAG", start = offset, end = offset)
                .firstOrNull()
            if (tagAnn != null && tagAnn.item.isNotBlank()) {
                onHashtagClick(tagAnn.item)
            } else {
                onPostClick()
            }
        }
    )
}

@Composable
private fun PollSection(
    post: Post,
    hasVoted: Boolean,
    onVote: (Int) -> Unit
) {
    val totalVotes = post.pollVotes.sum().coerceAtLeast(0L)
    val isExpired = post.pollExpiresAtMillis > 0 && System.currentTimeMillis() > post.pollExpiresAtMillis
    val showResults = hasVoted || isExpired

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Poll,
                    contentDescription = "Encuesta",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isExpired) "Encuesta finalizada · $totalVotes votos"
                    else "Encuesta activa · $totalVotes votos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            post.pollOptions.forEachIndexed { index, option ->
                val votes = post.pollVotes.getOrNull(index) ?: 0L
                val pct = if (totalVotes > 0L) (votes.toFloat() / totalVotes.toFloat()) else 0f
                val pctLabel = "${(pct * 100).toInt()}%"

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clickable(enabled = !showResults) { onVote(index) }
                        .testTag("poll_option_${post.id}_$index")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (showResults) {
                                Text(
                                    text = pctLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (showResults) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionCounterButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Long,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = formatCompactCount(count),
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}

@Composable
fun ReportPostDialog(
    onDismiss: () -> Unit,
    onSubmit: (ReportReason, String) -> Unit
) {
    var selectedReason by remember { mutableStateOf(ReportReason.SPAM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reportar publicación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Selecciona el motivo del reporte:",
                    style = MaterialTheme.typography.bodyMedium
                )
                ReportReason.entries.forEach { reason ->
                    val selected = reason == selectedReason
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = reason.label,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(selectedReason, "") }) {
                Text("Enviar reporte")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "ahora"
    val diffMs = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1 -> "ahora"
        mins < 60 -> "${mins}m"
        hours < 24 -> "${hours}h"
        days < 7 -> "${days}d"
        else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp.toDate().time))
    }
}

fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000f)
        count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000f)
        else -> count.toString()
    }
}
