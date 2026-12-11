package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChannelInfo
import com.example.data.CommunityVideo
import com.example.data.CuratedCatalog
import com.example.data.Playlist
import com.example.data.ReactionType
import com.example.data.StreamRepository
import com.example.data.Subscription
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VideoCategory
import com.example.data.VideoComment
import com.example.data.VideoItem
import com.example.data.VideoReaction
import com.example.data.WatchHistoryEntry
import com.example.data.toVideoItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    HOME("Home"),
    SHORTS("Shorts"),
    SUBSCRIPTIONS("Subscriptions"),
    LIBRARY("You")
}

enum class PlayerMode {
    HIDDEN,
    MINI,
    EXPANDED
}

@OptIn(ExperimentalCoroutinesApi::class)
class StreamViewModel(
    private val repository: StreamRepository,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialPhotoUrl: String?
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow(VideoCategory.ALL)
    val selectedCategory: StateFlow<VideoCategory> = _selectedCategory.asStateFlow()

    private val _selectedSubscriptionChannelId = MutableStateFlow<String?>(null)
    val selectedSubscriptionChannelId: StateFlow<String?> = _selectedSubscriptionChannelId.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _recentSearches = MutableStateFlow(
        listOf("Alpine 65mm", "Modular synth", "Mechanical keyboard", "Blender VFX")
    )
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _isCreateSheetOpen = MutableStateFlow(false)
    val isCreateSheetOpen: StateFlow<Boolean> = _isCreateSheetOpen.asStateFlow()

    private val _activeVideoId = MutableStateFlow<String?>(null)
    private val _playerMode = MutableStateFlow(PlayerMode.HIDDEN)
    val playerMode: StateFlow<PlayerMode> = _playerMode.asStateFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _likedCommentIds = MutableStateFlow<Set<String>>(emptySet())
    val likedCommentIds: StateFlow<Set<String>> = _likedCommentIds.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _saveToPlaylistTarget = MutableStateFlow<VideoItem?>(null)
    val saveToPlaylistTarget: StateFlow<VideoItem?> = _saveToPlaylistTarget.asStateFlow()

    private val _selectedPlaylistId = MutableStateFlow<String?>(null)
    val selectedPlaylistId: StateFlow<String?> = _selectedPlaylistId.asStateFlow()

    private val _selectedChannelDetail = MutableStateFlow<ChannelInfo?>(null)
    val selectedChannelDetail: StateFlow<ChannelInfo?> = _selectedChannelDetail.asStateFlow()

    private val viewedSessionVideos = mutableSetOf<String>()

    private fun <T> Flow<T>.toSafeUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error ($tag)", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to sync $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toSafeUiState("profile")

    val publicCommunityVideosState: StateFlow<UiState<List<CommunityVideo>>> =
        repository.observePublicVideos().toSafeUiState("community videos")

    val userStudioVideosState: StateFlow<UiState<List<CommunityVideo>>> =
        repository.observeUserVideos(currentUserId).toSafeUiState("studio videos")

    val subscriptionsState: StateFlow<UiState<List<Subscription>>> =
        repository.observeSubscriptions(currentUserId).toSafeUiState("subscriptions")

    val reactionsState: StateFlow<UiState<List<VideoReaction>>> =
        repository.observeReactions(currentUserId).toSafeUiState("reactions")

    val watchHistoryState: StateFlow<UiState<List<WatchHistoryEntry>>> =
        repository.observeWatchHistory(currentUserId).toSafeUiState("watch history")

    val playlistsState: StateFlow<UiState<List<Playlist>>> =
        repository.observePlaylists(currentUserId).toSafeUiState("playlists")

    val allVideos: StateFlow<List<VideoItem>> = combine(
        publicCommunityVideosState,
        userStudioVideosState
    ) { pubState, ownState ->
        val pubList = (pubState as? UiState.Success)?.data.orEmpty().map { it.toVideoItem() }
        val ownList = (ownState as? UiState.Success)?.data.orEmpty().map { it.toVideoItem() }
        val mergedCommunity = (ownList + pubList).distinctBy { it.id }
        mergedCommunity + CuratedCatalog.videos
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CuratedCatalog.videos
    )

    val activeVideo: StateFlow<VideoItem?> = combine(
        _activeVideoId,
        allVideos
    ) { id, videos ->
        if (id == null) null else videos.firstOrNull { it.id == id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    val activeVideoCommentsState: StateFlow<UiState<List<VideoComment>>> =
        _activeVideoId.flatMapLatest { videoId ->
            if (videoId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeComments(videoId)
            }
        }.toSafeUiState("comments")

    val longFormFeedVideos: StateFlow<List<VideoItem>> = combine(
        allVideos,
        _selectedCategory
    ) { videos, category ->
        videos.filter { video ->
            !video.shortForm &&
                (video.visibility == "PUBLIC" || video.ownerId == currentUserId) &&
                (category == VideoCategory.ALL || video.category == category)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CuratedCatalog.videos.filter { !it.shortForm }
    )

    val shortsVideos: StateFlow<List<VideoItem>> = allVideos.map { videos ->
        videos.filter { it.shortForm && (it.visibility == "PUBLIC" || it.ownerId == currentUserId) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CuratedCatalog.videos.filter { it.shortForm }
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfileAndDefaults(
                displayName = initialDisplayName,
                avatarUrl = initialPhotoUrl
            )
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (_playerMode.value == PlayerMode.EXPANDED) {
            _playerMode.value = PlayerMode.MINI
            _isFullscreen.value = false
        }
        _selectedPlaylistId.value = null
        _selectedChannelDetail.value = null
    }

    fun selectCategory(category: VideoCategory) {
        _selectedCategory.value = category
    }

    fun selectSubscriptionChannel(channelId: String?) {
        _selectedSubscriptionChannelId.value =
            if (_selectedSubscriptionChannelId.value == channelId) null else channelId
    }

    fun openSearch() {
        _isSearchOpen.value = true
    }

    fun closeSearch() {
        _isSearchOpen.value = false
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun submitSearch(query: String) {
        val trimmed = query.trim()
        _searchQuery.value = trimmed
        if (trimmed.isNotBlank()) {
            _recentSearches.value = (listOf(trimmed) + _recentSearches.value.filterNot {
                it.equals(trimmed, ignoreCase = true)
            }).take(8)
        }
    }

    fun removeRecentSearch(term: String) {
        _recentSearches.value = _recentSearches.value.filterNot { it == term }
    }

    fun openCreateSheet() {
        _isCreateSheetOpen.value = true
    }

    fun closeCreateSheet() {
        _isCreateSheetOpen.value = false
    }

    fun openVideo(video: VideoItem) {
        _activeVideoId.value = video.id
        _playerMode.value = PlayerMode.EXPANDED
        _isSearchOpen.value = false
        _isFullscreen.value = false

        val isFirstViewThisSession = viewedSessionVideos.add(video.id)
        viewModelScope.launch {
            repository.recordWatchHistory(
                video = video,
                progressSec = getSavedProgress(video.id),
                incrementCommunityView = isFirstViewThisSession
            )
        }
    }

    fun minimizePlayer() {
        if (_activeVideoId.value != null) {
            _isFullscreen.value = false
            _playerMode.value = PlayerMode.MINI
        }
    }

    fun expandPlayer() {
        if (_activeVideoId.value != null) {
            _playerMode.value = PlayerMode.EXPANDED
        }
    }

    fun closePlayer() {
        _isFullscreen.value = false
        _playerMode.value = PlayerMode.HIDDEN
        _activeVideoId.value = null
    }

    fun setFullscreen(fullscreen: Boolean) {
        _isFullscreen.value = fullscreen
    }

    fun toggleDarkTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    fun openPlaylistDetail(playlistId: String?) {
        _selectedPlaylistId.value = playlistId
    }

    fun openChannelDetail(channel: ChannelInfo?) {
        _selectedChannelDetail.value = channel
        if (channel != null && _playerMode.value == PlayerMode.EXPANDED) {
            _playerMode.value = PlayerMode.MINI
        }
    }

    fun openSaveToPlaylist(video: VideoItem) {
        _saveToPlaylistTarget.value = video
    }

    fun dismissSaveToPlaylist() {
        _saveToPlaylistTarget.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun getSavedProgress(videoId: String): Long {
        val list = (watchHistoryState.value as? UiState.Success)?.data.orEmpty()
        return list.firstOrNull { it.videoId == videoId }?.progressSec ?: 0L
    }

    fun updatePlaybackProgress(video: VideoItem, positionSec: Long) {
        viewModelScope.launch {
            repository.recordWatchHistory(
                video = video,
                progressSec = positionSec,
                incrementCommunityView = false
            )
        }
    }

    fun toggleSubscribe(
        channelId: String,
        channelName: String,
        channelHandle: String,
        avatarSeed: String,
        subscriberLabel: String
    ) {
        val subs = (subscriptionsState.value as? UiState.Success)?.data.orEmpty()
        val currentlySubscribed = subs.any { it.channelId == channelId }
        viewModelScope.launch {
            repository.toggleSubscription(
                channelId = channelId,
                channelName = channelName,
                channelHandle = channelHandle,
                avatarSeed = avatarSeed,
                subscriberLabel = subscriberLabel,
                currentlySubscribed = currentlySubscribed
            ).onSuccess { nowSubscribed ->
                _snackbarMessage.value = if (nowSubscribed) {
                    "Subscribed to $channelName"
                } else {
                    "Unsubscribed from $channelName"
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not update subscription"
            }
        }
    }

    fun toggleChannelBell(channelId: String, currentlyEnabled: Boolean) {
        viewModelScope.launch {
            repository.toggleChannelNotifications(channelId, !currentlyEnabled)
                .onSuccess {
                    _snackbarMessage.value = if (!currentlyEnabled) {
                        "All notifications enabled"
                    } else {
                        "Notifications muted"
                    }
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Failed to update notifications"
                }
        }
    }

    fun toggleVideoReaction(video: VideoItem, target: ReactionType) {
        val reactions = (reactionsState.value as? UiState.Success)?.data.orEmpty()
        val currentRaw = reactions.firstOrNull { it.videoId == video.id }?.reaction
        val current = if (currentRaw != null) ReactionType.fromRaw(currentRaw) else ReactionType.NONE
        val next = if (current == target) ReactionType.NONE else target

        viewModelScope.launch {
            repository.setVideoReaction(video, next, current)
                .onSuccess {
                    if (next == ReactionType.LIKE) {
                        _snackbarMessage.value = "Added to Liked videos"
                    }
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Could not save reaction"
                }
        }
    }

    fun toggleVideoInPlaylist(playlist: Playlist, videoId: String) {
        val exists = playlist.videoIds.contains(videoId)
        val updated = if (exists) {
            playlist.videoIds.filterNot { it == videoId }
        } else {
            (listOf(videoId) + playlist.videoIds).distinct().take(50)
        }
        viewModelScope.launch {
            repository.updatePlaylistVideos(playlist.id, updated)
                .onSuccess {
                    _snackbarMessage.value = if (exists) {
                        "Removed from ${playlist.title}"
                    } else {
                        "Saved to ${playlist.title}"
                    }
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Could not update playlist"
                }
        }
    }

    fun toggleWatchLater(videoId: String) {
        val playlists = (playlistsState.value as? UiState.Success)?.data.orEmpty()
        val wl = playlists.firstOrNull { it.id == "watch_later" }
        if (wl != null) {
            toggleVideoInPlaylist(wl, videoId)
        } else {
            viewModelScope.launch {
                repository.ensureUserProfileAndDefaults(initialDisplayName, initialPhotoUrl)
                _snackbarMessage.value = "Setting up Watch Later..."
            }
        }
    }

    fun createPlaylist(title: String, description: String?, initialVideoId: String? = null) {
        viewModelScope.launch {
            repository.createPlaylist(title, description)
                .onSuccess { newId ->
                    if (!initialVideoId.isNullOrBlank()) {
                        repository.updatePlaylistVideos(newId, listOf(initialVideoId))
                    }
                    _snackbarMessage.value = "Playlist \"$title\" created"
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Could not create playlist"
                }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
                .onSuccess {
                    if (_selectedPlaylistId.value == playlistId) {
                        _selectedPlaylistId.value = null
                    }
                    _snackbarMessage.value = "Playlist deleted"
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Could not delete playlist"
                }
        }
    }

    fun removeWatchHistory(videoId: String) {
        viewModelScope.launch {
            repository.removeWatchHistoryItem(videoId)
                .onSuccess { _snackbarMessage.value = "Removed from watch history" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not remove item" }
        }
    }

    fun postComment(videoId: String, text: String) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val authorName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            repository.postComment(videoId, authorName, text)
                .onSuccess { _snackbarMessage.value = "Comment posted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not post comment" }
        }
    }

    fun editComment(commentId: String, newText: String) {
        viewModelScope.launch {
            repository.editComment(commentId, newText)
                .onSuccess { _snackbarMessage.value = "Comment updated" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not edit comment" }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(commentId)
                .onSuccess { _snackbarMessage.value = "Comment deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not delete comment" }
        }
    }

    fun toggleCommentLike(commentId: String) {
        val alreadyLiked = _likedCommentIds.value.contains(commentId)
        _likedCommentIds.value = if (alreadyLiked) {
            _likedCommentIds.value - commentId
        } else {
            _likedCommentIds.value + commentId
        }
        viewModelScope.launch {
            repository.likeComment(commentId, increment = !alreadyLiked)
                .onFailure {
                    // Roll back local toggle on failure
                    _likedCommentIds.value = if (alreadyLiked) {
                        _likedCommentIds.value + commentId
                    } else {
                        _likedCommentIds.value - commentId
                    }
                    _snackbarMessage.value = it.localizedMessage ?: "Could not like comment"
                }
        }
    }

    fun publishVideo(
        title: String,
        description: String,
        category: VideoCategory,
        videoUrl: String,
        thumbnailKey: String,
        durationSec: Long,
        shortForm: Boolean,
        visibility: String,
        onComplete: () -> Unit
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val channelName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        val channelHandle = profile?.handle?.ifBlank { "@creator" }
            ?: ("@" + initialDisplayName.lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "creator" })
        viewModelScope.launch {
            repository.publishVideo(
                title = title,
                description = description,
                channelName = channelName,
                channelHandle = channelHandle,
                category = category,
                videoUrl = videoUrl,
                thumbnailKey = thumbnailKey,
                durationSec = durationSec,
                shortForm = shortForm,
                visibility = visibility
            ).onSuccess {
                _snackbarMessage.value = if (shortForm) "Short published to Studio" else "Video published to Studio"
                _isCreateSheetOpen.value = false
                onComplete()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to publish video"
            }
        }
    }

    fun updateOwnVideo(
        videoId: String,
        title: String,
        description: String,
        category: VideoCategory,
        visibility: String
    ) {
        viewModelScope.launch {
            repository.updateOwnVideo(videoId, title, description, category, visibility)
                .onSuccess { _snackbarMessage.value = "Video details updated" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update video" }
        }
    }

    fun deleteOwnVideo(videoId: String) {
        viewModelScope.launch {
            if (_activeVideoId.value == videoId) {
                closePlayer()
            }
            repository.deleteOwnVideo(videoId)
                .onSuccess { _snackbarMessage.value = "Video deleted from Studio" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not delete video" }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String) {
        viewModelScope.launch {
            repository.updateUserProfile(displayName, handle, bio)
                .onSuccess { _snackbarMessage.value = "Channel profile updated" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update profile" }
        }
    }

    companion object {
        private const val TAG = "StreamVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
