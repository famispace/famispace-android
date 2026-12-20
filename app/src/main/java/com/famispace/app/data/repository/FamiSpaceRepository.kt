package com.famispace.app.data.repository

import android.net.Uri
import com.google.gson.Gson
import com.famispace.app.data.local.ParentalPreferences
import com.famispace.app.data.model.*
import com.famispace.app.data.remote.FamiSpaceApiService
import com.famispace.app.data.remote.NetworkModule
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class FamiSpaceRepository(
    private val preferences: ParentalPreferences
) {
    private val _oauthCallbackFlow = MutableSharedFlow<Uri>(replay = 1, extraBufferCapacity = 4)
    val oauthCallbackFlow: SharedFlow<Uri> = _oauthCallbackFlow.asSharedFlow()

    private val _sharedTextFlow = MutableStateFlow<String?>(null)
    val sharedTextFlow: StateFlow<String?> = _sharedTextFlow.asStateFlow()

    init {
        if (preferences.authToken.isNotBlank()) {
            NetworkModule.updateAuthToken(preferences.authToken)
        }
    }

    fun emitSharedText(text: String) {
        val clean = text.trim()
        if (clean.isNotBlank()) {
            _sharedTextFlow.value = clean
        }
    }

    fun clearSharedText() {
        _sharedTextFlow.value = null
    }

    fun emitOAuthCallback(uri: Uri) {
        _oauthCallbackFlow.tryEmit(uri)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun clearOAuthCallback() {
        _oauthCallbackFlow.resetReplayCache()
    }

    fun getGoogleMobileOAuthStartUrl(): String {
        val base = preferences.backendUrl.trimEnd('/')
        return "$base/auth/google/mobile/start"
    }

    suspend fun completeGoogleOAuth(token: String): Result<AuthUser> {
        return try {
            NetworkModule.updateAuthToken(token)
            val response = api.getAuthMe()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.user != null) {
                preferences.authToken = token
                preferences.loggedInEmail = body.user.email
                preferences.loggedInName = body.user.name
                preferences.loggedInRole = body.user.role
                preferences.loggedInAvatarUrl = body.user.avatarUrl ?: ""
                if (!body.user.ageRating.isNullOrBlank()) {
                    preferences.selectedAgeFilter = body.user.ageRating
                }
                Result.success(body.user)
            } else {
                NetworkModule.updateAuthToken("")
                Result.failure(Exception("Google sign-in failed to load account."))
            }
        } catch (e: Exception) {
            NetworkModule.updateAuthToken("")
            Result.failure(e)
        }
    }

    private val api: FamiSpaceApiService
        get() = NetworkModule.getApiService(preferences.backendUrl)

    fun isLoggedIn(): Boolean = preferences.authToken.isNotBlank()

    fun isParentMode(): Boolean = isLoggedIn() && preferences.isParentAccount()

    suspend fun loginChild(email: String, password: String): Result<AuthUser> =
        loginWithType(email, password, "CHILD")

    suspend fun loginParent(email: String, password: String): Result<AuthUser> =
        loginWithType(email, password, "PARENT")

    suspend fun registerParent(
        name: String,
        email: String,
        password: String,
        referralCode: String? = null
    ): Result<String> {
        return try {
            val response = api.register(
                RegisterParentRequest(
                    name = name.trim(),
                    email = email.trim().lowercase(),
                    password = password,
                    referralCode = referralCode?.trim()?.ifBlank { null }
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                val msg = body?.message ?: "Registration successful! Please verify your email before logging in."
                Result.success(msg)
            } else {
                val errBody = response.errorBody()?.string()
                val errMsg = try {
                    Gson().fromJson(errBody, GenericAuthResponse::class.java)?.message
                } catch (_: Exception) {
                    null
                }
                Result.failure(Exception(errMsg ?: "Registration failed. Please check your details."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun loginWithType(
        email: String,
        password: String,
        loginType: String
    ): Result<AuthUser> {
        return try {
            val response = api.login(
                LoginRequest(
                    email = email.trim().lowercase(),
                    password = password,
                    loginType = loginType
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.success && !body.token.isNullOrBlank() && body.user != null) {
                    preferences.authToken = body.token
                    preferences.loggedInEmail = body.user.email
                    preferences.loggedInName = body.user.name
                    preferences.loggedInRole = body.user.role
                    preferences.loggedInAvatarUrl = body.user.avatarUrl ?: ""
                    if (!body.user.ageRating.isNullOrBlank()) {
                        preferences.selectedAgeFilter = body.user.ageRating
                    }
                    NetworkModule.updateAuthToken(body.token)
                    Result.success(body.user)
                } else {
                    Result.failure(Exception(body?.message ?: "Login failed"))
                }
            } else {
                val errBody = response.errorBody()?.string()
                val errMsg = try {
                    Gson().fromJson(errBody, LoginResponse::class.java)?.message
                } catch (_: Exception) {
                    null
                }
                val fallback = if (loginType == "PARENT") {
                    "Invalid parent email or password."
                } else {
                    "This email/Gmail is not registered as a child account by a parent/guardian."
                }
                Result.failure(Exception(errMsg ?: fallback))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        clearOAuthCallback()
        preferences.clearAuthSession()
        NetworkModule.updateAuthToken("")
    }

    suspend fun getVideos(
        category: String? = null,
        channelId: String? = null,
        ageRating: String? = null,
        search: String? = null,
        featured: Boolean? = null
    ): Result<List<Video>> {
        return try {
            if (isLoggedIn() && category == null && channelId == null && search == null && featured == null) {
                val feedRes = api.getKidsFeed()
                if (feedRes.success && feedRes.data != null) {
                    feedRes.data.parentalSettings?.let { applyRemoteParentalSettings(it) }
                    return Result.success(feedRes.data.videos)
                }
            }
            val filterAge = if (ageRating == "ALL" || ageRating == null) null else ageRating
            val res = api.getVideos(
                category = category,
                channelId = channelId,
                ageRating = filterAge,
                search = search,
                featured = featured
            )
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load videos"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getVideoDetail(id: String): Result<VideoDetailResponse> {
        return try {
            val res = api.getVideoDetail(id)
            if (res.success && res.data != null) {
                // record to watch history
                preferences.addToHistory(id)
                if (isLoggedIn() && !isParentMode()) {
                    try {
                        val detail = res.data
                        api.recordKidHistory(
                            KidHistoryPostRequest(
                                itemKey = id,
                                youtubeVideoId = detail.youtubeVideoId,
                                videoId = id,
                                title = detail.title,
                                channelTitle = detail.channelTitle,
                                thumbnailUrl = detail.thumbnailUrl,
                                sourceType = detail.sourceType.name,
                                sourceUrl = detail.sourceUrl
                            )
                        )
                    } catch (_: Exception) {
                        // Best-effort sync for cross-device watched tracking and weekly insights
                    }
                }
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Video not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCategories(): Result<List<Category>> {
        return try {
            val res = api.getCategories()
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load categories"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getChannels(): Result<List<Channel>> {
        val ageFilter = preferences.selectedAgeFilter.takeIf { it != "ALL" && it.isNotBlank() }
        return try {
            if (isLoggedIn()) {
                val feedRes = api.getKidsFeed(ageRating = ageFilter)
                if (feedRes.success && feedRes.data != null) {
                    feedRes.data.parentalSettings?.let { applyRemoteParentalSettings(it) }
                    val effectiveFilter = preferences.selectedAgeFilter.takeIf { it != "ALL" && it.isNotBlank() }
                    val filtered = if (effectiveFilter == null) {
                        feedRes.data.channels
                    } else {
                        feedRes.data.channels.filter {
                            it.ageRating.equals(effectiveFilter, ignoreCase = true) ||
                                it.ageRating.equals("ALL", ignoreCase = true)
                        }
                    }
                    return Result.success(filtered)
                }
            }
            val res = api.getChannels(ageRating = ageFilter)
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load channels"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getChannelDetail(id: String): Result<ChannelDetailResponse> {
        val ageFilter = preferences.selectedAgeFilter.takeIf { it != "ALL" && it.isNotBlank() }
        return try {
            val res = api.getChannelDetail(id, ageRating = ageFilter)
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Channel not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getLiveChannelState(id: String): Result<LiveChannelState> {
        return try {
            val res = api.getLiveChannelState(id)
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Live channel unavailable"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPlaylists(): Result<List<Playlist>> {
        return try {
            val res = api.getPlaylists()
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load playlists"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAppConfig(): Result<AppConfig> {
        return try {
            val res = api.getAppConfig()
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load config"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getFavoriteVideos(): Result<List<Video>> {
        val favIds = preferences.getFavoriteIds()
        if (favIds.isEmpty()) return Result.success(emptyList())

        return try {
            val allRes = api.getVideos()
            if (allRes.success && allRes.data != null) {
                val favList = allRes.data.filter { favIds.contains(it.id) }
                Result.success(favList)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getHistoryVideos(): Result<List<Video>> {
        val histIds = preferences.getHistoryIds()
        if (histIds.isEmpty()) return Result.success(emptyList())

        return try {
            val allRes = api.getVideos()
            if (allRes.success && allRes.data != null) {
                val idMap = allRes.data.associateBy { it.id }
                val ordered = histIds.mapNotNull { idMap[it] }
                Result.success(ordered)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    val favoriteIdsFlow: StateFlow<Set<String>> get() = preferences.favoriteIdsFlow

    fun isFavorite(videoId: String): Boolean = preferences.isFavorite(videoId)

    fun toggleFavorite(videoId: String): Boolean {
        return preferences.toggleFavorite(videoId)
    }

    private fun applyRemoteParentalSettings(remote: ParentalSettingsDto) {
        if (remote.parentPin.length == 4 && remote.parentPin.all { it.isDigit() }) {
            preferences.parentPin = remote.parentPin
        }
        preferences.dailyLimitMinutes = remote.dailyLimitMinutes.coerceIn(5, 480)
        if (remote.ageRating.isNotBlank()) {
            preferences.selectedAgeFilter = remote.ageRating
        }
        preferences.contentLanguage = remote.contentLanguage
        preferences.cultureMode = remote.cultureMode
        preferences.toddlerLoopMinutes = remote.toddlerLoopMinutes
        preferences.toddlerCooldownMinutes = remote.toddlerCooldownMinutes
        preferences.toddlerSubStage = remote.toddlerSubStage
        if (remote.toddlerEnabledTopics.isNotEmpty()) {
            preferences.toddlerEnabledTopics = remote.toddlerEnabledTopics
        }
        preferences.toddlerHiddenVideoIds = remote.toddlerHiddenVideoIds
        if (!remote.toddlerCooldownUntil.isNullOrBlank()) {
            try {
                val parsed = java.time.Instant.parse(remote.toddlerCooldownUntil).toEpochMilli()
                if (parsed > System.currentTimeMillis()) {
                    preferences.toddlerCooldownUntilMs = parsed
                }
            } catch (_: Exception) {}
        }
    }

    suspend fun getToddlerTv(childId: String? = null): Result<ToddlerTvDataDto> {
        return try {
            val res = api.getToddlerTv(childId)
            if (res.success && res.data != null) {
                val s = res.data.settings
                preferences.contentLanguage = s.contentLanguage
                preferences.cultureMode = s.cultureMode
                preferences.toddlerLoopMinutes = s.toddlerLoopMinutes
                preferences.toddlerCooldownMinutes = s.toddlerCooldownMinutes
                preferences.toddlerSubStage = s.toddlerSubStage
                if (s.toddlerEnabledTopics.isNotEmpty()) {
                    preferences.toddlerEnabledTopics = s.toddlerEnabledTopics
                }
                preferences.toddlerHiddenVideoIds = s.toddlerHiddenVideoIds
                if (!res.data.cooldownUntil.isNullOrBlank()) {
                    try {
                        val parsed = java.time.Instant.parse(res.data.cooldownUntil).toEpochMilli()
                        preferences.toddlerCooldownUntilMs = parsed
                    } catch (_: Exception) {}
                }
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load Toddler TV"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun startRemoteToddlerCooldown(): Result<Boolean> {
        preferences.startToddlerCooldown()
        if (!isLoggedIn()) return Result.success(true)
        return try {
            val res = api.updateToddlerCooldown(ToddlerCooldownRequest(action = "START"))
            Result.success(res.isSuccessful)
        } catch (_: Exception) {
            Result.success(true)
        }
    }

    suspend fun wakeToddlerTvWithPin(pin: String): Result<Boolean> {
        if (!isLoggedIn()) {
            return if (preferences.verifyPin(pin)) {
                preferences.wakeToddlerTv()
                Result.success(true)
            } else {
                Result.failure(Exception("Incorrect Parent PIN"))
            }
        }
        return try {
            val res = api.updateToddlerCooldown(ToddlerCooldownRequest(action = "WAKE", pin = pin))
            if (res.isSuccessful) {
                preferences.wakeToddlerTv()
                Result.success(true)
            } else {
                Result.failure(Exception("Incorrect Parent PIN"))
            }
        } catch (e: Exception) {
            if (preferences.verifyPin(pin)) {
                preferences.wakeToddlerTv()
                Result.success(true)
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun wakeChildToddlerTv(childId: String): Result<Boolean> {
        return try {
            val res = api.wakeChildToddlerTv(childId)
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to wake Toddler TV"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getPreferences(): ParentalPreferences = preferences

    // ==========================================
    // KID SAVED CHANNELS
    // ==========================================

    suspend fun getKidSavedChannels(): Result<List<Channel>> {
        if (!isLoggedIn()) return Result.success(emptyList())
        return try {
            val res = api.getKidSavedChannels()
            if (res.success && res.data != null) Result.success(res.data)
            else Result.failure(Exception(res.message ?: "Failed to load saved channels"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addKidSavedChannel(channelId: String): Result<Boolean> {
        return try {
            val res = api.addKidSavedChannel(channelId)
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to add channel"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeKidSavedChannel(channelId: String): Result<Boolean> {
        return try {
            val res = api.removeKidSavedChannel(channelId)
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to remove channel"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // KID YOUTUBE SEARCH, HISTORY & PLAYLISTS
    // ==========================================

    suspend fun searchYouTube(query: String): Result<YouTubeSearchData> {
        return try {
            val locale = java.util.Locale.getDefault()
            val region = locale.country.takeIf { it.length == 2 }
            val lang = locale.language.takeIf { it.length == 2 }
            val response = api.searchYouTube(
                query = query,
                region = region,
                lang = lang
            )
            if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                val errBody = response.errorBody()?.string()
                val msg = try {
                    Gson().fromJson(errBody, ApiResponse::class.java)?.message
                } catch (_: Exception) {
                    null
                }
                Result.failure(Exception(msg ?: response.body()?.message ?: "YouTube search unavailable"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getKidYouTubeSubscriptions(): Result<List<YouTubeChannelSearchResult>> {
        if (!isLoggedIn()) return Result.success(emptyList())
        return try {
            val res = api.getKidYouTubeSubscriptions()
            if (res.success && res.data != null) Result.success(res.data)
            else Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun subscribeKidYouTubeChannel(ch: YouTubeChannelSearchResult): Result<YouTubeChannelSearchResult> {
        return try {
            val res = api.subscribeKidYouTubeChannel(
                SubscribeYouTubeChannelRequest(
                    handle = ch.handle,
                    channelId = ch.channelId,
                    title = ch.title,
                    avatarUrl = ch.avatarUrl
                )
            )
            if (res.success && res.data != null) Result.success(res.data)
            else Result.failure(Exception(res.message ?: "Failed to subscribe"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun unsubscribeKidYouTubeChannel(handle: String): Result<Boolean> {
        return try {
            val res = api.unsubscribeKidYouTubeChannel(handle)
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to unsubscribe"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getKidYouTubeChannelVideos(handle: String): Result<YouTubeChannelDetailData> {
        return try {
            val res = api.getKidYouTubeChannelVideos(handle)
            if (res.success && res.data != null) Result.success(res.data)
            else Result.failure(Exception(res.message ?: "Failed to load channel videos"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getKidYouTubePlaylistVideos(
        playlistId: String,
        handle: String? = null
    ): Result<YouTubePlaylistDetailData> {
        return try {
            val res = api.getKidYouTubePlaylistVideos(playlistId, handle)
            if (res.success && res.data != null) Result.success(res.data)
            else Result.failure(Exception(res.message ?: "Failed to load playlist videos"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun requestOrWatchYouTube(item: YouTubeSearchResult): Result<YouTubeWatchData> {
        return try {
            val response = api.requestOrWatchYouTube(
                YouTubeWatchRequest(
                    youtubeVideoId = item.youtubeVideoId,
                    title = item.title,
                    channelTitle = item.channelTitle,
                    thumbnailUrl = item.thumbnailUrl
                )
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                val errBody = response.errorBody()?.string()
                val msg = try {
                    Gson().fromJson(errBody, ApiResponse::class.java)?.message
                } catch (_: Exception) {
                    null
                }
                Result.failure(Exception(msg ?: body?.message ?: "Cannot play video"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getKidHistory(): Result<List<KidHistoryItem>> {
        if (!isLoggedIn()) return Result.success(emptyList())
        return try {
            val res = api.getKidHistory()
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getKidHomeShelves(childId: String? = null): Result<HomeShelvesDataDto> {
        if (!isLoggedIn()) return Result.success(HomeShelvesDataDto())
        return try {
            val res = api.getKidHomeShelves(childId)
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load home shelves"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getKidPlaylists(): Result<List<KidPlaylist>> {
        val localList = preferences.getKidPlaylists()
        if (!isLoggedIn()) return Result.success(localList)
        return try {
            val res = api.getKidPlaylists()
            if (res.success && res.data != null) {
                preferences.saveKidPlaylists(res.data)
                Result.success(res.data)
            } else {
                Result.success(localList)
            }
        } catch (e: Exception) {
            Result.success(localList)
        }
    }

    suspend fun createKidPlaylist(title: String): Result<KidPlaylist> {
        val trimmed = title.trim()
        if (!isLoggedIn()) {
            val local = preferences.createKidPlaylist(trimmed)
            return Result.success(local)
        }
        return try {
            val res = api.createKidPlaylist(CreateKidPlaylistRequest(title = trimmed))
            if (res.success && res.data != null) {
                // Update local storage
                val current = preferences.getKidPlaylists().filter { it.id != res.data.id }.toMutableList()
                current.add(0, res.data)
                preferences.saveKidPlaylists(current)
                Result.success(res.data)
            } else {
                val local = preferences.createKidPlaylist(trimmed)
                Result.success(local)
            }
        } catch (e: Exception) {
            val local = preferences.createKidPlaylist(trimmed)
            Result.success(local)
        }
    }

    suspend fun addKidPlaylistItem(playlistId: String, item: AddKidPlaylistItemRequest): Result<KidPlaylist> {
        val localUpdated = preferences.addKidPlaylistItem(playlistId, item)
        if (!isLoggedIn()) {
            return if (localUpdated != null) Result.success(localUpdated)
            else Result.failure(Exception("Playlist not found"))
        }
        return try {
            val res = api.addKidPlaylistItem(playlistId, item)
            if (res.success && res.data != null) {
                val current = preferences.getKidPlaylists().map { if (it.id == res.data.id) res.data else it }
                preferences.saveKidPlaylists(current)
                Result.success(res.data)
            } else if (localUpdated != null) {
                Result.success(localUpdated)
            } else {
                Result.failure(Exception(res.message ?: "Failed to add video to playlist"))
            }
        } catch (e: Exception) {
            if (localUpdated != null) Result.success(localUpdated)
            else Result.failure(e)
        }
    }

    suspend fun deleteKidPlaylist(playlistId: String): Result<Boolean> {
        val localDeleted = preferences.deleteKidPlaylist(playlistId)
        if (!isLoggedIn()) return Result.success(localDeleted)
        return try {
            val res = api.deleteKidPlaylist(playlistId)
            if (res.success) Result.success(true) else Result.success(localDeleted)
        } catch (e: Exception) {
            Result.success(localDeleted)
        }
    }

    suspend fun removeKidPlaylistItem(playlistId: String, itemKey: String): Result<KidPlaylist> {
        val localUpdated = preferences.removeKidPlaylistItem(playlistId, itemKey)
        if (!isLoggedIn()) {
            return if (localUpdated != null) Result.success(localUpdated)
            else Result.failure(Exception("Playlist not found"))
        }
        return try {
            val res = api.removeKidPlaylistItem(playlistId, itemKey)
            if (res.success && res.data != null) {
                val current = preferences.getKidPlaylists().map { if (it.id == res.data.id) res.data else it }
                preferences.saveKidPlaylists(current)
                Result.success(res.data)
            } else if (localUpdated != null) {
                Result.success(localUpdated)
            } else {
                Result.failure(Exception(res.message ?: "Failed to remove item"))
            }
        } catch (e: Exception) {
            if (localUpdated != null) Result.success(localUpdated)
            else Result.failure(e)
        }
    }

    // ==========================================
    // PARENT MODE
    // ==========================================

    suspend fun getParentGlobalControls(): Result<GlobalParentalControlsDto> {
        return try {
            val res = api.getParentGlobalControls()
            if (res.success && res.data != null) {
                if (res.data.parentPin.length == 4 && res.data.parentPin.all { it.isDigit() }) {
                    preferences.parentPin = res.data.parentPin
                }
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load global controls"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getChildActivityHistory(childId: String): Result<KidActivityHistoryData> {
        return try {
            val res = api.getChildActivityHistory(childId)
            if (res.success && res.data != null) Result.success(res.data)
            else Result.failure(Exception(res.message ?: "Failed to load activity history"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearChildSearchHistory(childId: String): Result<Boolean> {
        return try {
            val res = api.clearChildSearchHistory(childId)
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to clear search history"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearChildWatchHistory(childId: String): Result<Boolean> {
        return try {
            val res = api.clearChildWatchHistory(childId)
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to clear watch history"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateChildYouTubeSubscriptionTrust(
        childId: String,
        handle: String,
        trustLevel: String
    ): Result<YouTubeChannelSearchResult> {
        return try {
            val res = api.updateChildYouTubeSubscriptionTrust(
                childId = childId,
                handle = handle,
                body = UpdateYouTubeSubscriptionTrustRequest(trustLevel)
            )
            if (res.success && res.data != null) Result.success(res.data)
            else Result.failure(Exception(res.message ?: "Failed to update channel trust"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteChildYouTubeSubscription(
        childId: String,
        handle: String
    ): Result<Boolean> {
        return try {
            val res = api.deleteChildYouTubeSubscription(childId, handle)
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to remove subscription"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateParentGlobalControls(
        controls: GlobalParentalControlsDto
    ): Result<GlobalParentalControlsDto> {
        return try {
            val response = api.updateParentGlobalControls(controls)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                if (body.data.parentPin.length == 4 && body.data.parentPin.all { it.isDigit() }) {
                    preferences.parentPin = body.data.parentPin
                }
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to update global controls"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateParentPin(newPin: String): Result<String> {
        val clean = newPin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) {
            return Result.failure(Exception("PIN must be 4 digits"))
        }
        preferences.parentPin = clean
        val authHeader = resolveParentAuthHeader(true)
        if (!preferences.isParentAccount() && authHeader == null) {
            return Result.success(clean)
        }
        return try {
            val currentRes = api.getParentGlobalControls(authHeader)
            val base = currentRes.data ?: GlobalParentalControlsDto()
            val updated = base.copy(parentPin = clean)
            val response = api.updateParentGlobalControls(updated, authHeader)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                preferences.parentPin = body.data.parentPin
                Result.success(body.data.parentPin)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to save PIN to server"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateParentChildOverrides(
        childId: String,
        overrides: Map<String, Any?>
    ): Result<ParentChildDto> {
        return try {
            val response = api.updateParentChild(childId, UpdateChildControlsRequest(overrides))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to update child override"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateChildAvatar(childId: String, avatarUrl: String?): Result<ParentChildDto> {
        return try {
            val response = api.updateParentChildAvatar(childId, UpdateChildAvatarRequest(avatarUrl))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to update child avatar"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveParentAuthHeader(useBackupParentAuth: Boolean): String? {
        if (!preferences.isParentAccount() && useBackupParentAuth && preferences.hasParentBackupSession()) {
            return "Bearer ${preferences.parentBackupToken}"
        }
        return null
    }

    suspend fun getParentChildren(useBackupParentAuth: Boolean = false): Result<List<ParentChildDto>> {
        return try {
            val res = api.getParentChildren(resolveParentAuthHeader(useBackupParentAuth))
            if (res.success && res.data != null) {
                preferences.saveCachedChildren(res.data)
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load child accounts"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun previewSharedYouTube(sharedText: String): Result<YouTubeSharePreviewDto> {
        return try {
            val response = api.previewYouTubeShare(
                body = YouTubeSharePreviewRequest(sharedText.trim()),
                authHeader = resolveParentAuthHeader(true)
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                val errBody = response.errorBody()?.string()
                val errMsg = try {
                    Gson().fromJson(errBody, ApiResponse::class.java)?.message
                } catch (_: Exception) {
                    null
                }
                Result.failure(Exception(errMsg ?: body?.message ?: "Could not preview YouTube link"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun quickApproveSharedYouTube(
        sharedText: String,
        childIds: List<String>,
        trustLevel: String = "TRUSTED"
    ): Result<QuickApproveYouTubeResultDto> {
        return try {
            val response = api.quickApproveYouTube(
                body = QuickApproveYouTubeRequest(
                    sharedText = sharedText.trim(),
                    childIds = childIds,
                    trustLevel = trustLevel
                ),
                authHeader = resolveParentAuthHeader(true)
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                val errBody = response.errorBody()?.string()
                val errMsg = try {
                    Gson().fromJson(errBody, ApiResponse::class.java)?.message
                } catch (_: Exception) {
                    null
                }
                Result.failure(Exception(errMsg ?: body?.message ?: "Failed to approve YouTube link"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getParentWeeklyInsights(): Result<WeeklyInsightsDataDto> {
        return try {
            val response = api.getParentWeeklyInsights()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to load weekly insights"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun switchToChildProfile(childId: String): Result<ParentChildDto> {
        val currentToken = preferences.authToken
        val currentEmail = preferences.loggedInEmail
        val currentName = preferences.loggedInName
        val parentToken = if (preferences.isParentAccount()) {
            currentToken
        } else if (preferences.hasParentBackupSession()) {
            preferences.parentBackupToken
        } else {
            return Result.failure(Exception("Parent session required to switch profiles."))
        }

        return try {
            if (!preferences.isParentAccount()) {
                NetworkModule.updateAuthToken(parentToken)
            }
            val response = api.switchChildSession(childId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && !body.token.isNullOrBlank() && body.user != null) {
                if (preferences.isParentAccount()) {
                    preferences.parentBackupToken = currentToken
                    preferences.parentBackupEmail = currentEmail
                    preferences.parentBackupName = currentName
                }
                preferences.authToken = body.token
                preferences.loggedInEmail = body.user.email
                preferences.loggedInName = body.user.name
                preferences.loggedInRole = "CHILD"
                preferences.applyChildProfilePrefs(body.user)
                NetworkModule.updateAuthToken(body.token)
                Result.success(body.user)
            } else {
                NetworkModule.updateAuthToken(currentToken)
                Result.failure(Exception(body?.message ?: "Unable to switch to child profile"))
            }
        } catch (e: Exception) {
            NetworkModule.updateAuthToken(currentToken)
            Result.failure(e)
        }
    }

    fun restoreParentSession(): Boolean {
        if (!preferences.hasParentBackupSession()) return false
        val backupToken = preferences.parentBackupToken
        val backupEmail = preferences.parentBackupEmail
        val backupName = preferences.parentBackupName
        preferences.authToken = backupToken
        preferences.loggedInEmail = backupEmail
        preferences.loggedInName = backupName
        preferences.loggedInRole = "PARENT"
        preferences.parentBackupToken = ""
        preferences.parentBackupEmail = ""
        preferences.parentBackupName = ""
        NetworkModule.updateAuthToken(backupToken)
        return true
    }

    suspend fun generateChildPairCode(childId: String): Result<PairCodeDto> {
        return try {
            val response = api.generateChildPairCode(childId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Unable to generate pairing code"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pairChildDevice(code: String): Result<ParentChildDto> {
        val cleanCode = code.filter(Char::isDigit)
        if (cleanCode.length != 6) {
            return Result.failure(Exception("Please enter the 6-digit pairing code."))
        }
        return try {
            val response = api.pairChildDevice(PairDeviceRequest(cleanCode))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && !body.token.isNullOrBlank() && body.user != null) {
                preferences.parentBackupToken = ""
                preferences.parentBackupEmail = ""
                preferences.parentBackupName = ""
                preferences.authToken = body.token
                preferences.loggedInEmail = body.user.email
                preferences.loggedInName = body.user.name
                preferences.loggedInRole = "CHILD"
                preferences.applyChildProfilePrefs(body.user)
                NetworkModule.updateAuthToken(body.token)
                Result.success(body.user)
            } else {
                val errBody = response.errorBody()?.string()
                val errMsg = try {
                    Gson().fromJson(errBody, SwitchSessionResponse::class.java)?.message
                } catch (_: Exception) {
                    null
                }
                Result.failure(Exception(errMsg ?: body?.message ?: "Invalid or expired pairing code."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerParentChild(
        email: String? = null,
        name: String,
        password: String? = null,
        ageRating: String,
        birthday: String? = null,
        gender: String? = null,
        religion: String? = null,
        contentLanguage: String? = null,
        curatedPlaylistIds: List<String> = emptyList(),
        curatedChannelIds: List<String> = emptyList()
    ): Result<ParentChildDto> {
        return try {
            val cleanEmail = email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            val cleanPassword = password?.takeIf { it.isNotBlank() }
            val response = api.registerParentChild(
                RegisterChildRequest(
                    email = cleanEmail,
                    name = name.trim(),
                    password = cleanPassword,
                    birthday = birthday?.trim()?.takeIf { it.isNotEmpty() },
                    gender = gender?.trim()?.takeIf { it.isNotEmpty() },
                    ageRating = ageRating,
                    religion = religion?.trim()?.takeIf { it.isNotEmpty() && it != "NONE" },
                    contentLanguage = contentLanguage?.trim()?.lowercase()?.takeIf { it.isNotEmpty() },
                    curatedPlaylistIds = curatedPlaylistIds,
                    curatedChannelIds = curatedChannelIds
                )
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                val errBody = response.errorBody()?.string()
                val parsed = try {
                    Gson().fromJson(errBody, ApiResponse::class.java)
                } catch (_: Exception) {
                    null
                }
                Result.failure(Exception(parsed?.message ?: body?.message ?: "Failed to register child"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteParentChild(childId: String): Result<Boolean> {
        return try {
            val res = api.deleteParentChild(childId)
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to remove child"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPlaylistDetail(playlistId: String): Result<PlaylistDetailDto> {
        return try {
            val res = api.getPlaylistDetail(playlistId)
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Failed to load playlist"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getChildCuration(childId: String): Result<ChildCurationDataDto> {
        return try {
            val response = api.getChildCuration(childId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to load curated playlists & videos"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleChildPlaylist(
        childId: String,
        playlistId: String,
        add: Boolean
    ): Result<ChildPlaylistMutationDto> {
        return try {
            val response = if (add) {
                api.addChildPlaylist(childId, playlistId)
            } else {
                api.removeChildPlaylist(childId, playlistId)
            }
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to update playlist"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setChildPlaylistMode(
        childId: String,
        playlistId: String,
        mode: String
    ): Result<Unit> {
        return try {
            val response = api.setChildPlaylistMode(childId, playlistId, mapOf("mode" to mode))
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to update playlist mode"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createParentPlaylist(
        title: String,
        thumbnailUrl: String?,
        ageRating: String,
        mode: String,
        isPublished: Boolean,
        videoIds: List<String>
    ): Result<Playlist> {
        return try {
            val payload = mutableMapOf<String, Any>(
                "title" to title,
                "ageRating" to ageRating,
                "mode" to mode,
                "isPublished" to isPublished,
                "videoIds" to videoIds
            )
            if (!thumbnailUrl.isNullOrBlank()) {
                payload["thumbnailUrl"] = thumbnailUrl.trim()
            }
            val response = api.createParentPlaylist(payload)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to create playlist"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateParentPlaylist(
        playlistId: String,
        thumbnailUrl: String? = null,
        isPublished: Boolean? = null
    ): Result<Playlist> {
        return try {
            val payload = mutableMapOf<String, Any>()
            if (thumbnailUrl != null) payload["thumbnailUrl"] = thumbnailUrl.trim()
            if (isPublished != null) payload["isPublished"] = isPublished
            val response = api.updateParentPlaylist(playlistId, payload)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Only the playlist owner can update this playlist"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleChildChannel(
        childId: String,
        channelId: String,
        add: Boolean
    ): Result<ChildChannelMutationDto> {
        return try {
            val response = if (add) {
                api.addChildChannel(childId, channelId)
            } else {
                api.removeChildChannel(childId, channelId)
            }
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to update channel subscription"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addChildCuratedVideo(
        childId: String,
        videoId: String? = null,
        url: String? = null,
        title: String? = null
    ): Result<AddChildVideoResultDto> {
        return try {
            val response = api.addChildVideo(
                childId = childId,
                body = AddChildVideoRequest(
                    videoId = videoId,
                    url = url?.trim()?.takeIf { it.isNotEmpty() },
                    title = title?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                val errBody = response.errorBody()?.string()
                val errMsg = try {
                    Gson().fromJson(errBody, ApiResponse::class.java)?.message
                } catch (_: Exception) {
                    null
                }
                Result.failure(Exception(errMsg ?: body?.message ?: "Failed to add curated video"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeChildCuratedVideo(childId: String, videoId: String): Result<AddChildVideoResultDto> {
        return try {
            val response = api.removeChildVideo(childId, videoId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to remove curated video"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeChildParentPick(childId: String, videoId: String): Result<AddChildVideoResultDto> {
        return try {
            val response = api.removeChildParentPick(childId, videoId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to remove from Parent Picks"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getParentVideoRequests(): Result<List<ParentVideoRequestDto>> {
        return try {
            val res = api.getParentVideoRequests()
            if (res.success && res.data != null) Result.success(res.data)
            else Result.failure(Exception(res.message ?: "Failed to load approval requests"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun decideParentVideoRequest(
        requestId: String,
        decision: String
    ): Result<ParentVideoRequestDto> {
        return try {
            val response = api.decideParentVideoRequest(requestId, DecideVideoRequestBody(decision))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to update request"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Notifications & Notification History
    suspend fun getNotifications(limit: Int = 100): Result<NotificationsDataDto> {
        return try {
            val res = api.getNotifications(limit)
            if (res.success && res.data != null) Result.success(res.data)
            else Result.failure(Exception(res.message ?: "Failed to load notifications"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(id: String): Result<Boolean> {
        return try {
            val res = api.markNotificationRead(id)
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to mark read"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(): Result<Boolean> {
        return try {
            val res = api.markAllNotificationsRead()
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to mark all read"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearNotifications(): Result<Boolean> {
        return try {
            val res = api.clearNotifications()
            if (res.success) Result.success(true)
            else Result.failure(Exception(res.message ?: "Failed to clear notifications"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendCrashReport(report: ClientCrashReportDto): Result<Unit> {
        return try {
            val res = api.sendCrashReport(report)
            if (res.success) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(res.message ?: "Failed to send crash report"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
