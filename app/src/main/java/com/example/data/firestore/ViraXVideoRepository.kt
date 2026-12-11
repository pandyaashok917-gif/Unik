package com.example.data.firestore

import com.example.data.model.Channel
import com.example.data.model.Comment
import com.example.data.model.CommunityPost
import com.example.data.model.NotificationItem
import com.example.data.model.Playlist
import com.example.data.model.SearchHistoryItem
import com.example.data.model.SubscriptionItem
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchLaterItem
import com.google.firebase.Firebase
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

class ViraXVideoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required before accessing ViraX.")

    private fun <T> Flow<T>.handleStreamErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- User Profile & PII ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, "users/$userId", uid)
        )
    }

    fun observeUserPrivate(userId: String): Flow<UserPrivateInfo?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("private").document("account")
                .snapshots()
                .map { snap -> snap.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, "users/$userId/private/account", uid)
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        photoUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifEmpty { "ViraX Creator" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to photoUrl?.take(1000),
                    "preferredLanguage" to "en",
                    "accountStatus" to "active",
                    "historyPaused" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()
            }
            val privateRef = userRef.collection("private").document("account")
            if (!privateRef.get().await().exists()) {
                privateRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(254),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(
        preferredLanguage: String? = null,
        historyPaused: Boolean? = null,
        displayName: String? = null,
        phone: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredLanguage?.let {
                require(it in listOf("en", "hi", "gu")) { "Unsupported language" }
                updates["preferredLanguage"] = it
            }
            historyPaused?.let { updates["historyPaused"] = it }
            displayName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }?.let { updates["displayName"] = it }
            if (updates.size > 1) {
                db.collection("users").document(uid).update(updates).await()
            }
            if (phone != null) {
                db.collection("users").document(uid).collection("private").document("account")
                    .update(
                        mapOf(
                            "phone" to phone.trim().take(32),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- Channels ---
    fun observeMyChannel(userId: String): Flow<Channel?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("channels").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, "channels/$userId", uid)
        )
    }

    fun observePublicChannels(): Flow<List<Channel>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("channels")
                .whereEqualTo("publicFlag", true)
                .snapshots()
                .map { snap -> snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "channels", uid)
        )
    }

    suspend fun createOrUpdateChannel(
        name: String,
        rawHandle: String,
        description: String,
        avatarUrl: String?,
        bannerUrl: String?,
        notificationsEnabled: Boolean,
        publicFlag: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanName = name.trim()
            require(cleanName.length in 2..60) { "Channel name must be 2–60 characters" }
            val normalizedHandle = "@" + rawHandle.trim().removePrefix("@").lowercase()
                .replace(Regex("[^a-z0-9._]"), "")
            require(normalizedHandle.length in 3..40) { "Handle must be 3–40 valid characters" }

            val handleKey = normalizedHandle.removePrefix("@")
            val handleRef = db.collection("handles").document(handleKey)
            val existingHandle = handleRef.get().await()
            if (existingHandle.exists() && existingHandle.getString("ownerId") != uid) {
                return Result.failure(IllegalStateException("Handle $normalizedHandle is already taken"))
            }

            val channelRef = db.collection("channels").document(uid)
            val existingChannel = channelRef.get().await()
            if (!existingChannel.exists()) {
                handleRef.set(
                    mapOf(
                        "handle" to handleKey,
                        "channelId" to uid,
                        "ownerId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val payload = mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "handle" to normalizedHandle,
                    "description" to description.trim().take(1000),
                    "avatarUrl" to avatarUrl?.take(1000),
                    "bannerUrl" to bannerUrl?.take(1000),
                    "subscriberCount" to 0L,
                    "totalViews" to 0L,
                    "videoCount" to 0L,
                    "qualifiedWatchHours" to 0.0,
                    "qualifiedShortsViews" to 0L,
                    "monetizationStatus" to "not_submitted",
                    "notificationsEnabled" to notificationsEnabled,
                    "publicFlag" to publicFlag,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                channelRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "handle" to normalizedHandle,
                    "description" to description.trim().take(1000),
                    "notificationsEnabled" to notificationsEnabled,
                    "publicFlag" to publicFlag,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                avatarUrl?.take(1000)?.let { updates["avatarUrl"] = it }
                bannerUrl?.take(1000)?.let { updates["bannerUrl"] = it }
                channelRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "channels/$uid")
            Result.failure(e)
        }
    }

    // --- Videos & Shorts ---
    fun observePublicVideos(): Flow<List<Video>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("videos")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.moderationStatus == "active" }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "videos", uid)
        )
    }

    fun observeMyVideos(userId: String): Flow<List<Video>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("videos")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "videos", uid)
        )
    }

    suspend fun getVideoById(videoId: String): Result<Video?> {
        return try {
            requireUserId()
            val snap = db.collection("videos").document(videoId).get().await()
            Result.success(snap.toObject(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "videos/$videoId")
            Result.failure(e)
        }
    }

    suspend fun publishVideo(
        channel: Channel,
        title: String,
        description: String,
        videoUrl: String,
        thumbnailUrl: String?,
        shortForm: Boolean,
        category: String,
        language: String,
        visibility: String,
        authorizedViewerIds: List<String>,
        tags: List<String>,
        hashtags: List<String>,
        captionsText: String,
        captionsEnabled: Boolean,
        commentsEnabled: Boolean,
        ageRestricted: Boolean,
        soundTitle: String?,
        durationMs: Long,
        processingStatus: String,
        scheduledPublishAt: String?,
        productUrl: String?,
        productName: String?,
        productPriceText: String?,
        productImageUrl: String?,
        productDescription: String?
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..120) { "Title must be 1–120 characters" }
            require(videoUrl.isNotBlank()) { "Video media or stream URL is required" }
            require(visibility in listOf("public", "private", "unlisted")) { "Invalid visibility" }
            require(language in listOf("en", "hi", "gu", "other")) { "Invalid language" }

            val hasProduct = !productUrl.isNullOrBlank() && !productName.isNullOrBlank()
            val docRef = db.collection("videos").document()
            val payload = mutableMapOf<String, Any>(
                "channelId" to channel.id.ifEmpty { uid },
                "ownerId" to uid,
                "channelName" to channel.name.take(60),
                "channelHandle" to channel.handle.take(40),
                "title" to cleanTitle,
                "description" to description.trim().take(5000),
                "videoUrl" to videoUrl.trim().take(2000),
                "shortForm" to shortForm,
                "category" to category.trim().ifEmpty { "General" }.take(40),
                "language" to language,
                "visibility" to visibility,
                "authorizedViewerIds" to authorizedViewerIds.take(25),
                "tags" to tags.map { it.trim() }.filter { it.isNotEmpty() }.take(15),
                "hashtags" to hashtags.map { it.trim() }.filter { it.isNotEmpty() }.take(10),
                "captionsText" to captionsText.trim().take(5000),
                "captionsEnabled" to captionsEnabled,
                "commentsEnabled" to commentsEnabled,
                "ageRestricted" to ageRestricted,
                "durationMs" to durationMs.coerceAtLeast(0L),
                "processingStatus" to processingStatus,
                "viewCount" to 0L,
                "likeCount" to 0L,
                "commentCount" to 0L,
                "productPriceVerified" to false,
                "moderationStatus" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            thumbnailUrl?.takeIf { it.isNotBlank() }?.take(2000)?.let { payload["thumbnailUrl"] = it }
            soundTitle?.takeIf { it.isNotBlank() }?.take(100)?.let { payload["soundTitle"] = it }
            scheduledPublishAt?.takeIf { it.isNotBlank() }?.take(40)?.let { payload["scheduledPublishAt"] = it }
            if (hasProduct) {
                payload["productSource"] = "meesho"
                payload["productUrl"] = productUrl!!.trim().take(1000)
                payload["productName"] = productName!!.trim().take(120)
                productPriceText?.takeIf { it.isNotBlank() }?.take(40)?.let { payload["productPriceText"] = it }
                productImageUrl?.takeIf { it.isNotBlank() }?.take(1500)?.let { payload["productImageUrl"] = it }
                productDescription?.takeIf { it.isNotBlank() }?.take(500)?.let { payload["productDescription"] = it }
            }

            docRef.set(payload).await()
            db.collection("channels").document(channel.id.ifEmpty { uid }).update(
                mapOf(
                    "videoCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "videos")
            Result.failure(e)
        }
    }

    suspend fun updateVideoMetadata(
        videoId: String,
        title: String,
        description: String,
        visibility: String,
        productUrl: String?,
        productName: String?,
        productPriceText: String?
    ): Result<Unit> {
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "title" to title.trim().take(120),
                "description" to description.trim().take(5000),
                "visibility" to visibility,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!productUrl.isNullOrBlank() && !productName.isNullOrBlank()) {
                updates["productSource"] = "meesho"
                updates["productUrl"] = productUrl.trim().take(1000)
                updates["productName"] = productName.trim().take(120)
                productPriceText?.takeIf { it.isNotBlank() }?.let { updates["productPriceText"] = it.take(40) }
            }
            db.collection("videos").document(videoId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "videos/$videoId")
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(videoId: String, channelId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("videos").document(videoId).delete().await()
            val chRef = db.collection("channels").document(channelId)
            val chSnap = chRef.get().await()
            val currentCount = chSnap.getLong("videoCount") ?: 0L
            if (currentCount > 0L) {
                chRef.update(
                    mapOf(
                        "videoCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "videos/$videoId")
            Result.failure(e)
        }
    }

    suspend fun recordGenuineView(video: Video, watchedSeconds: Long): Result<Unit> {
        return try {
            requireUserId()
            db.collection("videos").document(video.id).update(
                mapOf(
                    "viewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val hoursDelta = if (video.shortForm) 0.0 else (watchedSeconds.coerceIn(1L, 1800L) / 3600.0)
            val chUpdates = mutableMapOf<String, Any>(
                "totalViews" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (video.shortForm) {
                chUpdates["qualifiedShortsViews"] = FieldValue.increment(1L)
            } else if (hoursDelta > 0.0) {
                chUpdates["qualifiedWatchHours"] = FieldValue.increment(hoursDelta)
            }
            db.collection("channels").document(video.channelId).update(chUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "videos/${video.id}")
            Result.failure(e)
        }
    }

    // --- Likes & Comments ---
    fun observeLikeStatus(videoId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("videos").document(videoId).collection("likes").document(uid)
                .snapshots()
                .map { it.exists() }
                .handleStreamErrors(OperationType.GET, "videos/$videoId/likes/$uid", uid)
        )
    }

    suspend fun toggleVideoLike(videoId: String): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val likeRef = db.collection("videos").document(videoId).collection("likes").document(uid)
            val videoRef = db.collection("videos").document(videoId)
            val exists = likeRef.get().await().exists()
            if (exists) {
                likeRef.delete().await()
                videoRef.update(mapOf("likeCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())).await()
                Result.success(false)
            } else {
                likeRef.set(mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                videoRef.update(mapOf("likeCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "videos/$videoId/likes/$uid")
            Result.failure(e)
        }
    }

    fun observeComments(videoId: String): Flow<List<Comment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("videos").document(videoId).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "videos/$videoId/comments", uid)
        )
    }

    suspend fun addComment(videoId: String, authorName: String, avatarUrl: String?, text: String, parentCommentId: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanText = text.trim()
            require(cleanText.length in 1..1000) { "Comment must be 1–1000 characters" }
            val ref = db.collection("videos").document(videoId).collection("comments").document()
            val payload = mapOf(
                "videoId" to videoId,
                "userId" to uid,
                "authorName" to authorName.trim().ifEmpty { "Viewer" }.take(80),
                "authorAvatarUrl" to avatarUrl?.take(1000),
                "text" to cleanText,
                "parentCommentId" to parentCommentId?.take(128),
                "likeCount" to 0L,
                "pinned" to false,
                "moderationStatus" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            db.collection("videos").document(videoId).update(
                mapOf("commentCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "videos/$videoId/comments")
            Result.failure(e)
        }
    }

    suspend fun deleteComment(videoId: String, commentId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("videos").document(videoId).collection("comments").document(commentId).delete().await()
            db.collection("videos").document(videoId).update(
                mapOf("commentCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "videos/$videoId/comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun togglePinComment(videoId: String, commentId: String, pinned: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("videos").document(videoId).collection("comments").document(commentId)
                .update(mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "videos/$videoId/comments/$commentId")
            Result.failure(e)
        }
    }

    // --- Subscriptions ---
    fun observeSubscriptions(userId: String): Flow<List<SubscriptionItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("subscriptions")
                .snapshots()
                .map { snap -> snap.toObjects(SubscriptionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "users/$userId/subscriptions", uid)
        )
    }

    suspend fun toggleSubscription(channel: Channel): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val subRef = db.collection("users").document(uid).collection("subscriptions").document(channel.id)
            val chRef = db.collection("channels").document(channel.id)
            val exists = subRef.get().await().exists()
            if (exists) {
                subRef.delete().await()
                chRef.update(mapOf("subscriberCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())).await()
                Result.success(false)
            } else {
                subRef.set(
                    mapOf(
                        "userId" to uid,
                        "channelId" to channel.id,
                        "channelName" to channel.name.take(60),
                        "channelHandle" to channel.handle.take(40),
                        "notifyAll" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                chRef.update(mapOf("subscriberCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/subscriptions/${channel.id}")
            Result.failure(e)
        }
    }

    // --- Watch History, Watch Later, Search History, Notifications, Playlists, Community ---
    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("watch_history")
                .orderBy("watchedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(WatchHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "users/$userId/watch_history", uid)
        )
    }

    suspend fun upsertWatchHistory(video: Video, progressMs: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val userSnap = db.collection("users").document(uid).get().await()
            if (userSnap.getBoolean("historyPaused") == true) return Result.success(Unit)
            val payload = mapOf(
                "userId" to uid,
                "videoId" to video.id,
                "videoTitle" to video.title.take(120),
                "channelName" to video.channelName.take(60),
                "thumbnailUrl" to video.thumbnailUrl,
                "shortForm" to video.shortForm,
                "progressMs" to progressMs.coerceAtLeast(0L),
                "durationMs" to video.durationMs.coerceAtLeast(0L),
                "watchedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("watch_history").document(video.id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/watch_history/${video.id}")
            Result.failure(e)
        }
    }

    suspend fun clearWatchHistory(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val docs = db.collection("users").document(uid).collection("watch_history").get().await().documents
            docs.forEach { it.reference.delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/watch_history")
            Result.failure(e)
        }
    }

    fun observeWatchLater(userId: String): Flow<List<WatchLaterItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("watch_later")
                .snapshots()
                .map { it.toObjects(WatchLaterItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "users/$userId/watch_later", uid)
        )
    }

    suspend fun toggleWatchLater(videoId: String): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val ref = db.collection("users").document(uid).collection("watch_later").document(videoId)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(mapOf("userId" to uid, "videoId" to videoId, "addedAt" to FieldValue.serverTimestamp())).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/watch_later/$videoId")
            Result.failure(e)
        }
    }

    fun observeSearchHistory(userId: String): Flow<List<SearchHistoryItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("search_history")
                .orderBy("searchedAt", Query.Direction.DESCENDING)
                .limit(15)
                .snapshots()
                .map { it.toObjects(SearchHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "users/$userId/search_history", uid)
        )
    }

    suspend fun saveSearchQuery(queryText: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val clean = queryText.trim().take(100)
            if (clean.isEmpty()) return Result.success(Unit)
            db.collection("users").document(uid).collection("search_history").document().set(
                mapOf("userId" to uid, "query" to clean, "searchedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/search_history")
            Result.failure(e)
        }
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "users/$userId/notifications", uid)
        )
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update("readFlag", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications/$notifId")
            Result.failure(e)
        }
    }

    fun observeMyPlaylists(userId: String): Flow<List<Playlist>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("playlists")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { it.toObjects(Playlist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "playlists", uid)
        )
    }

    suspend fun createPlaylist(title: String, description: String, publicFlag: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val clean = title.trim()
            require(clean.length in 1..100) { "Playlist title must be 1–100 characters" }
            db.collection("playlists").document().set(
                mapOf(
                    "ownerId" to uid,
                    "title" to clean,
                    "description" to description.trim().take(500),
                    "publicFlag" to publicFlag,
                    "videoIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "playlists")
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistVideos(playlistId: String, videoIds: List<String>, title: String? = null): Result<Unit> {
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "videoIds" to videoIds.take(100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            title?.trim()?.take(100)?.takeIf { it.isNotEmpty() }?.let { updates["title"] = it }
            db.collection("playlists").document(playlistId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "playlists/$playlistId")
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("playlists").document(playlistId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "playlists/$playlistId")
            Result.failure(e)
        }
    }

    fun observeCommunityPosts(): Flow<List<CommunityPost>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("community_posts")
                .whereEqualTo("moderationStatus", "active")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "community_posts", uid)
        )
    }

    suspend fun createCommunityPost(
        channel: Channel,
        postType: String,
        text: String,
        imageUrl: String?,
        pollOptions: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val clean = text.trim()
            require(clean.length in 1..2000) { "Post text must be 1–2000 characters" }
            val cleanOptions = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(5)
            val payload = mutableMapOf<String, Any>(
                "channelId" to channel.id.ifEmpty { uid },
                "ownerId" to uid,
                "channelName" to channel.name.take(60),
                "channelHandle" to channel.handle.take(40),
                "postType" to postType,
                "text" to clean,
                "likeCount" to 0L,
                "moderationStatus" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            imageUrl?.takeIf { it.isNotBlank() }?.take(1500)?.let { payload["imageUrl"] = it }
            if (postType == "poll" && cleanOptions.size >= 2) {
                payload["pollOptions"] = cleanOptions
                payload["pollCounts"] = List(cleanOptions.size) { 0L }
            }
            db.collection("community_posts").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "community_posts")
            Result.failure(e)
        }
    }

    suspend fun votePoll(post: CommunityPost, optionIndex: Int): Result<Unit> {
        return try {
            requireUserId()
            if (optionIndex !in post.pollCounts.indices) return Result.failure(IllegalArgumentException("Invalid poll option"))
            val updated = post.pollCounts.toMutableList()
            updated[optionIndex] = updated[optionIndex] + 1L
            db.collection("community_posts").document(post.id).update(
                mapOf("pollCounts" to updated, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "community_posts/${post.id}")
            Result.failure(e)
        }
    }
}
