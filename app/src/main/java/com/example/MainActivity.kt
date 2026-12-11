package com.example

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.ChannelInfo
import com.example.data.CuratedCatalog
import com.example.data.ReactionType
import com.example.data.StreamRepository
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SaveToPlaylistSheet
import com.example.ui.player.WatchScreen
import com.example.ui.screens.ChannelDetailScreen
import com.example.ui.screens.CreateVideoSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseCrimson
import com.example.ui.theme.StreamPulseTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.PlayerMode
import com.example.viewmodel.StreamViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        StreamPulseTheme(darkTheme = true) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "StreamPulse Creator"
        val photoUrl = user.photoUrl?.toString()
        key(uid) {
            val viewModel: StreamViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        StreamViewModel(
                            repository = StreamRepository(db),
                            currentUserId = uid,
                            initialDisplayName = displayName,
                            initialPhotoUrl = photoUrl
                        )
                    }
                }
            )
            StreamPulseApp(
                viewModel = viewModel,
                fallbackDisplayName = displayName
            )
        }
    }
}

@Composable
private fun StreamPulseApp(
    viewModel: StreamViewModel,
    fallbackDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedSubChannelId by viewModel.selectedSubscriptionChannelId.collectAsStateWithLifecycle()
    val isSearchOpen by viewModel.isSearchOpen.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val isCreateSheetOpen by viewModel.isCreateSheetOpen.collectAsStateWithLifecycle()
    val activeVideo by viewModel.activeVideo.collectAsStateWithLifecycle()
    val playerMode by viewModel.playerMode.collectAsStateWithLifecycle()
    val isFullscreen by viewModel.isFullscreen.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val saveToPlaylistTarget by viewModel.saveToPlaylistTarget.collectAsStateWithLifecycle()
    val selectedPlaylistId by viewModel.selectedPlaylistId.collectAsStateWithLifecycle()
    val selectedChannelDetail by viewModel.selectedChannelDetail.collectAsStateWithLifecycle()
    val likedCommentIds by viewModel.likedCommentIds.collectAsStateWithLifecycle()

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val subscriptionsState by viewModel.subscriptionsState.collectAsStateWithLifecycle()
    val reactionsState by viewModel.reactionsState.collectAsStateWithLifecycle()
    val watchHistoryState by viewModel.watchHistoryState.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlistsState.collectAsStateWithLifecycle()
    val studioVideosState by viewModel.userStudioVideosState.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activeVideoCommentsState.collectAsStateWithLifecycle()

    val allVideos by viewModel.allVideos.collectAsStateWithLifecycle()
    val longFormFeed by viewModel.longFormFeedVideos.collectAsStateWithLifecycle()
    val shortsVideos by viewModel.shortsVideos.collectAsStateWithLifecycle()

    var initialShortIndex by remember { mutableIntStateOf(0) }

    val userProfile = (userProfileState as? UiState.Success)?.data
    val subscriptions = (subscriptionsState as? UiState.Success)?.data.orEmpty()
    val reactions = (reactionsState as? UiState.Success)?.data.orEmpty()
    val watchHistory = (watchHistoryState as? UiState.Success)?.data.orEmpty()
    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
    val studioVideos = (studioVideosState as? UiState.Success)?.data.orEmpty()

    // Sync screen orientation when toggling fullscreen video
    LaunchedEffect(isFullscreen) {
        val activity = context as? Activity ?: return@LaunchedEffect
        activity.requestedOrientation = if (isFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
            viewModel.clearSnackbar()
        }
    }

    StreamPulseTheme(darkTheme = isDarkTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    val hideBars = playerMode == PlayerMode.EXPANDED ||
                        isSearchOpen ||
                        selectedPlaylistId != null ||
                        selectedChannelDetail != null
                    if (!hideBars) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AnimatedVisibility(
                                visible = playerMode == PlayerMode.MINI && activeVideo != null,
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut()
                            ) {
                                activeVideo?.let { miniVid ->
                                    MiniPlayerBar(
                                        video = miniVid,
                                        onExpand = { viewModel.expandPlayer() },
                                        onClose = { viewModel.closePlayer() }
                                    )
                                }
                            }

                            StreamPulseBottomBar(
                                selectedTab = selectedTab,
                                onSelectTab = { tab ->
                                    if (tab == AppTab.SHORTS) initialShortIndex = 0
                                    viewModel.selectTab(tab)
                                },
                                onCreateClick = { viewModel.openCreateSheet() }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val contentBottom = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                when (selectedTab) {
                    AppTab.HOME -> HomeScreen(
                        videos = longFormFeed,
                        shorts = shortsVideos,
                        selectedCategory = selectedCategory,
                        watchHistory = watchHistory,
                        userProfile = userProfile,
                        onCategorySelected = viewModel::selectCategory,
                        onSearchClick = viewModel::openSearch,
                        onCreateClick = viewModel::openCreateSheet,
                        onProfileClick = { viewModel.selectTab(AppTab.LIBRARY) },
                        onVideoClick = viewModel::openVideo,
                        onShortShelfClick = { idx ->
                            initialShortIndex = idx
                            viewModel.selectTab(AppTab.SHORTS)
                        },
                        onChannelClick = { video ->
                            val ch = CuratedCatalog.channels.firstOrNull { it.channelId == video.channelId }
                                ?: ChannelInfo(
                                    channelId = video.channelId,
                                    name = video.channelName,
                                    handle = video.channelHandle,
                                    avatarSeed = video.channelAvatarSeed,
                                    subscriberLabel = video.subscriberLabel,
                                    bio = "StreamPulse Creator"
                                )
                            viewModel.openChannelDetail(ch)
                        },
                        onWatchLaterClick = { viewModel.toggleWatchLater(it.id) },
                        onSaveToPlaylistClick = viewModel::openSaveToPlaylist,
                        bottomPadding = contentBottom
                    )

                    AppTab.SHORTS -> ShortsScreen(
                        shorts = shortsVideos,
                        initialPage = initialShortIndex,
                        subscriptions = subscriptions,
                        reactions = reactions,
                        onToggleSubscribe = { shortVid ->
                            viewModel.toggleSubscribe(
                                channelId = shortVid.channelId,
                                channelName = shortVid.channelName,
                                channelHandle = shortVid.channelHandle,
                                avatarSeed = shortVid.channelAvatarSeed,
                                subscriberLabel = shortVid.subscriberLabel
                            )
                        },
                        onReact = viewModel::toggleVideoReaction,
                        onSaveToPlaylist = viewModel::openSaveToPlaylist,
                        onOpenFullWatch = viewModel::openVideo,
                        bottomPadding = contentBottom
                    )

                    AppTab.SUBSCRIPTIONS -> SubscriptionsScreen(
                        subscriptions = subscriptions,
                        selectedChannelId = selectedSubChannelId,
                        allVideos = allVideos,
                        watchHistory = watchHistory,
                        onSelectChannelFilter = viewModel::selectSubscriptionChannel,
                        onToggleSubscribeChannel = { ch ->
                            viewModel.toggleSubscribe(
                                channelId = ch.channelId,
                                channelName = ch.name,
                                channelHandle = ch.handle,
                                avatarSeed = ch.avatarSeed,
                                subscriberLabel = ch.subscriberLabel
                            )
                        },
                        onToggleBell = { sub ->
                            viewModel.toggleChannelBell(sub.channelId, sub.notificationsEnabled)
                        },
                        onSearchClick = viewModel::openSearch,
                        onVideoClick = viewModel::openVideo,
                        onOpenChannel = viewModel::openChannelDetail,
                        onWatchLaterClick = { viewModel.toggleWatchLater(it.id) },
                        onSaveToPlaylistClick = viewModel::openSaveToPlaylist,
                        bottomPadding = contentBottom
                    )

                    AppTab.LIBRARY -> LibraryScreen(
                        userProfile = userProfile,
                        fallbackDisplayName = fallbackDisplayName,
                        isDarkTheme = isDarkTheme,
                        watchHistory = watchHistory,
                        reactions = reactions,
                        playlists = playlists,
                        studioVideos = studioVideos,
                        allVideos = allVideos,
                        onToggleTheme = viewModel::toggleDarkTheme,
                        onSignOut = {
                            viewModel.closePlayer()
                            signOutUser(credentialManager, scope)
                        },
                        onUpdateProfile = viewModel::updateProfile,
                        onVideoClick = viewModel::openVideo,
                        onRemoveHistory = viewModel::removeWatchHistory,
                        onOpenPlaylist = viewModel::openPlaylistDetail,
                        onCreatePlaylist = { title, desc -> viewModel.createPlaylist(title, desc) },
                        onOpenCreateVideo = viewModel::openCreateSheet,
                        onUpdateOwnVideo = viewModel::updateOwnVideo,
                        onDeleteOwnVideo = viewModel::deleteOwnVideo,
                        bottomPadding = contentBottom
                    )
                }
            }

            // Channel Detail Overlay
            selectedChannelDetail?.let { channel ->
                val sub = subscriptions.firstOrNull { it.channelId == channel.channelId }
                val channelVideos = allVideos.filter { it.channelId == channel.channelId }
                ChannelDetailScreen(
                    channel = channel,
                    subscription = sub,
                    channelVideos = channelVideos,
                    onBack = { viewModel.openChannelDetail(null) },
                    onToggleSubscribe = {
                        viewModel.toggleSubscribe(
                            channelId = channel.channelId,
                            channelName = channel.name,
                            channelHandle = channel.handle,
                            avatarSeed = channel.avatarSeed,
                            subscriberLabel = channel.subscriberLabel
                        )
                    },
                    onToggleBell = {
                        sub?.let { viewModel.toggleChannelBell(it.channelId, it.notificationsEnabled) }
                    },
                    onVideoClick = viewModel::openVideo,
                    onWatchLaterClick = { viewModel.toggleWatchLater(it.id) },
                    onSaveToPlaylistClick = viewModel::openSaveToPlaylist
                )
            }

            // Playlist Detail Overlay
            selectedPlaylistId?.let { plId ->
                val videoMap = remember(allVideos) { allVideos.associateBy { it.id } }
                if (plId == "__liked__") {
                    val likedVideos = reactions
                        .filter { ReactionType.fromRaw(it.reaction) == ReactionType.LIKE }
                        .mapNotNull { videoMap[it.videoId] }
                    PlaylistDetailScreen(
                        title = "Liked Videos",
                        subtitle = "${likedVideos.size} videos",
                        videos = likedVideos,
                        canDeletePlaylist = false,
                        canRemoveVideos = false,
                        onBack = { viewModel.openPlaylistDetail(null) },
                        onVideoClick = viewModel::openVideo,
                        onRemoveVideo = {},
                        onDeletePlaylist = {}
                    )
                } else {
                    val pl = playlists.firstOrNull { it.id == plId }
                    if (pl != null) {
                        val plVideos = pl.videoIds.mapNotNull { videoMap[it] }
                        PlaylistDetailScreen(
                            title = pl.title,
                            subtitle = "${plVideos.size} videos",
                            videos = plVideos,
                            canDeletePlaylist = pl.id != "watch_later",
                            canRemoveVideos = true,
                            onBack = { viewModel.openPlaylistDetail(null) },
                            onVideoClick = viewModel::openVideo,
                            onRemoveVideo = { vidId -> viewModel.toggleVideoInPlaylist(pl, vidId) },
                            onDeletePlaylist = { viewModel.deletePlaylist(pl.id) }
                        )
                    }
                }
            }

            // Search Overlay
            if (isSearchOpen) {
                SearchScreen(
                    query = searchQuery,
                    recentSearches = recentSearches,
                    allVideos = allVideos,
                    subscriptions = subscriptions,
                    onQueryChange = viewModel::updateSearchQuery,
                    onSubmitSearch = viewModel::submitSearch,
                    onRemoveRecent = viewModel::removeRecentSearch,
                    onBack = viewModel::closeSearch,
                    onVideoClick = viewModel::openVideo,
                    onChannelClick = { ch ->
                        viewModel.closeSearch()
                        viewModel.openChannelDetail(ch)
                    },
                    onToggleSubscribe = { ch ->
                        viewModel.toggleSubscribe(
                            channelId = ch.channelId,
                            channelName = ch.name,
                            channelHandle = ch.handle,
                            avatarSeed = ch.avatarSeed,
                            subscriberLabel = ch.subscriberLabel
                        )
                    }
                )
            }

            // Expanded Watch Screen Overlay
            AnimatedVisibility(
                visible = playerMode == PlayerMode.EXPANDED && activeVideo != null,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut()
            ) {
                activeVideo?.let { vid ->
                    val sub = subscriptions.firstOrNull { it.channelId == vid.channelId }
                    val react = reactions.firstOrNull { it.videoId == vid.id }
                        ?.let { ReactionType.fromRaw(it.reaction) } ?: ReactionType.NONE
                    val watchLater = playlists.firstOrNull { it.id == "watch_later" }
                    val isInWatchLater = watchLater?.videoIds?.contains(vid.id) == true
                    val recommended = allVideos.filter { it.id != vid.id && !it.shortForm }

                    WatchScreen(
                        video = vid,
                        currentUserId = viewModel.currentUserId,
                        initialProgressSec = viewModel.getSavedProgress(vid.id),
                        isFullscreen = isFullscreen,
                        subscription = sub,
                        reaction = react,
                        isInWatchLater = isInWatchLater,
                        commentsState = activeCommentsState,
                        likedCommentIds = likedCommentIds,
                        recommendedVideos = recommended,
                        onToggleFullscreen = { viewModel.setFullscreen(!isFullscreen) },
                        onMinimize = viewModel::minimizePlayer,
                        onProgressReport = { sec -> viewModel.updatePlaybackProgress(vid, sec) },
                        onToggleSubscribe = {
                            viewModel.toggleSubscribe(
                                channelId = vid.channelId,
                                channelName = vid.channelName,
                                channelHandle = vid.channelHandle,
                                avatarSeed = vid.channelAvatarSeed,
                                subscriberLabel = vid.subscriberLabel
                            )
                        },
                        onToggleBell = {
                            sub?.let { viewModel.toggleChannelBell(it.channelId, it.notificationsEnabled) }
                        },
                        onReact = { type -> viewModel.toggleVideoReaction(vid, type) },
                        onToggleWatchLater = { viewModel.toggleWatchLater(vid.id) },
                        onSaveToPlaylist = { viewModel.openSaveToPlaylist(vid) },
                        onPostComment = { text -> viewModel.postComment(vid.id, text) },
                        onEditComment = viewModel::editComment,
                        onDeleteComment = viewModel::deleteComment,
                        onLikeComment = viewModel::toggleCommentLike,
                        onSelectRecommended = viewModel::openVideo,
                        onChannelClick = {
                            val ch = CuratedCatalog.channels.firstOrNull { it.channelId == vid.channelId }
                                ?: ChannelInfo(
                                    channelId = vid.channelId,
                                    name = vid.channelName,
                                    handle = vid.channelHandle,
                                    avatarSeed = vid.channelAvatarSeed,
                                    subscriberLabel = vid.subscriberLabel,
                                    bio = "StreamPulse Creator"
                                )
                            viewModel.openChannelDetail(ch)
                        }
                    )
                }
            }

            // Save to Playlist Modal Sheet
            saveToPlaylistTarget?.let { targetVideo ->
                SaveToPlaylistSheet(
                    video = targetVideo,
                    playlists = playlists,
                    onToggleVideoInPlaylist = { pl ->
                        viewModel.toggleVideoInPlaylist(pl, targetVideo.id)
                    },
                    onCreatePlaylist = { title, desc ->
                        viewModel.createPlaylist(title, desc, initialVideoId = targetVideo.id)
                    },
                    onDismiss = viewModel::dismissSaveToPlaylist
                )
            }

            // Creator Studio Publish Modal Sheet
            if (isCreateSheetOpen) {
                CreateVideoSheet(
                    onDismiss = viewModel::closeCreateSheet,
                    onPublish = { title, desc, cat, url, thumb, dur, isShort, vis ->
                        viewModel.publishVideo(
                            title = title,
                            description = desc,
                            category = cat,
                            videoUrl = url,
                            thumbnailKey = thumb,
                            durationSec = dur,
                            shortForm = isShort,
                            visibility = vis,
                            onComplete = {}
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun StreamPulseBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onCreateClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.navigationBarsPadding()
        ) {
            NavigationBarItem(
                selected = selectedTab == AppTab.HOME,
                onClick = { onSelectTab(AppTab.HOME) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == AppTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                        contentDescription = "Home"
                    )
                },
                label = { Text("Home", style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PulseCrimson,
                    selectedTextColor = PulseCrimson,
                    indicatorColor = PulseCrimson.copy(alpha = 0.14f)
                ),
                modifier = Modifier.testTag("nav_home")
            )

            NavigationBarItem(
                selected = selectedTab == AppTab.SHORTS,
                onClick = { onSelectTab(AppTab.SHORTS) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == AppTab.SHORTS) Icons.Rounded.Whatshot else Icons.Outlined.Whatshot,
                        contentDescription = "Shorts"
                    )
                },
                label = { Text("Shorts", style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PulseCrimson,
                    selectedTextColor = PulseCrimson,
                    indicatorColor = PulseCrimson.copy(alpha = 0.14f)
                ),
                modifier = Modifier.testTag("nav_shorts")
            )

            // Center Create Studio (+) Action
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(PulseCrimson, PulseCoral)))
                        .clickable(onClick = onCreateClick)
                        .testTag("nav_create_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create video",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            NavigationBarItem(
                selected = selectedTab == AppTab.SUBSCRIPTIONS,
                onClick = { onSelectTab(AppTab.SUBSCRIPTIONS) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == AppTab.SUBSCRIPTIONS) Icons.Rounded.Subscriptions else Icons.Outlined.Subscriptions,
                        contentDescription = "Subscriptions"
                    )
                },
                label = { Text("Subs", style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PulseCrimson,
                    selectedTextColor = PulseCrimson,
                    indicatorColor = PulseCrimson.copy(alpha = 0.14f)
                ),
                modifier = Modifier.testTag("nav_subscriptions")
            )

            NavigationBarItem(
                selected = selectedTab == AppTab.LIBRARY,
                onClick = { onSelectTab(AppTab.LIBRARY) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == AppTab.LIBRARY) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary,
                        contentDescription = "You"
                    )
                },
                label = { Text("You", style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PulseCrimson,
                    selectedTextColor = PulseCrimson,
                    indicatorColor = PulseCrimson.copy(alpha = 0.14f)
                ),
                modifier = Modifier.testTag("nav_library")
            )
        }
    }
}
