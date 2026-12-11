package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class VideoCategory(val label: String) {
    ALL("All"),
    CINEMA("Cinema"),
    TECH("Tech"),
    MUSIC("Music"),
    GAMING("Gaming"),
    SCIENCE("Science"),
    VLOGS("Vlogs"),
    LIVE("Live");

    companion object {
        val publishable: List<VideoCategory> = entries.filter { it != ALL }

        fun fromRaw(raw: String): VideoCategory =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: CINEMA
    }
}

enum class ReactionType {
    LIKE, DISLIKE, NONE;

    companion object {
        fun fromRaw(raw: String): ReactionType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

// --- FIRESTORE DATA MODELS (Strict @Keep, @IgnoreExtraProperties, @DocumentId, default values) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val avatarUrl: String? = null,
    val bio: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Subscription(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val avatarSeed: String = "",
    val subscriberLabel: String = "",
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoReaction(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val reaction: String = ReactionType.NONE.name,
    val title: String = "",
    val channelName: String = "",
    val thumbnailKey: String = "cinema",
    val durationLabel: String = "00:00",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryEntry(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val title: String = "",
    val channelName: String = "",
    val thumbnailKey: String = "cinema",
    val durationLabel: String = "00:00",
    val progressSec: Long = 0L,
    val durationSec: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String? = null,
    val videoIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityVideo(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val description: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val category: String = "Cinema",
    val videoUrl: String = "",
    val thumbnailKey: String = "cinema",
    val durationLabel: String = "01:00",
    val durationSec: Long = 60L,
    val viewCount: Long = 0L,
    val likeCount: Long = 0L,
    val shortForm: Boolean = false,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorInitials: String = "U",
    val text: String = "",
    val likeCount: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- UNIFIED UI DOMAIN MODELS ---

data class VideoChapter(
    val title: String,
    val timestampSec: Long,
    val label: String
)

data class ChannelInfo(
    val channelId: String,
    val name: String,
    val handle: String,
    val avatarSeed: String,
    val subscriberLabel: String,
    val bio: String,
    val verified: Boolean = true
)

data class VideoItem(
    val id: String,
    val title: String,
    val description: String,
    val channelId: String,
    val channelName: String,
    val channelHandle: String,
    val channelAvatarSeed: String,
    val subscriberLabel: String,
    val category: VideoCategory,
    val videoUrl: String,
    val thumbnailKey: String,
    val durationLabel: String,
    val durationSec: Long,
    val viewCount: Long,
    val likeCount: Long,
    val publishedLabel: String,
    val shortForm: Boolean = false,
    val isLive: Boolean = false,
    val isCommunityUpload: Boolean = false,
    val ownerId: String? = null,
    val visibility: String = "PUBLIC",
    val chapters: List<VideoChapter> = emptyList(),
    val tags: List<String> = emptyList()
)

fun CommunityVideo.toVideoItem(): VideoItem {
    val initials = channelName.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "SP" }
    return VideoItem(
        id = id,
        title = title,
        description = description,
        channelId = "creator_${ownerId.take(12)}",
        channelName = channelName,
        channelHandle = channelHandle,
        channelAvatarSeed = initials,
        subscriberLabel = "Creator Studio",
        category = VideoCategory.fromRaw(category),
        videoUrl = videoUrl,
        thumbnailKey = thumbnailKey,
        durationLabel = durationLabel,
        durationSec = durationSec.coerceAtLeast(1L),
        viewCount = viewCount,
        likeCount = likeCount,
        publishedLabel = formatRelativeTimestamp(createdAt),
        shortForm = shortForm,
        isLive = category.equals("Live", ignoreCase = true),
        isCommunityUpload = true,
        ownerId = ownerId,
        visibility = visibility,
        tags = listOf(category, if (shortForm) "Shorts" else "Creator")
    )
}

fun formatCount(count: Long): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0).removeSuffix(".0")
    count >= 1_000 -> String.format("%.1fK", count / 1_000.0).removeSuffix(".0")
    else -> count.toString()
}

fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hrs > 0) {
        String.format("%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format("%02d:%02d", mins, secs)
    }
}

fun formatRelativeTimestamp(timestamp: Timestamp?): String {
    val ts = timestamp ?: return "Just now"
    val diffSec = ((System.currentTimeMillis() - ts.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "Just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        diffSec < 604800 -> "${diffSec / 86400}d ago"
        else -> "${diffSec / 604800}w ago"
    }
}
