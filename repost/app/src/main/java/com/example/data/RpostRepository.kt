package com.example.data

import com.example.model.AccountType
import com.example.model.BadgeHistoryItem
import com.example.model.BadgeType
import com.example.model.Comment
import com.example.model.FollowRecord
import com.example.model.HashtagInfo
import com.example.model.LikeRecord
import com.example.model.MediaType
import com.example.model.NotificationItem
import com.example.model.NotificationType
import com.example.model.OfficialIds
import com.example.model.Post
import com.example.model.PublicProfile
import com.example.model.ReportReason
import com.example.model.RpostLanguage
import com.example.model.StatsProfessional
import com.example.model.UserPrivate
import com.example.model.WhoCanReply
import com.example.model.WhoCanView
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.Normalizer
import java.util.Locale

class RpostRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("El usuario debe iniciar sesión con Google primero.")

    private fun <T> Flow<T>.handleSnapshotErrors(path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- Real-time Streams ---

    fun observeUserPrivate(userId: String): Flow<UserPrivate?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeProfile(userId: String): Flow<PublicProfile?> = flow {
        val uid = requireUserId()
        val path = "profiles/$userId"
        emitAll(
            db.collection("profiles").document(userId)
                .snapshots()
                .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeDiscoverableProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "profiles"
        emitAll(
            db.collection("profiles")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.followersCount }
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeFeedPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("whoCanView", WhoCanView.EVERYONE.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeOwnPosts(userId: String): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("authorId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeComments(postId: String): Flow<List<Comment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postId", postId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Comment> { it.pinned }
                                .thenBy { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeFollowsForUser(userId: String): Flow<List<FollowRecord>> = flow {
        val uid = requireUserId()
        val path = "follows"
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeFollowersForUser(userId: String): Flow<List<FollowRecord>> = flow {
        val uid = requireUserId()
        val path = "follows"
        emitAll(
            db.collection("follows")
                .whereEqualTo("followingId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeUserLikes(userId: String): Flow<List<LikeRecord>> = flow {
        val uid = requireUserId()
        val path = "likes"
        emitAll(
            db.collection("likes")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LikeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observePublicUserLikes(targetUserId: String): Flow<List<LikeRecord>> = flow {
        val uid = requireUserId()
        val path = "likes"
        emitAll(
            db.collection("likes")
                .whereEqualTo("userId", targetUserId)
                .whereEqualTo("isPublicLike", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LikeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeHashtags(): Flow<List<HashtagInfo>> = flow {
        val uid = requireUserId()
        val path = "hashtags"
        emitAll(
            db.collection("hashtags")
                .whereGreaterThanOrEqualTo("usageCount", 1)
                .snapshots()
                .map { snap ->
                    snap.toObjects(HashtagInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.usageCount }
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeProfessionalStats(userId: String): Flow<StatsProfessional?> = flow {
        val uid = requireUserId()
        val path = "stats_professional/$userId"
        emitAll(
            db.collection("stats_professional").document(userId)
                .snapshots()
                .map { it.toObject(StatsProfessional::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleSnapshotErrors(path, uid)
        )
    }

    fun observeBadgeHistory(userId: String): Flow<List<BadgeHistoryItem>> = flow {
        val uid = requireUserId()
        val path = "badge_history"
        emitAll(
            db.collection("badge_history")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BadgeHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.awardedAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, uid)
        )
    }

    // --- Seeding Official Accounts & Starter Content ---

    suspend fun ensureOfficialAccountsAndStarterFeed(): Result<Unit> {
        return try {
            requireUserId()
            val oficialRef = db.collection("profiles").document(OfficialIds.RPOST_OFICIAL)
            val aiRef = db.collection("profiles").document(OfficialIds.RPOST_AI)

            val oficialSnap = oficialRef.get().await()
            if (!oficialSnap.exists()) {
                val oficialPayload = mapOf(
                    "userId" to OfficialIds.RPOST_OFICIAL,
                    "username" to "RpostOficial",
                    "usernameLower" to "rpostoficial",
                    "displayName" to "Rpost Oficial",
                    "bio" to "Cuenta oficial de RPOST. Novedades, traducciones globales, insignias y comunidad.",
                    "avatarUri" to "builtin:rpost_oficial",
                    "accountType" to AccountType.PROFESSIONAL.name,
                    "activeBadge" to BadgeType.WHITE.name,
                    "earlyAdopterGreen" to false,
                    "followersCount" to 124_500L,
                    "followingCount" to 1L,
                    "postsCount" to 2L,
                    "whoCanReply" to WhoCanReply.EVERYONE.name,
                    "whoCanView" to WhoCanView.EVERYONE.name,
                    "likesPublic" to true,
                    "isOfficial" to true,
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                oficialRef.set(oficialPayload).await()
                db.collection("usernames").document("rpostoficial").set(
                    mapOf(
                        "userId" to OfficialIds.RPOST_OFICIAL,
                        "username" to "RpostOficial",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val aiSnap = aiRef.get().await()
            if (!aiSnap.exists()) {
                val aiPayload = mapOf(
                    "userId" to OfficialIds.RPOST_AI,
                    "username" to "RpostAi",
                    "usernameLower" to "rpostai",
                    "displayName" to "Rpost AI",
                    "bio" to "Asistente oficial de RPOST. Menciónname con @RpostAi en cualquier hilo de comentarios para responder tus dudas.",
                    "avatarUri" to "builtin:rpost_ai",
                    "accountType" to AccountType.PROFESSIONAL.name,
                    "activeBadge" to BadgeType.AI.name,
                    "earlyAdopterGreen" to false,
                    "followersCount" to 89_200L,
                    "followingCount" to 1L,
                    "postsCount" to 1L,
                    "whoCanReply" to WhoCanReply.EVERYONE.name,
                    "whoCanView" to WhoCanView.EVERYONE.name,
                    "likesPublic" to true,
                    "isOfficial" to true,
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                aiRef.set(aiPayload).await()
                db.collection("usernames").document("rpostai").set(
                    mapOf(
                        "userId" to OfficialIds.RPOST_AI,
                        "username" to "RpostAi",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Seed starter posts once so Explore, Auto-Translation, Polls, and Hashtags work immediately
            val starterPost1 = db.collection("posts").document("starter_rpost_welcome")
            if (!starterPost1.get().await().exists()) {
                val p1 = mapOf(
                    "authorId" to OfficialIds.RPOST_OFICIAL,
                    "authorUsername" to "RpostOficial",
                    "authorDisplayName" to "Rpost Oficial",
                    "authorBadge" to BadgeType.WHITE.name,
                    "authorAccountType" to AccountType.PROFESSIONAL.name,
                    "authorAvatarUri" to "builtin:rpost_oficial",
                    "content" to "¡Bienvenidos a #RPOST! Conecta sin barreras gracias a nuestra traducción automática en 9 idiomas, insignias por comunidad y respuestas instantáneas con @RpostAi. #tecnologia #actualidad",
                    "language" to RpostLanguage.ES.code,
                    "category" to "Tecnología",
                    "promotion" to false,
                    "hashtags" to listOf("rpost", "tecnologia", "actualidad"),
                    "mediaUrls" to emptyList<String>(),
                    "mediaType" to MediaType.NONE.name,
                    "pollOptions" to listOf("Traducción en 9 idiomas", "Asistente @RpostAi", "Insignias y modo Pro"),
                    "pollVotes" to listOf(42L, 38L, 27L),
                    "pollExpiresAtMillis" to (System.currentTimeMillis() + 5L * 24 * 3600 * 1000),
                    "whoCanView" to WhoCanView.EVERYONE.name,
                    "whoCanReply" to WhoCanReply.EVERYONE.name,
                    "likesCount" to 184L,
                    "commentsCount" to 1L,
                    "sharesCount" to 29L,
                    "quotesCount" to 12L,
                    "viewsCount" to 1420L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                starterPost1.set(p1).await()
                upsertHashtags(listOf("rpost", "tecnologia", "actualidad"))

                val p2 = mapOf(
                    "authorId" to OfficialIds.RPOST_AI,
                    "authorUsername" to "RpostAi",
                    "authorDisplayName" to "Rpost AI",
                    "authorBadge" to BadgeType.AI.name,
                    "authorAccountType" to AccountType.PROFESSIONAL.name,
                    "authorAvatarUri" to "builtin:rpost_ai",
                    "content" to "Tip from @RpostAi: Mention me in any comment thread with a question and I will reply directly with helpful context! Plus, tap Translate on multilingual posts anytime. #ai #ciencia",
                    "language" to RpostLanguage.EN.code,
                    "category" to "Ciencia",
                    "promotion" to false,
                    "hashtags" to listOf("ai", "ciencia"),
                    "mediaUrls" to emptyList<String>(),
                    "mediaType" to MediaType.NONE.name,
                    "pollOptions" to emptyList<String>(),
                    "pollVotes" to emptyList<Long>(),
                    "pollExpiresAtMillis" to 0L,
                    "whoCanView" to WhoCanView.EVERYONE.name,
                    "whoCanReply" to WhoCanReply.EVERYONE.name,
                    "likesCount" to 96L,
                    "commentsCount" to 0L,
                    "sharesCount" to 14L,
                    "quotesCount" to 4L,
                    "viewsCount" to 780L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("posts").document("starter_rpost_ai_en").set(p2).await()
                upsertHashtags(listOf("ai", "ciencia"))

                val p3 = mapOf(
                    "authorId" to OfficialIds.RPOST_OFICIAL,
                    "authorUsername" to "RpostOficial",
                    "authorDisplayName" to "Rpost Oficial",
                    "authorBadge" to BadgeType.WHITE.name,
                    "authorAccountType" to AccountType.PROFESSIONAL.name,
                    "authorAvatarUri" to "builtin:rpost_oficial",
                    "content" to "世界中のクリエイターとつながろう！RPOSTなら日本語の投稿も自動であなたの言語に翻訳されます。#tecnologia #videojuegos #rpost",
                    "language" to RpostLanguage.JA.code,
                    "category" to "Videojuegos",
                    "promotion" to false,
                    "hashtags" to listOf("tecnologia", "videojuegos", "rpost"),
                    "mediaUrls" to emptyList<String>(),
                    "mediaType" to MediaType.NONE.name,
                    "pollOptions" to emptyList<String>(),
                    "pollVotes" to emptyList<Long>(),
                    "pollExpiresAtMillis" to 0L,
                    "whoCanView" to WhoCanView.EVERYONE.name,
                    "whoCanReply" to WhoCanReply.EVERYONE.name,
                    "likesCount" to 132L,
                    "commentsCount" to 0L,
                    "sharesCount" to 18L,
                    "quotesCount" to 5L,
                    "viewsCount" to 940L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("posts").document("starter_rpost_ja").set(p3).await()
                upsertHashtags(listOf("videojuegos"))
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "profiles/official")
            Result.failure(e)
        }
    }

    // --- Registration & Username Availability ---

    suspend fun isUsernameAvailable(username: String): Result<Boolean> {
        val clean = username.trim()
        val lower = clean.lowercase(Locale.ROOT)
        if (!clean.matches(Regex("^[a-zA-Z0-9_]{3,30}$"))) {
            return Result.success(false)
        }
        return try {
            requireUserId()
            val snap = db.collection("usernames").document(lower).get().await()
            Result.success(!snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$lower")
            Result.failure(e)
        }
    }

    suspend fun completeRegistration(
        username: String,
        displayName: String,
        bio: String,
        birthDateIso: String,
        avatarUri: String,
        accountType: AccountType = AccountType.USER,
        defaultLanguage: RpostLanguage,
        interestCategories: List<String>
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanUsername = username.trim()
        val lower = cleanUsername.lowercase(Locale.ROOT)
        return try {
            // Check username availability first
            val usernameDoc = db.collection("usernames").document(lower).get().await()
            if (usernameDoc.exists() && usernameDoc.getString("userId") != uid) {
                return Result.failure(IllegalArgumentException("Ese nombre de usuario ya está en uso."))
            }

            // Evaluate first-50 early adopter Green badge
            val profilesSnap = db.collection("profiles")
                .whereEqualTo("discoverable", true)
                .limit(55)
                .get()
                .await()
            val nonOfficialCount = profilesSnap.documents.count { doc ->
                doc.id != OfficialIds.RPOST_OFICIAL && doc.id != OfficialIds.RPOST_AI
            }
            val qualifiesGreen = nonOfficialCount < 50
            val initialBadge = if (qualifiesGreen) BadgeType.GREEN else BadgeType.NONE

            // Ensure official accounts exist before auto-follow
            ensureOfficialAccountsAndStarterFeed()

            db.collection("usernames").document(lower).set(
                mapOf(
                    "userId" to uid,
                    "username" to cleanUsername,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userPrivateMap = mapOf(
                "userId" to uid,
                "birthDateIso" to birthDateIso,
                "defaultLanguage" to defaultLanguage.code,
                "understoodLanguages" to listOf(defaultLanguage.code),
                "autoTranslateEnabled" to true,
                "interestCategories" to interestCategories.take(10),
                "darkTheme" to true,
                "onboardingCompleted" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).set(userPrivateMap).await()

            val profileMap = mutableMapOf<String, Any>(
                "userId" to uid,
                "username" to cleanUsername,
                "usernameLower" to lower,
                "displayName" to displayName.trim().take(50),
                "bio" to bio.trim().take(160),
                "accountType" to accountType.name,
                "activeBadge" to initialBadge.name,
                "earlyAdopterGreen" to qualifiesGreen,
                "followersCount" to 0L,
                "followingCount" to 1L,
                "postsCount" to 0L,
                "whoCanReply" to WhoCanReply.EVERYONE.name,
                "whoCanView" to WhoCanView.EVERYONE.name,
                "likesPublic" to true,
                "isOfficial" to false,
                "discoverable" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarUri.isNotBlank()) {
                profileMap["avatarUri"] = avatarUri.take(512)
            }
            db.collection("profiles").document(uid).set(profileMap).await()

            if (accountType == AccountType.PROFESSIONAL) {
                db.collection("stats_professional").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "views7d" to 0L,
                        "interactions7d" to 0L,
                        "newFollowers7d" to 0L,
                        "dailyViews" to listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Mandatory rule: every new user automatically follows @RpostOficial
            val followId = "${uid}_${OfficialIds.RPOST_OFICIAL}"
            db.collection("follows").document(followId).set(
                mapOf(
                    "followerId" to uid,
                    "followingId" to OfficialIds.RPOST_OFICIAL,
                    "followingUsername" to "RpostOficial",
                    "followerUsername" to cleanUsername,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("profiles").document(OfficialIds.RPOST_OFICIAL).update(
                mapOf(
                    "followersCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (qualifiesGreen) {
                db.collection("badge_history").document("${uid}_GREEN").set(
                    mapOf(
                        "userId" to uid,
                        "badge" to BadgeType.GREEN.name,
                        "reason" to "Cuenta fundadora (primeros 50 usuarios en RPOST)",
                        "followersAtAward" to 0L,
                        "awardedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("notifications").document().set(
                    mapOf(
                        "recipientId" to uid,
                        "actorId" to OfficialIds.RPOST_OFICIAL,
                        "actorUsername" to "RpostOficial",
                        "actorDisplayName" to "Rpost Oficial",
                        "type" to NotificationType.BADGE.name,
                        "message" to "¡Has recibido la insignia Verde Fundador por estar entre los primeros 50 usuarios!",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- Posts & Hashtags ---

    fun extractNormalizedHashtags(text: String): List<String> {
        val regex = Regex("#([\\p{L}\\p{N}_]{1,50})")
        return regex.findAll(text)
            .map { match ->
                val raw = match.groupValues[1].lowercase(Locale.ROOT)
                val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
                    .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                    .replace(Regex("[^a-z0-9_]"), "")
                normalized
            }
            .filter { it.isNotBlank() }
            .distinct()
            .take(20)
            .toList()
    }

    private suspend fun upsertHashtags(tags: List<String>) {
        tags.forEach { tag ->
            if (tag.matches(Regex("^[a-zA-Z0-9_\\-]{1,60}$"))) {
                val ref = db.collection("hashtags").document(tag)
                val snap = ref.get().await()
                if (snap.exists()) {
                    ref.update(
                        mapOf(
                            "usageCount" to FieldValue.increment(1),
                            "lastUsedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    ref.set(
                        mapOf(
                            "tag" to tag,
                            "usageCount" to 1L,
                            "lastUsedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    suspend fun createPost(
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
        quotedPost: Post? = null
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val trimmedContent = content.trim()
        val maxLen = author.maxPostChars
        if (trimmedContent.isEmpty() || trimmedContent.length > maxLen) {
            return Result.failure(IllegalArgumentException("El texto debe tener entre 1 y $maxLen caracteres."))
        }
        val cleanCategory = if (isPromotion && author.resolvedAccountType == AccountType.PROFESSIONAL) {
            "Promoción"
        } else {
            category.ifBlank { "Tecnología" }
        }
        val cleanPollOptions = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
        val validPollOptions = if (cleanPollOptions.size >= 2) cleanPollOptions else emptyList()
        val pollVotes = List(validPollOptions.size) { 0L }
        val pollExpiresAt = if (validPollOptions.isNotEmpty()) {
            System.currentTimeMillis() + pollDurationHours.coerceIn(1, 168) * 3600_000L
        } else 0L

        val hashtags = extractNormalizedHashtags(trimmedContent)
        val docRef = db.collection("posts").document()

        return try {
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorDisplayName" to author.displayName,
                "authorBadge" to author.activeBadge,
                "authorAccountType" to author.accountType,
                "content" to trimmedContent,
                "language" to language.code,
                "category" to cleanCategory,
                "promotion" to (isPromotion && author.resolvedAccountType == AccountType.PROFESSIONAL),
                "hashtags" to hashtags,
                "mediaUrls" to mediaUrls.take(4),
                "mediaType" to mediaType.name,
                "pollOptions" to validPollOptions,
                "pollVotes" to pollVotes,
                "pollExpiresAtMillis" to pollExpiresAt,
                "whoCanView" to author.whoCanView,
                "whoCanReply" to author.whoCanReply,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "quotesCount" to 0L,
                "viewsCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (author.avatarUri.isNotBlank()) {
                payload["authorAvatarUri"] = author.avatarUri.take(512)
            }
            if (externalLink.isNotBlank() && author.resolvedAccountType == AccountType.PROFESSIONAL) {
                payload["externalLink"] = externalLink.trim().take(500)
            }
            if (quotedPost != null) {
                payload["quotedPostId"] = quotedPost.id
                payload["quotedPostAuthor"] = "@${quotedPost.authorUsername}"
                payload["quotedPostContent"] = quotedPost.content.take(400)
            }

            docRef.set(payload).await()
            upsertHashtags(hashtags)

            db.collection("profiles").document(uid).update(
                mapOf(
                    "postsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (quotedPost != null && quotedPost.authorId != uid && !quotedPost.authorId.startsWith("rpost_")) {
                db.collection("posts").document(quotedPost.id).update(
                    mapOf(
                        "quotesCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                createNotification(
                    recipientId = quotedPost.authorId,
                    actor = author,
                    type = NotificationType.QUOTE,
                    postId = docRef.id,
                    message = "${author.displayName} citó tu publicación"
                )
            }

            if (author.resolvedAccountType == AccountType.PROFESSIONAL) {
                incrementProfessionalStat(uid, viewsDelta = 1L, interactionsDelta = 0L, followersDelta = 0L)
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishRpostAiPost(
        content: String,
        language: RpostLanguage,
        category: String
    ): Result<String> {
        try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val trimmed = content.trim()
        if (trimmed.isEmpty() || trimmed.length > 1000) {
            return Result.failure(IllegalArgumentException("Contenido inválido para @RpostAi."))
        }
        val hashtags = extractNormalizedHashtags(trimmed)
        val docRef = db.collection("posts").document()
        return try {
            val payload = mapOf(
                "authorId" to OfficialIds.RPOST_AI,
                "authorUsername" to "RpostAi",
                "authorDisplayName" to "Rpost AI",
                "authorBadge" to BadgeType.AI.name,
                "authorAccountType" to AccountType.PROFESSIONAL.name,
                "authorAvatarUri" to "builtin:rpost_ai",
                "content" to trimmed,
                "language" to language.code,
                "category" to category.ifBlank { "Tecnología" }.take(40),
                "promotion" to false,
                "hashtags" to hashtags,
                "mediaUrls" to emptyList<String>(),
                "mediaType" to MediaType.NONE.name,
                "pollOptions" to emptyList<String>(),
                "pollVotes" to emptyList<Long>(),
                "pollExpiresAtMillis" to 0L,
                "whoCanView" to WhoCanView.EVERYONE.name,
                "whoCanReply" to WhoCanReply.EVERYONE.name,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "quotesCount" to 0L,
                "viewsCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            upsertHashtags(hashtags)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Interactions: Likes, Comments, Polls, Shares, Follow, Report ---

    suspend fun togglePostLike(post: Post, actor: PublicProfile, isCurrentlyLiked: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val likeId = "${uid}_POST_${post.id}"
        return try {
            val likeRef = db.collection("likes").document(likeId)
            if (isCurrentlyLiked) {
                likeRef.delete().await()
                db.collection("posts").document(post.id).update(
                    mapOf(
                        "likesCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "targetId" to post.id,
                        "targetType" to "POST",
                        "postId" to post.id,
                        "isPublicLike" to actor.likesPublic,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("posts").document(post.id).update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (post.authorId != uid && !post.authorId.startsWith("rpost_")) {
                    createNotification(
                        recipientId = post.authorId,
                        actor = actor,
                        type = NotificationType.LIKE,
                        postId = post.id,
                        message = "A @${actor.username} le gustó tu publicación"
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "likes/$likeId")
            Result.failure(e)
        }
    }

    suspend fun toggleCommentLike(
        postId: String,
        comment: Comment,
        actor: PublicProfile,
        isCurrentlyLiked: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val likeId = "${uid}_COMMENT_${comment.id}"
        return try {
            val likeRef = db.collection("likes").document(likeId)
            val commentRef = db.collection("posts").document(postId)
                .collection("comments").document(comment.id)
            if (isCurrentlyLiked) {
                likeRef.delete().await()
                commentRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "targetId" to comment.id,
                        "targetType" to "COMMENT",
                        "postId" to postId,
                        "isPublicLike" to actor.likesPublic,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                commentRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "likes/$likeId")
            Result.failure(e)
        }
    }

    suspend fun addComment(
        post: Post,
        parentCommentId: String,
        content: String,
        actor: PublicProfile
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val trimmed = content.trim()
        if (trimmed.isEmpty() || trimmed.length > 1000) {
            return Result.failure(IllegalArgumentException("Comentario inválido."))
        }
        val commentRef = db.collection("posts").document(post.id).collection("comments").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "postId" to post.id,
                "authorId" to uid,
                "authorUsername" to actor.username,
                "authorDisplayName" to actor.displayName,
                "authorBadge" to actor.activeBadge,
                "content" to trimmed,
                "likesCount" to 0L,
                "pinned" to false,
                "aiReply" to false,
                "triggeredByUserId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (parentCommentId.isNotBlank()) {
                payload["parentCommentId"] = parentCommentId
            }
            if (actor.avatarUri.isNotBlank()) {
                payload["authorAvatarUri"] = actor.avatarUri.take(512)
            }
            commentRef.set(payload).await()

            db.collection("posts").document(post.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (post.authorId != uid && !post.authorId.startsWith("rpost_")) {
                createNotification(
                    recipientId = post.authorId,
                    actor = actor,
                    type = NotificationType.COMMENT,
                    postId = post.id,
                    message = "@${actor.username} comentó: \"${trimmed.take(50)}\""
                )
            }

            Result.success(commentRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun postRpostAiReply(
        post: Post,
        parentCommentId: String,
        aiReplyText: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val commentRef = db.collection("posts").document(post.id).collection("comments").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "postId" to post.id,
                "authorId" to OfficialIds.RPOST_AI,
                "authorUsername" to "RpostAi",
                "authorDisplayName" to "Rpost AI",
                "authorBadge" to BadgeType.AI.name,
                "authorAvatarUri" to "builtin:rpost_ai",
                "content" to aiReplyText.trim().take(980),
                "likesCount" to 0L,
                "pinned" to false,
                "aiReply" to true,
                "triggeredByUserId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (parentCommentId.isNotBlank()) {
                payload["parentCommentId"] = parentCommentId
            }
            commentRef.set(payload).await()

            db.collection("posts").document(post.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("notifications").document().set(
                mapOf(
                    "recipientId" to uid,
                    "actorId" to OfficialIds.RPOST_AI,
                    "actorUsername" to "RpostAi",
                    "actorDisplayName" to "Rpost AI",
                    "type" to NotificationType.AI_REPLY.name,
                    "postId" to post.id,
                    "message" to "@RpostAi respondió a tu mención en el hilo",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun pinComment(postId: String, comment: Comment): Result<Unit> {
        return try {
            requireUserId()
            val newPinned = !comment.pinned
            db.collection("posts").document(postId)
                .collection("comments").document(comment.id)
                .update(
                    mapOf(
                        "pinned" to newPinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            db.collection("posts").document(postId).update(
                mapOf(
                    "pinnedCommentId" to if (newPinned) comment.id else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/$postId/comments/${comment.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("posts").document(postId)
                .collection("comments").document(commentId)
                .delete()
                .await()
            db.collection("posts").document(postId).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(-1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId/comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun voteInPoll(post: Post, optionIndex: Int): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (optionIndex !in post.pollOptions.indices) {
            return Result.failure(IllegalArgumentException("Opción inválida"))
        }
        if (post.pollExpiresAtMillis > 0 && System.currentTimeMillis() > post.pollExpiresAtMillis) {
            return Result.failure(IllegalStateException("Esta encuesta ya finalizó."))
        }
        val voteId = "${post.id}_$uid"
        return try {
            val voteRef = db.collection("poll_votes").document(voteId)
            if (voteRef.get().await().exists()) {
                return Result.failure(IllegalStateException("Ya votaste en esta encuesta."))
            }
            voteRef.set(
                mapOf(
                    "userId" to uid,
                    "postId" to post.id,
                    "optionIndex" to optionIndex,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updatedVotes = post.pollVotes.toMutableList()
            while (updatedVotes.size < post.pollOptions.size) updatedVotes.add(0L)
            updatedVotes[optionIndex] = updatedVotes[optionIndex] + 1L

            db.collection("posts").document(post.id).update(
                mapOf(
                    "pollVotes" to updatedVotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "poll_votes/$voteId")
            Result.failure(e)
        }
    }

    suspend fun hasUserVotedPoll(postId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("poll_votes").document("${postId}_$uid").get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun recordShare(post: Post, actor: PublicProfile): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            db.collection("posts").document(post.id).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (post.authorId != uid && !post.authorId.startsWith("rpost_")) {
                createNotification(
                    recipientId = post.authorId,
                    actor = actor,
                    type = NotificationType.SHARE,
                    postId = post.id,
                    message = "@${actor.username} compartió tu publicación"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/${post.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        currentProfile: PublicProfile,
        targetProfile: PublicProfile,
        isCurrentlyFollowing: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (uid == targetProfile.userId) return Result.success(Unit)
        val followId = "${uid}_${targetProfile.userId}"
        return try {
            val followRef = db.collection("follows").document(followId)
            val targetRef = db.collection("profiles").document(targetProfile.userId)
            val currentRef = db.collection("profiles").document(uid)

            if (isCurrentlyFollowing) {
                followRef.delete().await()
                val newFollowers = (targetProfile.followersCount - 1L).coerceAtLeast(0L)
                val nextBadge = BadgeType.computeDisplayBadge(
                    userId = targetProfile.userId,
                    followersCount = newFollowers,
                    accountType = targetProfile.resolvedAccountType,
                    earlyAdopterGreen = targetProfile.earlyAdopterGreen
                )
                targetRef.update(
                    mapOf(
                        "followersCount" to FieldValue.increment(-1),
                        "activeBadge" to nextBadge.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                currentRef.update(
                    mapOf(
                        "followingCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                followRef.set(
                    mapOf(
                        "followerId" to uid,
                        "followingId" to targetProfile.userId,
                        "followingUsername" to targetProfile.username,
                        "followerUsername" to currentProfile.username,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val newFollowers = targetProfile.followersCount + 1L
                val nextBadge = BadgeType.computeDisplayBadge(
                    userId = targetProfile.userId,
                    followersCount = newFollowers,
                    accountType = targetProfile.resolvedAccountType,
                    earlyAdopterGreen = targetProfile.earlyAdopterGreen
                )
                targetRef.update(
                    mapOf(
                        "followersCount" to FieldValue.increment(1),
                        "activeBadge" to nextBadge.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                currentRef.update(
                    mapOf(
                        "followingCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                if (!targetProfile.userId.startsWith("rpost_")) {
                    createNotification(
                        recipientId = targetProfile.userId,
                        actor = currentProfile,
                        type = NotificationType.FOLLOW,
                        postId = "",
                        message = "@${currentProfile.username} comenzó a seguirte"
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "follows/$followId")
            Result.failure(e)
        }
    }

    suspend fun submitReport(postId: String, reason: ReportReason, details: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = db.collection("reports").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "reporterId" to uid,
                "postId" to postId,
                "reason" to reason.name,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (details.isNotBlank()) {
                payload["details"] = details.trim().take(500)
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- Translation Cache ---

    suspend fun getCachedTranslation(postId: String, targetLanguageCode: String): String? {
        return try {
            requireUserId()
            val snap = db.collection("posts").document(postId)
                .collection("translations").document(targetLanguageCode)
                .get()
                .await()
            snap.getString("translatedText")
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveCachedTranslation(
        postId: String,
        sourceLanguageCode: String,
        targetLanguageCode: String,
        translatedText: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("posts").document(postId)
                .collection("translations").document(targetLanguageCode)
                .set(
                    mapOf(
                        "postId" to postId,
                        "languageCode" to targetLanguageCode,
                        "sourceLanguage" to sourceLanguageCode,
                        "translatedText" to translatedText.take(4000),
                        "translatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "posts/$postId/translations/$targetLanguageCode")
        }
    }

    // --- Profile, Account Type, Privacy, Language & Notifications ---

    suspend fun updateProfileDetails(
        currentProfile: PublicProfile,
        displayName: String,
        bio: String,
        avatarUri: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val payload = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().take(50),
                "bio" to bio.trim().take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarUri.isNotBlank()) {
                payload["avatarUri"] = avatarUri.take(512)
            }
            db.collection("profiles").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun switchAccountType(currentProfile: PublicProfile, targetType: AccountType): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val nextBadge = BadgeType.computeDisplayBadge(
                userId = uid,
                followersCount = currentProfile.followersCount,
                accountType = targetType,
                earlyAdopterGreen = currentProfile.earlyAdopterGreen
            )
            db.collection("profiles").document(uid).update(
                mapOf(
                    "accountType" to targetType.name,
                    "activeBadge" to nextBadge.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (targetType == AccountType.PROFESSIONAL) {
                val statsRef = db.collection("stats_professional").document(uid)
                if (!statsRef.get().await().exists()) {
                    statsRef.set(
                        mapOf(
                            "userId" to uid,
                            "views7d" to currentProfile.postsCount * 24L,
                            "interactions7d" to currentProfile.postsCount * 6L,
                            "newFollowers7d" to currentProfile.followersCount,
                            "dailyViews" to listOf(12L, 18L, 25L, 21L, 34L, 29L, 42L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePrivacySettings(
        whoCanReply: WhoCanReply,
        whoCanView: WhoCanView,
        likesPublic: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            db.collection("profiles").document(uid).update(
                mapOf(
                    "whoCanReply" to whoCanReply.name,
                    "whoCanView" to whoCanView.name,
                    "likesPublic" to likesPublic,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateLanguageAndFeedPreferences(
        defaultLanguage: RpostLanguage,
        understoodLanguages: List<String>,
        autoTranslateEnabled: Boolean,
        interestCategories: List<String>,
        darkTheme: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "defaultLanguage" to defaultLanguage.code,
                    "understoodLanguages" to understoodLanguages.distinct().take(9),
                    "autoTranslateEnabled" to autoTranslateEnabled,
                    "interestCategories" to interestCategories.distinct().take(10),
                    "darkTheme" to darkTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notifications: List<NotificationItem>): Result<Unit> {
        return try {
            requireUserId()
            notifications.filter { !it.read }.forEach { item ->
                db.collection("notifications").document(item.id).update("read", true).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    private suspend fun incrementProfessionalStat(
        uid: String,
        viewsDelta: Long,
        interactionsDelta: Long,
        followersDelta: Long
    ) {
        try {
            val ref = db.collection("stats_professional").document(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                val daily = (snap.get("dailyViews") as? List<*>)
                    ?.mapNotNull { (it as? Number)?.toLong() }
                    ?.toMutableList()
                    ?: mutableListOf(0L, 0L, 0L, 0L, 0L, 0L, 0L)
                if (daily.size == 7) {
                    daily[6] = daily[6] + viewsDelta
                }
                ref.update(
                    mapOf(
                        "views7d" to FieldValue.increment(viewsDelta),
                        "interactions7d" to FieldValue.increment(interactionsDelta),
                        "newFollowers7d" to FieldValue.increment(followersDelta),
                        "dailyViews" to daily,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (_: Exception) {
            // Non-blocking stats helper
        }
    }

    private suspend fun createNotification(
        recipientId: String,
        actor: PublicProfile,
        type: NotificationType,
        postId: String,
        message: String
    ) {
        try {
            val payload = mutableMapOf<String, Any>(
                "recipientId" to recipientId,
                "actorId" to actor.userId,
                "actorUsername" to actor.username,
                "actorDisplayName" to actor.displayName,
                "type" to type.name,
                "message" to message.take(240),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (postId.isNotBlank()) {
                payload["postId"] = postId
            }
            db.collection("notifications").document().set(payload).await()
        } catch (_: Exception) {
            // Non-blocking notification helper
        }
    }
}
