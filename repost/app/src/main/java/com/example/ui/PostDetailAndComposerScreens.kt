package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AccountType
import com.example.model.Comment
import com.example.model.MediaType
import com.example.model.Post
import com.example.model.PostDraft
import com.example.model.PublicProfile
import com.example.model.ReportReason
import com.example.model.RpostCategories
import com.example.model.RpostLanguage
import com.example.model.TranslationUiState
import com.example.model.UserPrivate
import com.example.ui.theme.BadgeAiPurple
import com.example.ui.theme.LikeRose

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostComposerScreen(
    author: PublicProfile,
    userPrivate: UserPrivate?,
    savedDraft: PostDraft,
    quotedPost: Post?,
    isSubmitting: Boolean,
    extractHashtags: (String) -> List<String>,
    onPublish: (
        content: String,
        language: RpostLanguage,
        category: String,
        isPromotion: Boolean,
        externalLink: String,
        mediaUrls: List<String>,
        mediaType: MediaType,
        pollOptions: List<String>,
        pollDurationHours: Int
    ) -> Unit,
    onSaveDraft: (PostDraft) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler(onBack = onCancel)

    val isPro = author.resolvedAccountType == AccountType.PROFESSIONAL
    val maxChars = author.maxPostChars

    var content by remember(savedDraft.content) { mutableStateOf(savedDraft.content) }
    var selectedLanguage by remember(savedDraft.languageCode, userPrivate?.defaultLanguage) {
        mutableStateOf(
            RpostLanguage.fromCode(
                if (savedDraft.content.isNotBlank()) savedDraft.languageCode else userPrivate?.defaultLanguage
            )
        )
    }
    var selectedCategory by remember(savedDraft.category) {
        mutableStateOf(savedDraft.category.ifBlank { "Tecnología" })
    }
    var isPromotion by remember(savedDraft.promotion) { mutableStateOf(savedDraft.promotion && isPro) }
    var externalLink by remember(savedDraft.externalLink) { mutableStateOf(savedDraft.externalLink) }

    var mediaUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var mediaType by remember { mutableStateOf(MediaType.NONE) }

    var showPollEditor by remember { mutableStateOf(savedDraft.pollOptions.size >= 2) }
    val pollOptions = remember(savedDraft.pollOptions) {
        mutableStateListOf<String>().apply {
            if (savedDraft.pollOptions.size >= 2) {
                addAll(savedDraft.pollOptions)
            } else {
                add("")
                add("")
            }
        }
    }
    var pollHours by remember(savedDraft.pollHours) { mutableIntStateOf(savedDraft.pollHours.coerceIn(1, 168)) }

    val detectedHashtags = remember(content) { extractHashtags(content) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            mediaUrls = uris.take(4).map { it.toString() }
            mediaType = MediaType.IMAGE
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            mediaUrls = listOf(uri.toString())
            mediaType = MediaType.VIDEO
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Crear RPOST", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onCancel, modifier = Modifier.testTag("composer_cancel_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancelar")
                }
            },
            actions = {
                TextButton(
                    onClick = {
                        onSaveDraft(
                            PostDraft(
                                content = content,
                                category = selectedCategory,
                                externalLink = externalLink,
                                languageCode = selectedLanguage.code,
                                promotion = isPromotion,
                                pollOptions = if (showPollEditor) pollOptions.toList() else emptyList(),
                                pollHours = pollHours
                            )
                        )
                    },
                    modifier = Modifier.testTag("save_draft_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Borrador")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RpostAvatar(avatarUri = author.avatarUri, displayName = author.displayName, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(author.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (isPro) "Modo Profesional · hasta 1000 caracteres" else "Usuario · hasta 280 caracteres",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { if (it.length <= maxChars) content = it },
                placeholder = { Text("¿Qué está pasando en tu mundo? Usa #hashtags...") },
                minLines = 4,
                maxLines = 9,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("composer_content_input")
            )

            // Character progress
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                LinearProgressIndicator(
                    progress = { (content.length.toFloat() / maxChars.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${content.length}/$maxChars",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (content.length >= maxChars) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Real-time Hashtag detection preview
            if (detectedHashtags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    detectedHashtags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Quoted Post preview
            if (quotedPost != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "Citando a @${quotedPost.authorUsername}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(quotedPost.content, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                    }
                }
            }

            // Media Attachments Preview
            if (mediaUrls.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(mediaUrls) { uri ->
                        Box {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Adjunto seleccionado",
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = {
                                    mediaUrls = mediaUrls - uri
                                    if (mediaUrls.isEmpty()) mediaType = MediaType.NONE
                                },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Quitar adjunto")
                            }
                        }
                    }
                }
            }

            // Media & Poll Toolbar
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("pick_images_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fotos (4)")
                }
                OutlinedButton(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    modifier = Modifier.testTag("pick_video_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Video")
                }
                OutlinedButton(
                    onClick = { showPollEditor = !showPollEditor },
                    modifier = Modifier.testTag("toggle_poll_button")
                ) {
                    Icon(Icons.Rounded.Poll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Encuesta")
                }
            }

            // Poll Builder
            if (showPollEditor) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Encuesta (2 a 4 opciones, no editable)", style = MaterialTheme.typography.titleSmall)
                        pollOptions.forEachIndexed { idx, value ->
                            OutlinedTextField(
                                value = value,
                                onValueChange = { if (it.length <= 60) pollOptions[idx] = it },
                                label = { Text("Opción ${idx + 1}") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (pollOptions.size < 4) {
                            TextButton(onClick = { pollOptions.add("") }) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Añadir opción")
                            }
                        }
                        Text("Duración de la encuesta:", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1 to "1h", 6 to "6h", 24 to "24h", 72 to "3d", 168 to "7d").forEach { (hrs, label) ->
                                FilterChip(
                                    selected = pollHours == hrs,
                                    onClick = { pollHours = hrs },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            // Language & Category
            Text("Idioma de la publicación", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RpostLanguage.entries) { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { selectedLanguage = lang },
                        label = { Text(lang.displayName) }
                    )
                }
            }

            Text("Categoría", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RpostCategories.generalCategories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat && !isPromotion,
                        onClick = {
                            selectedCategory = cat
                            isPromotion = false
                        },
                        label = { Text(cat) }
                    )
                }
                if (isPro) {
                    FilterChip(
                        selected = isPromotion,
                        onClick = {
                            isPromotion = !isPromotion
                            if (isPromotion) selectedCategory = RpostCategories.PROMOTION
                        },
                        label = { Text("⭐ Promoción (Pro)") }
                    )
                }
            }

            // Professional External Link
            if (isPro) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Marcar como Promoción", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isPromotion,
                        onCheckedChange = {
                            isPromotion = it
                            if (it) selectedCategory = RpostCategories.PROMOTION
                        }
                    )
                }
                OutlinedTextField(
                    value = externalLink,
                    onValueChange = { if (it.length <= 500) externalLink = it },
                    label = { Text("Enlace externo (Exclusivo Profesional)") },
                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Bottom Publish Bar
        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isSubmitting,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        onPublish(
                            content,
                            selectedLanguage,
                            selectedCategory,
                            isPromotion,
                            externalLink,
                            mediaUrls,
                            mediaType,
                            if (showPollEditor) pollOptions.toList() else emptyList(),
                            pollHours
                        )
                    },
                    enabled = !isSubmitting && content.isNotBlank(),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                        .testTag("publish_post_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Publicar")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    post: Post,
    comments: List<Comment>,
    currentProfile: PublicProfile,
    userPrivate: UserPrivate?,
    likedTargetIds: Set<String>,
    votedPolls: Set<String>,
    translations: Map<String, TranslationUiState>,
    isAiReplying: Boolean,
    isSubmittingComment: Boolean,
    onBack: () -> Unit,
    onCheckAutoTranslate: (Post) -> Unit,
    onToggleTranslation: (Post) -> Unit,
    onLikePost: (Post) -> Unit,
    onQuotePost: (Post) -> Unit,
    onSharePost: (Post) -> Unit,
    onVotePoll: (Post, Int) -> Unit,
    onAuthorClick: (String) -> Unit,
    onHashtagClick: (String) -> Unit,
    onReport: (Post, ReportReason, String) -> Unit,
    onSubmitComment: (parentCommentId: String, text: String, onDone: () -> Unit) -> Unit,
    onLikeComment: (Comment) -> Unit,
    onPinComment: (Comment) -> Unit,
    onDeleteComment: (Comment) -> Unit
) {
    BackHandler(onBack = onBack)

    var commentText by remember { mutableStateOf("") }
    var replyTargetComment by remember { mutableStateOf<Comment?>(null) }
    val targetLanguage = RpostLanguage.fromCode(userPrivate?.defaultLanguage)
    val isPostAuthor = post.authorId == currentProfile.userId

    val topLevelComments = remember(comments) {
        comments.filter { it.parentCommentId.isBlank() }
    }
    val repliesByParent = remember(comments) {
        comments.filter { it.parentCommentId.isNotBlank() }.groupBy { it.parentCommentId }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Hilo de publicación", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            item {
                PostCard(
                    post = post,
                    isLiked = post.id in likedTargetIds,
                    hasVotedPoll = post.id in votedPolls,
                    translationState = translations[post.id],
                    userTargetLanguage = targetLanguage,
                    onAppearCheckAutoTranslate = { onCheckAutoTranslate(post) },
                    onToggleTranslation = { onToggleTranslation(post) },
                    onLikeClick = { onLikePost(post) },
                    onCommentClick = {},
                    onQuoteClick = { onQuotePost(post) },
                    onShareClick = { onSharePost(post) },
                    onVotePoll = { opt -> onVotePoll(post, opt) },
                    onAuthorClick = onAuthorClick,
                    onHashtagClick = onHashtagClick,
                    onPostClick = {},
                    onReport = { reason, details -> onReport(post, reason, details) }
                )
            }

            if (isAiReplying) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BadgeAiPurple.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = BadgeAiPurple
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "@RpostAi está analizando tu pregunta y redactando una respuesta...",
                                style = MaterialTheme.typography.bodySmall,
                                color = BadgeAiPurple
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Comentarios (${comments.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(topLevelComments, key = { it.id }) { comment ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommentRow(
                        comment = comment,
                        isLiked = comment.id in likedTargetIds,
                        isPostAuthor = isPostAuthor,
                        canDelete = isPostAuthor || comment.authorId == currentProfile.userId,
                        indentLevel = 0,
                        onAuthorClick = onAuthorClick,
                        onLikeClick = { onLikeComment(comment) },
                        onReplyClick = { replyTargetComment = comment },
                        onPinClick = { onPinComment(comment) },
                        onDeleteClick = { onDeleteComment(comment) }
                    )
                    val nested = repliesByParent[comment.id].orEmpty()
                    nested.forEach { reply ->
                        CommentRow(
                            comment = reply,
                            isLiked = reply.id in likedTargetIds,
                            isPostAuthor = isPostAuthor,
                            canDelete = isPostAuthor || reply.authorId == currentProfile.userId,
                            indentLevel = 1,
                            onAuthorClick = onAuthorClick,
                            onLikeClick = { onLikeComment(reply) },
                            onReplyClick = { replyTargetComment = comment },
                            onPinClick = { onPinComment(reply) },
                            onDeleteClick = { onDeleteComment(reply) }
                        )
                    }
                }
            }
        }

        // Comment Composer Bar
        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (replyTargetComment != null) {
                        Text(
                            text = "Respondiendo a @${replyTargetComment!!.authorUsername}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = { replyTargetComment = null }) {
                            Text("Cancelar")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BadgeAiPurple.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clickable {
                                    if (!commentText.contains("@RpostAi", ignoreCase = true)) {
                                        commentText = "@RpostAi $commentText"
                                    }
                                }
                                .testTag("insert_rpostai_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = BadgeAiPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Preguntar a @RpostAi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BadgeAiPurple
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { if (it.length <= 1000) commentText = it },
                        placeholder = { Text("Escribe un comentario o menciona @RpostAi...") },
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val parentId = replyTargetComment?.id.orEmpty()
                            onSubmitComment(parentId, commentText) {
                                commentText = ""
                                replyTargetComment = null
                            }
                        },
                        enabled = !isSubmittingComment && commentText.isNotBlank(),
                        modifier = Modifier.testTag("send_comment_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar comentario",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: Comment,
    isLiked: Boolean,
    isPostAuthor: Boolean,
    canDelete: Boolean,
    indentLevel: Int,
    onAuthorClick: (String) -> Unit,
    onLikeClick: () -> Unit,
    onReplyClick: () -> Unit,
    onPinClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (comment.aiReply) BadgeAiPurple.copy(alpha = 0.08f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (comment.pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (indentLevel * 24).dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (comment.pinned) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = "Fijado",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Comentario fijado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RpostAvatar(
                    avatarUri = comment.authorAvatarUri,
                    displayName = comment.authorDisplayName,
                    size = 32.dp,
                    modifier = Modifier.clickable { onAuthorClick(comment.authorId) }
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            comment.authorDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(4.dp))
                        BadgeIconWithTooltip(badge = comment.resolvedBadge)
                    }
                    Text(
                        "@${comment.authorUsername} · ${formatRelativeTime(comment.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(comment.content, style = MaterialTheme.typography.bodyMedium)

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onLikeClick) {
                    Icon(
                        if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Me gusta comentario",
                        tint = if (isLiked) LikeRose else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("${comment.likesCount}", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = onReplyClick) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = "Responder",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Responder", style = MaterialTheme.typography.labelSmall)
                }
                if (isPostAuthor && indentLevel == 0) {
                    IconButton(onClick = onPinClick) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = if (comment.pinned) "Desfijar" else "Fijar comentario",
                            tint = if (comment.pinned) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Eliminar comentario",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
