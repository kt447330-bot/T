package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReactionType
import com.example.data.Subscription
import com.example.data.UiState
import com.example.data.VideoComment
import com.example.data.VideoItem
import com.example.data.formatCount
import com.example.data.formatRelativeTimestamp
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.CompactVideoRow
import com.example.ui.components.shareVideo
import com.example.ui.theme.PulseCrimson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchScreen(
    video: VideoItem,
    currentUserId: String,
    initialProgressSec: Long,
    isFullscreen: Boolean,
    subscription: Subscription?,
    reaction: ReactionType,
    isInWatchLater: Boolean,
    commentsState: UiState<List<VideoComment>>,
    likedCommentIds: Set<String>,
    recommendedVideos: List<VideoItem>,
    onToggleFullscreen: () -> Unit,
    onMinimize: () -> Unit,
    onProgressReport: (Long) -> Unit,
    onToggleSubscribe: () -> Unit,
    onToggleBell: () -> Unit,
    onReact: (ReactionType) -> Unit,
    onToggleWatchLater: () -> Unit,
    onSaveToPlaylist: () -> Unit,
    onPostComment: (String) -> Unit,
    onEditComment: (String, String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onLikeComment: (String) -> Unit,
    onSelectRecommended: (VideoItem) -> Unit,
    onChannelClick: () -> Unit
) {
    val context = LocalContext.current
    var descriptionExpanded by remember(video.id) { mutableStateOf(false) }
    var commentsSheetOpen by remember(video.id) { mutableStateOf(false) }
    var seekRequestSec by remember(video.id) { mutableStateOf<Long?>(null) }

    BackHandler {
        if (isFullscreen) {
            onToggleFullscreen()
        } else {
            onMinimize()
        }
    }

    val commentsList = (commentsState as? UiState.Success)?.data.orEmpty()
    val effectiveLikeCount = video.likeCount +
        if (!video.isCommunityUpload && reaction == ReactionType.LIKE) 1L else 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (isFullscreen) Modifier else Modifier.statusBarsPadding())
    ) {
        // Real Media3 ExoPlayer surface
        StreamExoPlayerBox(
            videoUrl = video.videoUrl,
            initialPositionSec = initialProgressSec,
            seekToSecRequest = seekRequestSec,
            onSeekRequestConsumed = { seekRequestSec = null },
            isFullscreen = isFullscreen,
            onToggleFullscreen = onToggleFullscreen,
            onMinimize = onMinimize,
            onProgressReport = onProgressReport,
            modifier = if (isFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            }
        )

        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Video Title & Expandable Description / Chapters
                item(key = "header_${video.id}") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { descriptionExpanded = !descriptionExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (descriptionExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle description",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${formatCount(video.viewCount)} views · ${video.publishedLabel} · #${video.category.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        AnimatedVisibility(visible = descriptionExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = video.description.ifBlank { "No description added." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (video.chapters.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text(
                                        text = "Chapters (tap to jump)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    video.chapters.forEach { chapter ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { seekRequestSec = chapter.timestampSec }
                                                .padding(vertical = 6.dp, horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = PulseCrimson.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = chapter.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PulseCrimson,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = chapter.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Channel & Subscribe Row
                item(key = "channel_${video.id}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onChannelClick)
                        ) {
                            ChannelAvatar(
                                seed = video.channelAvatarSeed,
                                size = 42.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = video.channelName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = video.subscriberLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (subscription != null) {
                            IconButton(
                                onClick = onToggleBell,
                                modifier = Modifier.testTag("watch_bell_button")
                            ) {
                                Icon(
                                    imageVector = if (subscription.notificationsEnabled) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.NotificationsOff
                                    },
                                    contentDescription = "Toggle channel notifications",
                                    tint = if (subscription.notificationsEnabled) PulseCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = onToggleSubscribe,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (subscription != null) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    PulseCrimson
                                },
                                contentColor = if (subscription != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    Color.White
                                }
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("watch_subscribe_button")
                        ) {
                            Text(
                                text = if (subscription != null) "Subscribed" else "Subscribe",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Action Pill Bar (Like/Dislike, Share, Save, Watch Later)
                item(key = "actions_${video.id}") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(999.dp)
                                )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable { onReact(ReactionType.LIKE) }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                            .testTag("watch_like_button")
                                    ) {
                                        Icon(
                                            imageVector = if (reaction == ReactionType.LIKE) {
                                                Icons.Rounded.ThumbUp
                                            } else {
                                                Icons.Outlined.ThumbUp
                                            },
                                            contentDescription = "Like video",
                                            tint = if (reaction == ReactionType.LIKE) PulseCrimson else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = formatCount(effectiveLikeCount),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (reaction == ReactionType.LIKE) PulseCrimson else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(20.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clickable { onReact(ReactionType.DISLIKE) }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                            .testTag("watch_dislike_button")
                                    ) {
                                        Icon(
                                            imageVector = if (reaction == ReactionType.DISLIKE) {
                                                Icons.Rounded.ThumbDown
                                            } else {
                                                Icons.Outlined.ThumbDown
                                            },
                                            contentDescription = "Dislike video",
                                            tint = if (reaction == ReactionType.DISLIKE) PulseCrimson else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            ActionPill(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                highlighted = false,
                                testTag = "watch_share_button",
                                onClick = { shareVideo(context, video) }
                            )
                        }

                        item {
                            ActionPill(
                                icon = if (isInWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                label = if (isInWatchLater) "Saved" else "Watch Later",
                                highlighted = isInWatchLater,
                                testTag = "watch_later_button",
                                onClick = onToggleWatchLater
                            )
                        }

                        item {
                            ActionPill(
                                icon = Icons.Rounded.PlaylistAdd,
                                label = "Playlist",
                                highlighted = false,
                                testTag = "watch_playlist_button",
                                onClick = onSaveToPlaylist
                            )
                        }
                    }
                }

                // Interactive Comments Preview Card
                item(key = "comments_preview_${video.id}") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clickable { commentsSheetOpen = true }
                            .testTag("comments_preview_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Comments",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${commentsList.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val topComment = commentsList.firstOrNull()
                            if (topComment != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ChannelAvatar(seed = topComment.authorInitials, size = 26.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "${topComment.authorName}: ${topComment.text}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    text = "Be the first to share your thoughts on this video...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Up Next Queue
                item(key = "up_next_header") {
                    Text(
                        text = "Up Next",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
                    )
                }

                items(recommendedVideos, key = { it.id }) { rec ->
                    CompactVideoRow(
                        video = rec,
                        onClick = { onSelectRecommended(rec) }
                    )
                }
            }
        }
    }

    if (commentsSheetOpen) {
        CommentsModalSheet(
            comments = commentsList,
            currentUserId = currentUserId,
            likedCommentIds = likedCommentIds,
            onPostComment = onPostComment,
            onEditComment = onEditComment,
            onDeleteComment = onDeleteComment,
            onLikeComment = onLikeComment,
            onDismiss = { commentsSheetOpen = false }
        )
    }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) PulseCrimson.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .border(
                1.dp,
                if (highlighted) PulseCrimson.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(999.dp)
            )
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) PulseCrimson else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) PulseCrimson else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsModalSheet(
    comments: List<VideoComment>,
    currentUserId: String,
    likedCommentIds: Set<String>,
    onPostComment: (String) -> Unit,
    onEditComment: (String, String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onLikeComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draftText by remember { mutableStateOf("") }
    var editingCommentId by remember { mutableStateOf<String?>(null) }
    var editingText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Comments (${comments.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Comment Composer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { if (it.length <= 500) draftText = it },
                    placeholder = { Text("Add a public comment...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input_field")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (draftText.trim().isNotEmpty()) {
                            onPostComment(draftText.trim())
                            draftText = ""
                        }
                    },
                    enabled = draftText.trim().isNotEmpty(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (draftText.trim().isNotEmpty()) PulseCrimson else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .testTag("comment_send_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = "Post comment",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            if (comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No comments yet. Start the conversation!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        val isMine = comment.authorId == currentUserId
                        val isLiked = likedCommentIds.contains(comment.id)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            ChannelAvatar(seed = comment.authorInitials, size = 34.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = formatRelativeTimestamp(comment.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (editingCommentId == comment.id) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = editingText,
                                        onValueChange = { if (it.length <= 500) editingText = it },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                        TextButton(onClick = { editingCommentId = null }) { Text("Cancel") }
                                        TextButton(
                                            onClick = {
                                                if (editingText.trim().isNotEmpty()) {
                                                    onEditComment(comment.id, editingText.trim())
                                                    editingCommentId = null
                                                }
                                            }
                                        ) { Text("Save", color = PulseCrimson) }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = comment.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onLikeComment(comment.id) }
                                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isLiked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                                contentDescription = "Like comment",
                                                tint = if (isLiked) PulseCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = formatCount(comment.likeCount),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isMine) {
                                            IconButton(
                                                onClick = {
                                                    editingCommentId = comment.id
                                                    editingText = comment.text
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Edit comment",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteComment(comment.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = "Delete comment",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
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
        }
    }
}
