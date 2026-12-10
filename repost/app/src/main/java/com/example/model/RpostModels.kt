package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class RpostLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String
) {
    ES("es", "Español", "Español"),
    EN("en", "Inglés", "English"),
    JA("ja", "Japonés", "日本語"),
    PT("pt", "Portugués", "Português"),
    FR("fr", "Francés", "Français"),
    DE("de", "Alemán", "Deutsch"),
    IT("it", "Italiano", "Italiano"),
    HI("hi", "Hindi", "हिन्दी"),
    ZH_TW("zh-TW", "Chino Tradicional", "繁體中文");

    companion object {
        fun fromCode(code: String?): RpostLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ES
    }
}

object RpostCategories {
    val generalCategories = listOf(
        "Tecnología",
        "Deportes",
        "Música",
        "Cine y TV",
        "Videojuegos",
        "Actualidad",
        "Ciencia",
        "Arte y Cultura",
        "Moda",
        "Gastronomía"
    )
    const val PROMOTION = "Promoción"
}

enum class AccountType(val label: String) {
    USER("Usuario"),
    PROFESSIONAL("Profesional");

    companion object {
        fun fromRaw(raw: String?): AccountType =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

enum class BadgeType(
    val label: String,
    val description: String,
    val priority: Int
) {
    WHITE(
        label = "Insignia Blanca Oficial",
        description = "Exclusiva de @RpostOficial. Prevalece sobre todas las demás insignias.",
        priority = 7
    ),
    AI(
        label = "Insignia Especial IA",
        description = "Cuenta oficial de inteligencia artificial @RpostAi. Menciona @RpostAi en comentarios para obtener respuestas automáticas.",
        priority = 6
    ),
    RED(
        label = "Insignia Roja",
        description = "Creador destacado que ha alcanzado 100,000 seguidores en RPOST.",
        priority = 5
    ),
    BLUE(
        label = "Insignia Azul",
        description = "Referente de la comunidad al alcanzar 20,000 seguidores.",
        priority = 4
    ),
    BROWN(
        label = "Insignia Carmelita",
        description = "Creador verificado al alcanzar 5,000 seguidores.",
        priority = 3
    ),
    YELLOW(
        label = "Insignia Amarilla Pro",
        description = "Cuenta profesional verificada con más de 50,000 seguidores.",
        priority = 2
    ),
    GREEN(
        label = "Insignia Verde Fundador",
        description = "Pionero de RPOST: una de las primeras 50 cuentas registradas en la plataforma.",
        priority = 1
    ),
    NONE(
        label = "Sin insignia",
        description = "Alcanza hitos de seguidores o sé de los primeros 50 usuarios para desbloquear insignias.",
        priority = 0
    );

    companion object {
        fun fromRaw(raw: String?): BadgeType =
            entries.firstOrNull { it.name == raw } ?: NONE

        /**
         * Hierarchy: WHITE (prevails over all) > AI > RED (100k) > BLUE (20k) > BROWN (5k) > YELLOW (>50k Pro) > GREEN (first 50)
         */
        fun computeDisplayBadge(
            userId: String,
            followersCount: Long,
            accountType: AccountType,
            earlyAdopterGreen: Boolean
        ): BadgeType {
            if (userId == OfficialIds.RPOST_OFICIAL) return WHITE
            if (userId == OfficialIds.RPOST_AI) return AI
            if (followersCount >= 100_000L) return RED
            if (followersCount >= 20_000L) return BLUE
            if (followersCount >= 5_000L) return BROWN
            if (accountType == AccountType.PROFESSIONAL && followersCount > 50_000L) return YELLOW
            if (earlyAdopterGreen) return GREEN
            return NONE
        }
    }
}

object OfficialIds {
    const val RPOST_OFICIAL = "rpost_oficial"
    const val RPOST_AI = "rpost_ai"
}

enum class WhoCanReply(val label: String) {
    EVERYONE("Todos pueden responder"),
    FOLLOWERS("Solo seguidores"),
    MENTIONS("Solo cuentas mencionadas");

    companion object {
        fun fromRaw(raw: String?): WhoCanReply =
            entries.firstOrNull { it.name == raw } ?: EVERYONE
    }
}

enum class WhoCanView(val label: String) {
    EVERYONE("Público (Todos)"),
    FOLLOWERS("Solo seguidores");

    companion object {
        fun fromRaw(raw: String?): WhoCanView =
            entries.firstOrNull { it.name == raw } ?: EVERYONE
    }
}

enum class MediaType {
    NONE,
    IMAGE,
    VIDEO;

    companion object {
        fun fromRaw(raw: String?): MediaType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class NotificationType(val label: String) {
    LIKE("Me gusta"),
    COMMENT("Comentario"),
    FOLLOW("Nuevo seguidor"),
    SHARE("Compartido"),
    QUOTE("Citado"),
    BADGE("Nueva insignia"),
    AI_REPLY("Respuesta de @RpostAi");

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: COMMENT
    }
}

enum class ReportReason(val label: String) {
    WRONG_CATEGORY("Categoría incorrecta"),
    SENSITIVE_CONTENT("Contenido sensible"),
    SPAM("Spam o engañoso"),
    HATE_SPEECH("Discurso de odio"),
    HARASSMENT("Acoso o intimidación")
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUri: String = "",
    val accountType: String = AccountType.USER.name,
    val activeBadge: String = BadgeType.NONE.name,
    val earlyAdopterGreen: Boolean = false,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val whoCanReply: String = WhoCanReply.EVERYONE.name,
    val whoCanView: String = WhoCanView.EVERYONE.name,
    val likesPublic: Boolean = true,
    @get:PropertyName("isOfficial") @PropertyName("isOfficial")
    val isOfficial: Boolean = false,
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedAccountType: AccountType get() = AccountType.fromRaw(accountType)
    val resolvedBadge: BadgeType get() = BadgeType.fromRaw(activeBadge)
    val resolvedWhoCanReply: WhoCanReply get() = WhoCanReply.fromRaw(whoCanReply)
    val resolvedWhoCanView: WhoCanView get() = WhoCanView.fromRaw(whoCanView)
    val maxPostChars: Int get() = if (resolvedAccountType == AccountType.PROFESSIONAL) 1000 else 280
}

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val birthDateIso: String = "2000-01-01",
    val defaultLanguage: String = RpostLanguage.ES.code,
    val understoodLanguages: List<String> = listOf(RpostLanguage.ES.code),
    val autoTranslateEnabled: Boolean = true,
    val interestCategories: List<String> = listOf("Tecnología", "Ciencia", "Actualidad"),
    val darkTheme: Boolean = true,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorBadge: String = BadgeType.NONE.name,
    val authorAccountType: String = AccountType.USER.name,
    val authorAvatarUri: String = "",
    val content: String = "",
    val language: String = RpostLanguage.ES.code,
    val category: String = "Tecnología",
    val promotion: Boolean = false,
    val externalLink: String = "",
    val hashtags: List<String> = emptyList(),
    val mediaUrls: List<String> = emptyList(),
    val mediaType: String = MediaType.NONE.name,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: List<Long> = emptyList(),
    val pollExpiresAtMillis: Long = 0L,
    val quotedPostId: String = "",
    val quotedPostAuthor: String = "",
    val quotedPostContent: String = "",
    val whoCanView: String = WhoCanView.EVERYONE.name,
    val whoCanReply: String = WhoCanReply.EVERYONE.name,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val quotesCount: Long = 0L,
    val viewsCount: Long = 0L,
    val pinnedCommentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedBadge: BadgeType get() = BadgeType.fromRaw(authorBadge)
    val resolvedAccountType: AccountType get() = AccountType.fromRaw(authorAccountType)
    val resolvedMediaType: MediaType get() = MediaType.fromRaw(mediaType)
    val hasPoll: Boolean get() = pollOptions.size >= 2
}

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val parentCommentId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorBadge: String = BadgeType.NONE.name,
    val authorAvatarUri: String = "",
    val content: String = "",
    val likesCount: Long = 0L,
    val pinned: Boolean = false,
    val aiReply: Boolean = false,
    val triggeredByUserId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedBadge: BadgeType get() = BadgeType.fromRaw(authorBadge)
}

@Keep
@IgnoreExtraProperties
data class HashtagInfo(
    @DocumentId val id: String = "",
    val tag: String = "",
    val usageCount: Long = 0L,
    @ServerTimestamp val lastUsedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorUsername: String = "",
    val actorDisplayName: String = "",
    val type: String = NotificationType.COMMENT.name,
    val postId: String = "",
    val message: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val resolvedType: NotificationType get() = NotificationType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class StatsProfessional(
    @DocumentId val id: String = "",
    val userId: String = "",
    val views7d: Long = 0L,
    val interactions7d: Long = 0L,
    val newFollowers7d: Long = 0L,
    val dailyViews: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BadgeHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badge: String = BadgeType.NONE.name,
    val reason: String = "",
    val followersAtAward: Long = 0L,
    @ServerTimestamp val awardedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRecord(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followingId: String = "",
    val followingUsername: String = "",
    val followerUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetId: String = "",
    val targetType: String = "POST",
    val postId: String = "",
    @get:PropertyName("isPublicLike") @PropertyName("isPublicLike")
    val isPublicLike: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PostDraft(
    val content: String = "",
    val category: String = "Tecnología",
    val externalLink: String = "",
    val languageCode: String = RpostLanguage.ES.code,
    val promotion: Boolean = false,
    val pollOptions: List<String> = emptyList(),
    val pollHours: Int = 24
)

data class TranslationUiState(
    val translatedText: String? = null,
    val sourceLanguage: RpostLanguage = RpostLanguage.ES,
    val targetLanguage: RpostLanguage = RpostLanguage.ES,
    val isTranslating: Boolean = false,
    val showingOriginal: Boolean = false,
    val errorMessage: String? = null
)

data class PendingRegistrationDraft(
    val displayName: String = "",
    val username: String = "",
    val gmail: String = "",
    val birthDateIso: String = "2000-05-15",
    val accountType: AccountType = AccountType.USER,
    val avatarUri: String = "",
    val bio: String = "",
    val defaultLanguage: RpostLanguage = RpostLanguage.ES,
    val interestCategories: List<String> = listOf("Tecnología", "Ciencia", "Actualidad")
)

