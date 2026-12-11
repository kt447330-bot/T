package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.ChannelInfo
import com.example.data.CuratedCatalog
import com.example.data.Subscription
import com.example.data.VideoItem
import com.example.data.WatchHistoryEntry
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.shareVideo
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseCrimson

@Composable
fun SubscriptionsScreen(
    subscriptions: List<Subscription>,
    selectedChannelId: String?,
    allVideos: List<VideoItem>,
    watchHistory: List<WatchHistoryEntry>,
    onSelectChannelFilter: (String?) -> Unit,
    onToggleSubscribeChannel: (ChannelInfo) -> Unit,
    onToggleBell: (Subscription) -> Unit,
    onSearchClick: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onOpenChannel: (ChannelInfo) -> Unit,
    onWatchLaterClick: (VideoItem) -> Unit,
    onSaveToPlaylistClick: (VideoItem) -> Unit,
    bottomPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val subscribedIds = subscriptions.map { it.channelId }.toSet()
    val progressById = watchHistory.associateBy { it.videoId }

    val feedVideos = allVideos.filter { video ->
        !video.shortForm &&
            subscribedIds.contains(video.channelId) &&
            (selectedChannelId == null || video.channelId == selectedChannelId)
    }

    val discoverChannels = CuratedCatalog.channels.filterNot { subscribedIds.contains(it.channelId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Subscriptions",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier.testTag("subs_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search channels",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (subscriptions.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { onSelectChannelFilter(null) }
                            .testTag("subs_filter_all")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selectedChannelId == null) PulseCrimson else MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Subscriptions,
                                contentDescription = "All subscriptions",
                                tint = if (selectedChannelId == null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "All",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedChannelId == null) PulseCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                items(subscriptions, key = { it.channelId }) { sub ->
                    val isSelected = selectedChannelId == sub.channelId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clickable { onSelectChannelFilter(sub.channelId) }
                            .testTag("subs_channel_chip_${sub.channelId}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, PulseCrimson, CircleShape)
                                    } else Modifier
                                )
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ChannelAvatar(seed = sub.avatarSeed, size = 48.dp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = sub.channelName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) PulseCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                top = 10.dp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            )
        ) {
            if (subscriptions.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(PulseCrimson.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Subscriptions,
                                    contentDescription = null,
                                    tint = PulseCrimson,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "Build your creator feed",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Subscribe to creators below to see their latest uploads and manage bell notifications here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // Selected channel bell banner
                val selectedSub = subscriptions.firstOrNull { it.channelId == selectedChannelId }
                if (selectedSub != null) {
                    item(key = "selected_sub_banner") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedSub.channelName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${selectedSub.channelHandle} · ${selectedSub.subscriberLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onToggleBell(selectedSub) }) {
                                    Icon(
                                        imageVector = if (selectedSub.notificationsEnabled) {
                                            Icons.Rounded.NotificationsActive
                                        } else {
                                            Icons.Rounded.NotificationsOff
                                        },
                                        contentDescription = "Toggle notifications",
                                        tint = if (selectedSub.notificationsEnabled) PulseCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                items(feedVideos, key = { it.id }) { video ->
                    val hist = progressById[video.id]
                    val fraction = hist?.let { it.progressSec.toFloat() / it.durationSec.coerceAtLeast(1L).toFloat() }
                    VideoFeedCard(
                        video = video,
                        watchProgressFraction = fraction,
                        onVideoClick = { onVideoClick(video) },
                        onChannelClick = {
                            val ch = CuratedCatalog.channels.firstOrNull { it.channelId == video.channelId }
                                ?: ChannelInfo(
                                    channelId = video.channelId,
                                    name = video.channelName,
                                    handle = video.channelHandle,
                                    avatarSeed = video.channelAvatarSeed,
                                    subscriberLabel = video.subscriberLabel,
                                    bio = "StreamPulse Creator"
                                )
                            onOpenChannel(ch)
                        },
                        onWatchLaterClick = { onWatchLaterClick(video) },
                        onSaveToPlaylistClick = { onSaveToPlaylistClick(video) },
                        onShareClick = { shareVideo(context, video) }
                    )
                }
            }

            if (discoverChannels.isNotEmpty()) {
                item(key = "discover_header") {
                    Text(
                        text = "Discover Creators",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
                    )
                }

                items(discoverChannels, key = { it.channelId }) { channel ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                            .clickable { onOpenChannel(channel) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChannelAvatar(seed = channel.avatarSeed, size = 46.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = channel.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "${channel.handle} · ${channel.subscriberLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onToggleSubscribeChannel(channel) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PulseCrimson,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("discover_subscribe_${channel.channelId}")
                            ) {
                                Text("Subscribe", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelDetailScreen(
    channel: ChannelInfo,
    subscription: Subscription?,
    channelVideos: List<VideoItem>,
    onBack: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onToggleBell: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onWatchLaterClick: (VideoItem) -> Unit,
    onSaveToPlaylistClick: (VideoItem) -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("channel_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    PulseCrimson.copy(alpha = 0.85f),
                                    PulseCoral.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChannelAvatar(seed = channel.avatarSeed, size = 60.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${channel.handle} · ${channel.subscriberLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = channel.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onToggleSubscribe,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (subscription != null) MaterialTheme.colorScheme.surfaceContainerHigh else PulseCrimson,
                                contentColor = if (subscription != null) MaterialTheme.colorScheme.onSurface else Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (subscription != null) "Subscribed" else "Subscribe")
                        }
                        if (subscription != null) {
                            IconButton(
                                onClick = onToggleBell,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                Icon(
                                    imageVector = if (subscription.notificationsEnabled) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.NotificationsOff
                                    },
                                    contentDescription = "Notifications",
                                    tint = if (subscription.notificationsEnabled) PulseCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
            }

            items(channelVideos, key = { it.id }) { video ->
                VideoFeedCard(
                    video = video,
                    watchProgressFraction = null,
                    onVideoClick = { onVideoClick(video) },
                    onChannelClick = {},
                    onWatchLaterClick = { onWatchLaterClick(video) },
                    onSaveToPlaylistClick = { onSaveToPlaylistClick(video) },
                    onShareClick = { shareVideo(context, video) }
                )
            }
        }
    }
}
