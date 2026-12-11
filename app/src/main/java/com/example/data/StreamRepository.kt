package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StreamRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun <T> Flow<T>.logAndRethrowFirestoreErrors(
        uid: String,
        op: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- REALTIME STREAMS ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId for profile observation" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observePublicVideos(): Flow<List<CommunityVideo>> = flow {
        val uid = requireUserId()
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeUserVideos(userId: String): Flow<List<CommunityVideo>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId for user videos" }
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSubscriptions(userId: String): Flow<List<Subscription>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId for subscriptions" }
        val path = "users/$uid/subscriptions"
        emitAll(
            db.collection("users").document(uid).collection("subscriptions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Subscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeReactions(userId: String): Flow<List<VideoReaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId for reactions" }
        val path = "users/$uid/videoReactions"
        emitAll(
            db.collection("users").document(uid).collection("videoReactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoReaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId for watchHistory" }
        val path = "users/$uid/watchHistory"
        emitAll(
            db.collection("users").document(uid).collection("watchHistory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePlaylists(userId: String): Flow<List<Playlist>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId for playlists" }
        val path = "users/$uid/playlists"
        emitAll(
            db.collection("users").document(uid).collection("playlists")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Playlist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeComments(videoId: String): Flow<List<VideoComment>> = flow {
        val uid = requireUserId()
        val path = "comments"
        emitAll(
            db.collection("comments")
                .whereEqualTo("videoId", videoId)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- MUTATIONS (All validated, wrapped in try/catch returning Result<T>) ---

    suspend fun ensureUserProfileAndDefaults(
        displayName: String,
        avatarUrl: String?
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "StreamPulse Viewer" }.take(60)
                val sanitizedHandle = "@" + safeName.lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .ifBlank { "creator" }
                    .take(28)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    put("handle", sanitizedHandle)
                    if (!avatarUrl.isNullOrBlank()) {
                        put("avatarUrl", avatarUrl.take(500))
                    }
                    put("bio", "Exploring cinema, music, and creator stories on StreamPulse.")
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                userRef.set(payload).await()
            }

            // Ensure default Watch Later playlist exists
            val wlPath = "users/$uid/playlists/watch_later"
            path = wlPath
            val wlRef = db.collection("users").document(uid)
                .collection("playlists").document("watch_later")
            if (!wlRef.get().await().exists()) {
                wlRef.set(
                    mapOf(
                        "title" to "Watch Later",
                        "description" to "Videos saved to watch anytime",
                        "videoIds" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        handle: String,
        bio: String
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = displayName.trim()
            require(cleanName.length in 1..60) { "Display name must be 1-60 characters." }
            val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
            require(cleanHandle.length in 2..32) { "Handle must be 2-32 characters." }
            val cleanBio = bio.trim().take(300)

            val docRef = db.collection("users").document(uid)
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscription(
        channelId: String,
        channelName: String,
        channelHandle: String,
        avatarSeed: String,
        subscriberLabel: String,
        currentlySubscribed: Boolean
    ): Result<Boolean> {
        var path = "users/unknown/subscriptions/$channelId"
        return try {
            val uid = requireUserId()
            require(channelId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid channelId" }
            path = "users/$uid/subscriptions/$channelId"
            val docRef = db.collection("users").document(uid)
                .collection("subscriptions").document(channelId)
            if (currentlySubscribed) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "channelId" to channelId,
                    "channelName" to channelName.trim().ifBlank { "Creator" }.take(60),
                    "channelHandle" to channelHandle.trim().ifBlank { "@creator" }.take(32),
                    "avatarSeed" to avatarSeed.trim().ifBlank { "SP" }.take(32),
                    "subscriberLabel" to subscriberLabel.trim().ifBlank { "Creator" }.take(32),
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (currentlySubscribed) OperationType.DELETE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleChannelNotifications(channelId: String, enabled: Boolean): Result<Unit> {
        var path = "users/unknown/subscriptions/$channelId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/subscriptions/$channelId"
            db.collection("users").document(uid)
                .collection("subscriptions").document(channelId)
                .update(
                    mapOf(
                        "notificationsEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setVideoReaction(
        video: VideoItem,
        newReaction: ReactionType,
        previousReaction: ReactionType
    ): Result<Unit> {
        var path = "users/unknown/videoReactions/${video.id}"
        return try {
            val uid = requireUserId()
            require(video.id.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid videoId" }
            path = "users/$uid/videoReactions/${video.id}"
            val docRef = db.collection("users").document(uid)
                .collection("videoReactions").document(video.id)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "reaction" to newReaction.name,
                        "title" to video.title.take(120),
                        "channelName" to video.channelName.take(60),
                        "thumbnailKey" to video.thumbnailKey.take(120),
                        "durationLabel" to video.durationLabel.take(16),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "videoId" to video.id,
                        "reaction" to newReaction.name,
                        "title" to video.title.take(120),
                        "channelName" to video.channelName.take(60),
                        "thumbnailKey" to video.thumbnailKey.take(120),
                        "durationLabel" to video.durationLabel.take(16),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Update public community video likeCount atomically by +/-1 if applicable
            if (video.isCommunityUpload && video.visibility == "PUBLIC") {
                val delta = when {
                    previousReaction != ReactionType.LIKE && newReaction == ReactionType.LIKE -> 1L
                    previousReaction == ReactionType.LIKE && newReaction != ReactionType.LIKE -> -1L
                    else -> 0L
                }
                if (delta != 0L) {
                    val vidPath = "videos/${video.id}"
                    path = vidPath
                    db.collection("videos").document(video.id)
                        .update(
                            mapOf(
                                "likeCount" to FieldValue.increment(delta),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordWatchHistory(
        video: VideoItem,
        progressSec: Long,
        incrementCommunityView: Boolean
    ): Result<Unit> {
        var path = "users/unknown/watchHistory/${video.id}"
        return try {
            val uid = requireUserId()
            require(video.id.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid videoId" }
            path = "users/$uid/watchHistory/${video.id}"
            val safeDuration = video.durationSec.coerceIn(1L, 86400L)
            val safeProgress = progressSec.coerceIn(0L, safeDuration)
            val docRef = db.collection("users").document(uid)
                .collection("watchHistory").document(video.id)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "title" to video.title.take(120),
                        "channelName" to video.channelName.take(60),
                        "thumbnailKey" to video.thumbnailKey.take(120),
                        "durationLabel" to video.durationLabel.take(16),
                        "progressSec" to safeProgress,
                        "durationSec" to safeDuration,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "videoId" to video.id,
                        "title" to video.title.take(120),
                        "channelName" to video.channelName.take(60),
                        "thumbnailKey" to video.thumbnailKey.take(120),
                        "durationLabel" to video.durationLabel.take(16),
                        "progressSec" to safeProgress,
                        "durationSec" to safeDuration,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (incrementCommunityView && video.isCommunityUpload && video.visibility == "PUBLIC") {
                path = "videos/${video.id}"
                db.collection("videos").document(video.id)
                    .update(
                        mapOf(
                            "viewCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeWatchHistoryItem(videoId: String): Result<Unit> {
        var path = "users/unknown/watchHistory/$videoId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/watchHistory/$videoId"
            db.collection("users").document(uid)
                .collection("watchHistory").document(videoId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createPlaylist(title: String, description: String?): Result<String> {
        var path = "users/unknown/playlists"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..80) { "Playlist title must be 1-80 characters." }
            val docRef = db.collection("users").document(uid).collection("playlists").document()
            path = docRef.path
            val payload = buildMap<String, Any> {
                put("title", cleanTitle)
                val cleanDesc = description?.trim()
                if (!cleanDesc.isNullOrBlank()) {
                    put("description", cleanDesc.take(300))
                }
                put("videoIds", emptyList<String>())
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistVideos(playlistId: String, videoIds: List<String>): Result<Unit> {
        var path = "users/unknown/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            require(videoIds.size <= 50) { "Playlists can hold up to 50 videos." }
            path = "users/$uid/playlists/$playlistId"
            db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
                .update(
                    mapOf(
                        "videoIds" to videoIds.distinct().take(50),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var path = "users/unknown/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            require(playlistId != "watch_later") { "Watch Later cannot be deleted." }
            path = "users/$uid/playlists/$playlistId"
            db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun publishVideo(
        title: String,
        description: String,
        channelName: String,
        channelHandle: String,
        category: VideoCategory,
        videoUrl: String,
        thumbnailKey: String,
        durationSec: Long,
        shortForm: Boolean,
        visibility: String
    ): Result<String> {
        var path = "videos"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..120) { "Title must be 2-120 characters." }
            val cleanDesc = description.trim().take(1500)
            val cleanUrl = videoUrl.trim()
            require(cleanUrl.length in 5..1000) { "Please provide a valid video URL or pick a clip." }
            val safeDuration = durationSec.coerceIn(1L, 86400L)
            val safeVisibility = if (visibility == "UNLISTED") "UNLISTED" else "PUBLIC"

            val docRef = db.collection("videos").document()
            path = docRef.path
            val payload = mapOf(
                "ownerId" to uid,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "channelName" to channelName.trim().ifBlank { "Creator" }.take(60),
                "channelHandle" to channelHandle.trim().ifBlank { "@creator" }.take(32),
                "category" to category.label,
                "videoUrl" to cleanUrl,
                "thumbnailKey" to thumbnailKey.trim().ifBlank { "cinema" }.take(120),
                "durationLabel" to formatDuration(safeDuration),
                "durationSec" to safeDuration,
                "viewCount" to 0L,
                "likeCount" to 0L,
                "shortForm" to shortForm,
                "visibility" to safeVisibility,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnVideo(
        videoId: String,
        title: String,
        description: String,
        category: VideoCategory,
        visibility: String
    ): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..120) { "Title must be 2-120 characters." }
            val safeVisibility = if (visibility == "UNLISTED") "UNLISTED" else "PUBLIC"
            db.collection("videos").document(videoId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "description" to description.trim().take(1500),
                        "category" to category.label,
                        "visibility" to safeVisibility,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnVideo(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun postComment(
        videoId: String,
        authorName: String,
        text: String
    ): Result<Unit> {
        var path = "comments"
        return try {
            val uid = requireUserId()
            require(videoId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid videoId" }
            val cleanText = text.trim()
            require(cleanText.length in 1..500) { "Comment must be 1-500 characters." }
            val safeAuthor = authorName.trim().ifBlank { "Viewer" }.take(60)
            val initials = safeAuthor.split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "V" }
                .take(2)

            val docRef = db.collection("comments").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "videoId" to videoId,
                    "authorId" to uid,
                    "authorName" to safeAuthor,
                    "authorInitials" to initials,
                    "text" to cleanText,
                    "likeCount" to 0L,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editComment(commentId: String, newText: String): Result<Unit> {
        val path = "comments/$commentId"
        return try {
            requireUserId()
            val cleanText = newText.trim()
            require(cleanText.length in 1..500) { "Comment must be 1-500 characters." }
            db.collection("comments").document(commentId)
                .update(
                    mapOf(
                        "text" to cleanText,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun likeComment(commentId: String, increment: Boolean): Result<Unit> {
        val path = "comments/$commentId"
        return try {
            requireUserId()
            db.collection("comments").document(commentId)
                .update(
                    mapOf(
                        "likeCount" to FieldValue.increment(if (increment) 1L else -1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(commentId: String): Result<Unit> {
        val path = "comments/$commentId"
        return try {
            requireUserId()
            db.collection("comments").document(commentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
