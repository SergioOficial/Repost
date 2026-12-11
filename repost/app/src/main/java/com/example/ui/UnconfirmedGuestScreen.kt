package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiRepository
import com.example.model.AccountType
import com.example.model.BadgeType
import com.example.model.MediaType
import com.example.model.OfficialIds
import com.example.model.Post
import com.example.model.RpostLanguage
import com.example.model.TranslationUiState
import com.example.ui.theme.RpostCyan
import com.example.ui.theme.RpostTheme
import com.example.ui.theme.RpostViolet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnconfirmedGuestScreen(
    onExitToAuth: () -> Unit
) {
    BackHandler(onBack = onExitToAuth)

    val scope = rememberCoroutineScope()
    val aiRepository = remember { AiRepository() }
    val snackbarHostState = remember { SnackbarHostState() }

    var darkTheme by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Inicio, 1 = Explorar, 2 = Perfil
    var targetLanguage by remember { mutableStateOf(RpostLanguage.ES) }
    var translations by remember { mutableStateOf<Map<String, TranslationUiState>>(emptyMap()) }
    var limitDialogAction by remember { mutableStateOf<String?>(null) }

    val showcasePosts = remember {
        listOf(
            Post(
                id = "guest_rpost_welcome",
                authorId = OfficialIds.RPOST_OFICIAL,
                authorUsername = "RpostOficial",
                authorDisplayName = "Rpost Oficial",
                authorBadge = BadgeType.WHITE.name,
                authorAccountType = AccountType.PROFESSIONAL.name,
                authorAvatarUri = "builtin:rpost_oficial",
                content = "¡Bienvenidos a #RPOST! Estás explorando en modo sin confirmar. Puedes leer publicaciones oficiales y probar la traducción en 9 idiomas, pero no podrás publicar ni comentar hasta verificar tu cuenta. #tecnologia #rpost",
                language = RpostLanguage.ES.code,
                category = "Actualidad",
                hashtags = listOf("rpost", "tecnologia"),
                mediaType = MediaType.NONE.name,
                likesCount = 184L,
                commentsCount = 12L,
                sharesCount = 29L,
                quotesCount = 8L
            ),
            Post(
                id = "guest_rpost_ai_en",
                authorId = OfficialIds.RPOST_AI,
                authorUsername = "RpostAi",
                authorDisplayName = "Rpost AI",
                authorBadge = BadgeType.AI.name,
                authorAccountType = AccountType.PROFESSIONAL.name,
                authorAvatarUri = "builtin:rpost_ai",
                content = "Hello from @RpostAi! Tap Translate on this card to test real-time AI translation into Español, Français, 日本語, and 6 more languages. Verify your account to unlock posting and AI replies! #ai #ciencia",
                language = RpostLanguage.EN.code,
                category = "Ciencia",
                hashtags = listOf("ai", "ciencia"),
                mediaType = MediaType.NONE.name,
                likesCount = 96L,
                commentsCount = 5L,
                sharesCount = 14L,
                quotesCount = 4L
            ),
            Post(
                id = "guest_rpost_ja",
                authorId = OfficialIds.RPOST_OFICIAL,
                authorUsername = "RpostOficial",
                authorDisplayName = "Rpost Oficial",
                authorBadge = BadgeType.WHITE.name,
                authorAccountType = AccountType.PROFESSIONAL.name,
                authorAvatarUri = "builtin:rpost_oficial",
                content = "世界中のクリエイターとつながろう！RPOSTなら日本語の投稿も自動であなたの言語に翻訳されます。#videojuegos #tecnologia",
                language = RpostLanguage.JA.code,
                category = "Videojuegos",
                hashtags = listOf("videojuegos", "tecnologia"),
                mediaType = MediaType.NONE.name,
                likesCount = 132L,
                commentsCount = 9L,
                sharesCount = 18L,
                quotesCount = 5L
            )
        )
    }

    fun showBlockedAction(actionLabel: String) {
        limitDialogAction = actionLabel
    }

    fun toggleTranslation(post: Post) {
        val current = translations[post.id]
        if (current?.translatedText != null) {
            translations = translations + (post.id to current.copy(showingOriginal = !current.showingOriginal))
            return
        }
        val source = RpostLanguage.fromCode(post.language)
        if (source == targetLanguage) {
            scope.launch {
                snackbarHostState.showSnackbar("Esta publicación ya está en ${targetLanguage.displayName}.")
            }
            return
        }
        translations = translations + (
            post.id to TranslationUiState(
                sourceLanguage = source,
                targetLanguage = targetLanguage,
                isTranslating = true
            )
        )
        scope.launch {
            aiRepository.translateText(post.content, source, targetLanguage)
                .onSuccess { translated ->
                    translations = translations + (
                        post.id to TranslationUiState(
                            translatedText = translated,
                            sourceLanguage = source,
                            targetLanguage = targetLanguage,
                            isTranslating = false,
                            showingOriginal = false
                        )
                    )
                }
                .onFailure { err ->
                    translations = translations + (
                        post.id to TranslationUiState(
                            sourceLanguage = source,
                            targetLanguage = targetLanguage,
                            isTranslating = false,
                            errorMessage = err.localizedMessage
                        )
                    )
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "No se pudo traducir en este momento.")
                }
        }
    }

    RpostTheme(darkTheme = darkTheme) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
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
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("RPOST", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Modo sin confirmar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onExitToAuth, modifier = Modifier.testTag("guest_back_to_auth")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver al acceso")
                        }
                    },
                    actions = {
                        IconButton(onClick = { darkTheme = !darkTheme }) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Cambiar tema"
                            )
                        }
                        TextButton(onClick = onExitToAuth, modifier = Modifier.testTag("guest_verify_button")) {
                            Text("Verificar")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = {
                            Icon(
                                if (selectedTab == 0) Icons.Rounded.Home else Icons.Outlined.Home,
                                contentDescription = "Inicio"
                            )
                        },
                        label = { Text("Inicio") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = {
                            Icon(
                                if (selectedTab == 1) Icons.Rounded.Explore else Icons.Outlined.Explore,
                                contentDescription = "Explorar"
                            )
                        },
                        label = { Text("Explorar") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { showBlockedAction("publicar nuevos RPOST") },
                        icon = {
                            Icon(
                                Icons.Rounded.AddCircle,
                                contentDescription = "Publicar (bloqueado)",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        label = { Text("Crear") },
                        modifier = Modifier.testTag("guest_blocked_create")
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = {
                            Icon(
                                if (selectedTab == 2) Icons.Rounded.Person else Icons.Outlined.Person,
                                contentDescription = "Cuenta"
                            )
                        },
                        label = { Text("Cuenta") }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                ) {
                    // Persistent Read-Only Notice Banner
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Sin confirmar: solo lectura. No puedes publicar ni comentar.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onExitToAuth) {
                                Text("Confirmar")
                            }
                        }
                    }

                    when (selectedTab) {
                        0, 1 -> {
                            LazyColumn(
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "Idioma de lectura (prueba de traducción IA):",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                listOf(RpostLanguage.ES, RpostLanguage.EN, RpostLanguage.FR, RpostLanguage.JA).forEach { lang ->
                                                    FilterChip(
                                                        selected = targetLanguage == lang,
                                                        onClick = {
                                                            targetLanguage = lang
                                                            translations = emptyMap()
                                                        },
                                                        label = { Text(lang.displayName) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                items(showcasePosts, key = { it.id }) { post ->
                                    PostCard(
                                        post = post,
                                        isLiked = false,
                                        hasVotedPoll = false,
                                        translationState = translations[post.id],
                                        userTargetLanguage = targetLanguage,
                                        onAppearCheckAutoTranslate = {},
                                        onToggleTranslation = { toggleTranslation(post) },
                                        onLikeClick = { showBlockedAction("dar Me gusta") },
                                        onCommentClick = { showBlockedAction("comentar publicaciones") },
                                        onQuoteClick = { showBlockedAction("citar publicaciones") },
                                        onShareClick = { showBlockedAction("compartir publicaciones") },
                                        onVotePoll = { showBlockedAction("votar en encuestas") },
                                        onAuthorClick = {},
                                        onHashtagClick = { tag ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Hashtag #$tag (verifica tu cuenta para explorar el feed completo)")
                                            }
                                        },
                                        onPostClick = { showBlockedAction("abrir hilos y comentar") },
                                        onReport = { _, _ -> showBlockedAction("reportar contenido") }
                                    )
                                }
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Text(
                                            text = "Cuenta sin confirmar",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Actualmente tienes límites activos: puedes leer publicaciones de muestra y probar traducciones, pero no puedes publicar, comentar, votar ni seguir cuentas.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(16.dp))
                                        Button(
                                            onClick = onExitToAuth,
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Text("Volver para confirmar / iniciar sesión")
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = onExitToAuth,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Salir del modo limitado")
                                }

                                Spacer(Modifier.weight(1f))
                                AppCreditsFooter()
                            }
                        }
                    }
                }
            }
        }
    }

    if (limitDialogAction != null) {
        AlertDialog(
            onDismissRequest = { limitDialogAction = null },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = { Text("Modo sin confirmar") },
            text = {
                Text(
                    "No tienes permiso para ${limitDialogAction} porque entraste sin confirmar tu cuenta. Verifica tu sesión para desbloquear todas las funciones de RPOST."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        limitDialogAction = null
                        onExitToAuth()
                    }
                ) {
                    Text("Ir a verificar")
                }
            },
            dismissButton = {
                TextButton(onClick = { limitDialogAction = null }) {
                    Text("Seguir leyendo")
                }
            }
        )
    }
}
