package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReactionType
import com.example.data.Subscription
import com.example.data.VideoItem
import com.example.data.VideoReaction
import com.example.data.formatCount
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.shareVideo
import com.example.ui.player.ShortVideoPlayerSurface
import com.example.ui.theme.PulseCrimson

@Composable
fun ShortsScreen(
    shorts: List<VideoItem>,
    initialPage: Int,
    subscriptions: List<Subscription>,
    reactions: List<VideoReaction>,
    onToggleSubscribe: (VideoItem) -> Unit,
    onReact: (VideoItem, ReactionType) -> Unit,
    onSaveToPlaylist: (VideoItem) -> Unit,
    onOpenFullWatch: (VideoItem) -> Unit,
    bottomPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current

    if (shorts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No Shorts available yet.",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
        return
    }

    val safeInitial = initialPage.coerceIn(0, (shorts.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { shorts.size })
    val subIds = remember(subscriptions) { subscriptions.map { it.channelId }.toSet() }
    val reactionMap = remember(reactions) {
        reactions.associate { it.videoId to ReactionType.fromRaw(it.reaction) }
    }

    LaunchedEffect(safeInitial) {
        if (pagerState.currentPage != safeInitial) {
            pagerState.scrollToPage(safeInitial)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val shortVideo = shorts[page]
            val isActive = pagerState.currentPage == page
            val isSubscribed = subIds.contains(shortVideo.channelId)
            val reaction = reactionMap[shortVideo.id] ?: ReactionType.NONE
            val likeCount = shortVideo.likeCount +
                if (!shortVideo.isCommunityUpload && reaction == ReactionType.LIKE) 1L else 0L

            Box(modifier = Modifier.fillMaxSize()) {
                ShortVideoPlayerSurface(
                    videoUrl = shortVideo.videoUrl,
                    isActivePage = isActive,
                    modifier = Modifier.fillMaxSize()
                )

                // Top & bottom cinema gradients for legibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                            )
                        )
                )

                // Top Shorts Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Shorts",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${page + 1} / ${shorts.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Right-side floating action rail
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 14.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 28.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ShortRailAction(
                        icon = if (reaction == ReactionType.LIKE) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                        label = formatCount(likeCount),
                        active = reaction == ReactionType.LIKE,
                        testTag = "short_like_${shortVideo.id}",
                        onClick = { onReact(shortVideo, ReactionType.LIKE) }
                    )
                    ShortRailAction(
                        icon = if (reaction == ReactionType.DISLIKE) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
                        label = "Dislike",
                        active = reaction == ReactionType.DISLIKE,
                        testTag = "short_dislike_${shortVideo.id}",
                        onClick = { onReact(shortVideo, ReactionType.DISLIKE) }
                    )
                    ShortRailAction(
                        icon = Icons.AutoMirrored.Rounded.Comment,
                        label = "Discuss",
                        active = false,
                        testTag = "short_comment_${shortVideo.id}",
                        onClick = { onOpenFullWatch(shortVideo) }
                    )
                    ShortRailAction(
                        icon = Icons.Rounded.Share,
                        label = "Share",
                        active = false,
                        testTag = "short_share_${shortVideo.id}",
                        onClick = { shareVideo(context, shortVideo) }
                    )
                    ShortRailAction(
                        icon = Icons.Rounded.PlaylistAdd,
                        label = "Save",
                        active = false,
                        testTag = "short_save_${shortVideo.id}",
                        onClick = { onSaveToPlaylist(shortVideo) }
                    )
                }

                // Bottom-left creator & caption info
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(0.78f)
                        .padding(
                            start = 16.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 28.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChannelAvatar(seed = shortVideo.channelAvatarSeed, size = 36.dp)
                        Text(
                            text = shortVideo.channelHandle,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Button(
                            onClick = { onToggleSubscribe(shortVideo) },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSubscribed) Color.White.copy(alpha = 0.22f) else PulseCrimson,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("short_subscribe_${shortVideo.id}")
                        ) {
                            Text(
                                text = if (isSubscribed) "Subscribed" else "Subscribe",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Text(
                        text = shortVideo.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortRailAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) PulseCrimson.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.48f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}
