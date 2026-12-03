package com.famispace.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.famispace.app.data.model.Category
import com.famispace.app.data.model.HomeShelfVideoDto
import com.famispace.app.data.model.ToddlerTvChannelLoopDto
import com.famispace.app.data.model.Video
import com.famispace.app.data.model.YouTubeSearchResult
import com.famispace.app.data.model.sortedCalmFresh
import com.famispace.app.data.repository.FamiSpaceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HomeUiState(
    val isLoading: Boolean = true,
    val isLoadingTopicVideos: Boolean = false,
    val isLoadingShelves: Boolean = false,
    val categories: List<Category> = emptyList(),
    val toddlerPlaylists: List<ToddlerTvChannelLoopDto> = emptyList(),
    val selectedCategory: String? = null,
    val videos: List<Video> = emptyList(),
    val allVideos: List<Video> = emptyList(),
    val continueWatchingVideos: List<Video> = emptyList(),
    val dailySeed: String = "",
    val watchedKeys: Set<String> = emptySet(),
    val parentApprovedVideos: List<HomeShelfVideoDto> = emptyList(),
    val trustedChannelVideos: List<HomeShelfVideoDto> = emptyList(),
    val trustedChannelsCount: Int = 0,
    val remainingMinutes: Int = 45,
    val errorMessage: String? = null
)

class HomeViewModel(
    val repository: FamiSpaceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val ageFilterFlow: StateFlow<String> = repository.getPreferences().ageFilterFlow
    val favoriteIdsFlow: StateFlow<Set<String>> = repository.favoriteIdsFlow

    init {
        loadData()
    }

    private fun defaultDailySeed(): String {
        val prefs = repository.getPreferences()
        val who = prefs.loggedInName.ifBlank { "guest" }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "$who:$today"
    }

    private fun mergeWatchedKeys(remoteKeys: Collection<String> = emptyList()): Set<String> {
        val local = repository.getPreferences().getHistoryIds()
        return (local + remoteKeys).toSet()
    }

    fun loadData() {
        viewModelScope.launch {
            val initialSeed = _uiState.value.dailySeed.ifBlank { defaultDailySeed() }
            val initialWatched = mergeWatchedKeys()
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isLoadingShelves = true,
                dailySeed = initialSeed,
                watchedKeys = initialWatched,
                errorMessage = null
            )

            // Fetch shelves (Parent-Approved & Trusted @YouTube RSS) without blocking curated Home render
            launch {
                val shelvesRes = repository.getKidHomeShelves()
                val shelves = shelvesRes.getOrNull()
                if (shelves != null) {
                    val cur = _uiState.value
                    val resolvedSeed = shelves.dailySeed.ifBlank { cur.dailySeed.ifBlank { defaultDailySeed() } }
                    val mergedWatched = mergeWatchedKeys(shelves.watchedKeys)
                    val sortedTrusted = shelves.trustedChannelVideos.sortedBy {
                        if (it.youtubeVideoId in mergedWatched) 1 else 0
                    }
                    _uiState.value = cur.copy(
                        isLoadingShelves = false,
                        dailySeed = resolvedSeed,
                        watchedKeys = mergedWatched,
                        parentApprovedVideos = shelves.parentApproved,
                        trustedChannelVideos = sortedTrusted,
                        trustedChannelsCount = shelves.trustedChannelsCount,
                        allVideos = cur.allVideos.sortedCalmFresh(resolvedSeed, mergedWatched),
                        videos = cur.videos.sortedCalmFresh(resolvedSeed, mergedWatched)
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoadingShelves = false)
                }
            }

            val remaining = repository.getPreferences().getRemainingMinutes()
            val ageFilter = repository.getPreferences().selectedAgeFilter
            val isToddlerProfile = ageFilter == "TODDLER"
            val toddlerPlaylists = if (isToddlerProfile) {
                repository.getToddlerTv().getOrNull()?.channels.orEmpty()
            } else {
                emptyList()
            }
            val categoriesResult = repository.getCategories()
            val categories = categoriesResult.getOrDefault(emptyList())
                .filter { it.name != "All Videos" }
            val allVideosResult = repository.getVideos(ageRating = ageFilter)
            val curState = _uiState.value
            val activeSeed = curState.dailySeed.ifBlank { defaultDailySeed() }
            val activeWatched = mergeWatchedKeys(curState.watchedKeys)
            val allVideos = allVideosResult.getOrDefault(emptyList()).sortedCalmFresh(activeSeed, activeWatched)
            val localHist = repository.getHistoryVideos().getOrDefault(emptyList())
            val continueWatching = localHist.take(8)

            if (categoriesResult.isSuccess || categories.isNotEmpty() || allVideos.isNotEmpty() || isToddlerProfile) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    categories = categories,
                    toddlerPlaylists = toddlerPlaylists,
                    allVideos = allVideos,
                    continueWatchingVideos = continueWatching,
                    watchedKeys = activeWatched,
                    dailySeed = activeSeed,
                    remainingMinutes = remaining,
                    errorMessage = null
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    categories = emptyList(),
                    allVideos = emptyList(),
                    remainingMinutes = remaining,
                    errorMessage = categoriesResult.exceptionOrNull()?.localizedMessage
                        ?: "Failed to connect to FamiSpace server"
                )
            }
        }
    }

    fun selectCategory(categoryName: String?) {
        val newSelection = if (categoryName == null || _uiState.value.selectedCategory == categoryName) null else categoryName
        if (newSelection == null) {
            _uiState.value = _uiState.value.copy(
                selectedCategory = null,
                videos = emptyList(),
                isLoadingTopicVideos = false
            )
            return
        }
        _uiState.value = _uiState.value.copy(selectedCategory = newSelection, isLoadingTopicVideos = true)
        loadVideosForCurrentSelection()
    }

    private fun loadVideosForCurrentSelection() {
        viewModelScope.launch {
            val selectedCat = _uiState.value.selectedCategory ?: return@launch
            val ageFilter = repository.getPreferences().selectedAgeFilter
            val result = repository.getVideos(
                category = selectedCat,
                ageRating = ageFilter
            )
            val cur = _uiState.value
            val seed = cur.dailySeed.ifBlank { defaultDailySeed() }
            val watched = mergeWatchedKeys(cur.watchedKeys)
            _uiState.value = cur.copy(
                isLoadingTopicVideos = false,
                watchedKeys = watched,
                videos = result.getOrDefault(emptyList()).sortedCalmFresh(seed, watched)
            )
        }
    }

    fun updateRemainingTime() {
        val cur = _uiState.value
        val seed = cur.dailySeed.ifBlank { defaultDailySeed() }
        val mergedWatched = mergeWatchedKeys(cur.watchedKeys)
        _uiState.value = cur.copy(
            remainingMinutes = repository.getPreferences().getRemainingMinutes(),
            watchedKeys = mergedWatched,
            allVideos = cur.allVideos.sortedCalmFresh(seed, mergedWatched),
            videos = cur.videos.sortedCalmFresh(seed, mergedWatched)
        )
        if (cur.selectedCategory != null) {
            loadVideosForCurrentSelection()
        }
    }

    fun openShelfVideo(
        item: HomeShelfVideoDto,
        onNavigateToVideo: (String) -> Unit,
        onBlockedMessage: (String) -> Unit
    ) {
        if (!item.curatedVideoId.isNullOrBlank()) {
            onNavigateToVideo(item.curatedVideoId)
            return
        }
        viewModelScope.launch {
            val watchRes = repository.requestOrWatchYouTube(
                YouTubeSearchResult(
                    youtubeVideoId = item.youtubeVideoId,
                    title = item.title,
                    channelTitle = item.channelTitle,
                    thumbnailUrl = item.thumbnailUrl,
                    sourceUrl = "https://www.youtube.com/watch?v=${item.youtubeVideoId}",
                    approvalStatus = "APPROVED",
                    inHistory = true
                )
            )
            val data = watchRes.getOrNull()
            if (data != null && data.allowed) {
                val updatedWatched = _uiState.value.watchedKeys + item.youtubeVideoId
                _uiState.value = _uiState.value.copy(watchedKeys = updatedWatched)
                onNavigateToVideo("yt:${item.youtubeVideoId}")
            } else if (
                watchRes.isFailure &&
                (item.badgeLabel == "Shared by Parent" || item.badgeLabel == "Approved Request")
            ) {
                val updatedWatched = _uiState.value.watchedKeys + item.youtubeVideoId
                _uiState.value = _uiState.value.copy(watchedKeys = updatedWatched)
                onNavigateToVideo("yt:${item.youtubeVideoId}")
            } else {
                onBlockedMessage(
                    data?.message ?: watchRes.exceptionOrNull()?.localizedMessage ?: "Unable to open video right now."
                )
            }
        }
    }

    fun verifyParentPin(pin: String): Boolean {
        return repository.getPreferences().verifyPin(pin)
    }
}
