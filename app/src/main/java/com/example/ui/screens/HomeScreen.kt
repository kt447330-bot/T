package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CuratedCatalog
import com.example.data.UserProfile
import com.example.data.VideoCategory
import com.example.data.VideoItem
import com.example.data.WatchHistoryEntry
import com.example.data.formatCount
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.VideoThumbnailImage
import com.example.ui.components.shareVideo
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseCrimson

@Composable
fun HomeScreen(
    videos: List<VideoItem>,
    shorts: List<VideoItem>,
    selectedCategory: VideoCategory,
    watchHistory: List<WatchHistoryEntry>,
    userProfile: UserProfile?,
    onCategorySelected: (VideoCategory) -> Unit,
    onSearchClick: () -> Unit,
    onCreateClick: () -> Unit,
    onProfileClick: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onShortShelfClick: (Int) -> Unit,
    onChannelClick: (VideoItem) -> Unit,
    onWatchLaterClick: (VideoItem) -> Unit,
    onSaveToPlaylistClick: (VideoItem) -> Unit,
    bottomPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val progressById = watchHistory.associateBy { it.videoId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Editorial Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(PulseCrimson, PulseCoral))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "StreamPulse",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = "StreamPulse",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onCreateClick,
                    modifier = Modifier.testTag("top_create_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = "Publish video",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.testTag("top_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search videos",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                ChannelAvatar(
                    seed = userProfile?.displayName?.take(2) ?: "SP",
                    size = 32.dp,
                    avatarUrl = userProfile?.avatarUrl,
                    modifier = Modifier
                        .clickable(onClick = onProfileClick)
                        .testTag("top_profile_avatar")
                )
            }
        }

        // Category Filter Rail
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(VideoCategory.entries) { category ->
                val selected = category == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelected(category) },
                    label = {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                        selectedLabelColor = MaterialTheme.colorScheme.background,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = null,
                    modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Main Feed
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                top = 6.dp,
                bottom = bottomPadding.calculateBottomPadding() + 16.dp
            )
        ) {
            if (videos.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No ${selectedCategory.label} videos yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap + above to publish your first clip in this category.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // First video card before Shorts shelf
                val leadVideos = videos.take(2)
                val remainingVideos = videos.drop(2)

                items(leadVideos, key = { it.id }) { video ->
                    val hist = progressById[video.id]
                    val fraction = hist?.let { it.progressSec.toFloat() / it.durationSec.coerceAtLeast(1L).toFloat() }
                    VideoFeedCard(
                        video = video,
                        watchProgressFraction = fraction,
                        onVideoClick = { onVideoClick(video) },
                        onChannelClick = { onChannelClick(video) },
                        onWatchLaterClick = { onWatchLaterClick(video) },
                        onSaveToPlaylistClick = { onSaveToPlaylistClick(video) },
                        onShareClick = { shareVideo(context, video) }
                    )
                }

                // Shorts Horizontal Shelf (shown on All or matching Shorts)
                if (shorts.isNotEmpty() && selectedCategory == VideoCategory.ALL) {
                    item(key = "shorts_shelf") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Whatshot,
                                    contentDescription = null,
                                    tint = PulseCrimson,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Shorts",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(shorts.indices.toList(), key = { idx -> shorts[idx].id }) { idx ->
                                    val shortVideo = shorts[idx]
                                    Box(
                                        modifier = Modifier
                                            .width(156.dp)
                                            .aspectRatio(9f / 15f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onShortShelfClick(idx) }
                                            .testTag("shorts_shelf_card_${shortVideo.id}")
                                    ) {
                                        VideoThumbnailImage(
                                            thumbnailKey = shortVideo.thumbnailKey,
                                            contentDescription = shortVideo.title,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            Color.Transparent,
                                                            Color.Transparent,
                                                            Color.Black.copy(alpha = 0.85f)
                                                        )
                                                    )
                                                )
                                        )
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = shortVideo.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "${formatCount(shortVideo.viewCount)} views",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }

                items(remainingVideos, key = { it.id }) { video ->
                    val hist = progressById[video.id]
                    val fraction = hist?.let { it.progressSec.toFloat() / it.durationSec.coerceAtLeast(1L).toFloat() }
                    VideoFeedCard(
                        video = video,
                        watchProgressFraction = fraction,
                        onVideoClick = { onVideoClick(video) },
                        onChannelClick = { onChannelClick(video) },
                        onWatchLaterClick = { onWatchLaterClick(video) },
                        onSaveToPlaylistClick = { onSaveToPlaylistClick(video) },
                        onShareClick = { shareVideo(context, video) }
                    )
                }
            }
        }
    }
}
