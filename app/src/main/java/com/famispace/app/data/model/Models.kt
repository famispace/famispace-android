package com.famispace.app.data.model

import com.google.gson.annotations.SerializedName

enum class ChannelType {
    @SerializedName("ON_DEMAND")
    ON_DEMAND,

    @SerializedName("LIVE_TV")
    LIVE_TV
}

data class Channel(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String,
    @SerializedName("avatarUrl") val avatarUrl: String,
    @SerializedName("bannerUrl") val bannerUrl: String? = null,
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("category") val category: String,
    @SerializedName("ageRating") val ageRating: String = "ALL",
    @SerializedName("isVerified") val isVerified: Boolean = true,
    @SerializedName("channelType") val channelType: ChannelType = ChannelType.ON_DEMAND,
    @SerializedName("videoCount") val videoCount: Int = 0,
    @SerializedName("ownerId") val ownerId: String? = null,
    @SerializedName("ownerName") val ownerName: String? = null,
    @SerializedName("defaultTags") val defaultTags: List<String> = emptyList()
)

data class UpNextItem(
    @SerializedName("video") val video: Video,
    @SerializedName("startsInSeconds") val startsInSeconds: Int
)

data class LiveChannelState(
    @SerializedName("channel") val channel: Channel,
    @SerializedName("serverTime") val serverTime: String,
    @SerializedName("currentVideo") val currentVideo: Video? = null,
    @SerializedName("offsetSeconds") val offsetSeconds: Int = 0,
    @SerializedName("remainingSeconds") val remainingSeconds: Int = 0,
    @SerializedName("upNext") val upNext: List<UpNextItem> = emptyList()
)

data class ChannelDetailResponse(
    @SerializedName("channel") val channel: Channel,
    @SerializedName("videos") val videos: List<Video> = emptyList(),
    @SerializedName("liveState") val liveState: LiveChannelState? = null
)

data class Category(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("icon") val icon: String,
    @SerializedName("color") val color: String,
    @SerializedName("tags") val tags: List<String> = emptyList(),
    @SerializedName("videoCount") val videoCount: Int = 0
)

data class PlaylistPreviewVideoDto(
    @SerializedName("id") val id: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("duration") val duration: String = "",
    @SerializedName("category") val category: String = "",
    @SerializedName("ageRating") val ageRating: String = "ALL"
)

data class Playlist(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String = "",
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("videoIds") val videoIds: List<String> = emptyList(),
    @SerializedName("category") val category: String = "",
    @SerializedName("tags") val tags: List<String> = emptyList(),
    @SerializedName("ageRating") val ageRating: String = "ALL",
    @SerializedName("ownerId") val ownerId: String? = null,
    @SerializedName("ownerName") val ownerName: String? = null,
    @SerializedName("isRecommended") val isRecommended: Boolean = false,
    @SerializedName("mode") val mode: String = "ON_DEMAND",
    @SerializedName("videoCount") val videoCount: Int = 0,
    @SerializedName("previewVideos") val previewVideos: List<PlaylistPreviewVideoDto> = emptyList()
)

data class ParentalDefaults(
    @SerializedName("defaultWatchLimitMinutes") val defaultWatchLimitMinutes: Int = 45,
    @SerializedName("enforcePin") val enforcePin: Boolean = true
)

data class AppConfig(
    @SerializedName("appName") val appName: String,
    @SerializedName("version") val version: String,
    @SerializedName("welcomeMessage") val welcomeMessage: String,
    @SerializedName("parentalDefaults") val parentalDefaults: ParentalDefaults
)

data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("count") val count: Int? = null,
    @SerializedName("data") val data: T? = null,
    @SerializedName("message") val message: String? = null
)

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("loginType") val loginType: String = "CHILD"
)

data class RegisterParentRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("name") val name: String,
    @SerializedName("referralCode") val referralCode: String? = null
)

data class GenericAuthResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("referralApplied") val referralApplied: Boolean? = null
)

data class PlanEntitlementsDto(
    @SerializedName("plan") val plan: String = "FREE",
    @SerializedName("isPremium") val isPremium: Boolean = false,
    @SerializedName("planExpiresAt") val planExpiresAt: String? = null,
    @SerializedName("maxChildren") val maxChildren: Int? = 1,
    @SerializedName("maxPlaylists") val maxPlaylists: Int? = 1,
    @SerializedName("maxActivePresets") val maxActivePresets: Int? = 1,
    @SerializedName("allowCustomTagRules") val allowCustomTagRules: Boolean = false,
    @SerializedName("allowPrivateChannels") val allowPrivateChannels: Boolean = false,
    @SerializedName("allowWeeklyInsights") val allowWeeklyInsights: Boolean = false,
    @SerializedName("dailySearchRequestLimit") val dailySearchRequestLimit: Int? = 3
)

data class UpdatePlanRequest(
    @SerializedName("plan") val plan: String,
    @SerializedName("durationDays") val durationDays: Int? = null
)

data class AuthUser(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("name") val name: String,
    @SerializedName("role") val role: String = "CHILD",
    @SerializedName("parentId") val parentId: String? = null,
    @SerializedName("ageRating") val ageRating: String? = null,
    @SerializedName("avatarUrl") val avatarUrl: String? = null,
    @SerializedName("plan") val plan: String = "FREE",
    @SerializedName("entitlements") val entitlements: PlanEntitlementsDto? = null
)

data class LoginResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("token") val token: String? = null,
    @SerializedName("user") val user: AuthUser? = null,
    @SerializedName("message") val message: String? = null
)

data class ParentalSettingsDto(
    @SerializedName("parentPin") val parentPin: String = "1234",
    @SerializedName("dailyLimitMinutes") val dailyLimitMinutes: Int = 45,
    @SerializedName("ageRating") val ageRating: String = "ALL",
    @SerializedName("contentLanguage") val contentLanguage: String = "all",
    @SerializedName("cultureMode") val cultureMode: String = "GLOBAL",
    @SerializedName("toddlerLoopMinutes") val toddlerLoopMinutes: Int = 15,
    @SerializedName("toddlerCooldownMinutes") val toddlerCooldownMinutes: Int = 30,
    @SerializedName("toddlerSubStage") val toddlerSubStage: String = "AUTO",
    @SerializedName("toddlerEnabledTopics") val toddlerEnabledTopics: List<String> = emptyList(),
    @SerializedName("toddlerHiddenVideoIds") val toddlerHiddenVideoIds: List<String> = emptyList(),
    @SerializedName("toddlerCooldownUntil") val toddlerCooldownUntil: String? = null
)

data class ToddlerTvChannelLoopDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("topic") val topic: String,
    @SerializedName("displayTitle") val displayTitle: String,
    @SerializedName("emoji") val emoji: String = "📺",
    @SerializedName("thumbnailUrl") val thumbnailUrl: String? = null,
    @SerializedName("mode") val mode: String = "TV",
    @SerializedName("videos") val videos: List<Video> = emptyList(),
    @SerializedName("weekNumber") val weekNumber: Int = 0
)

data class ToddlerTvSettingsDto(
    @SerializedName("contentLanguage") val contentLanguage: String = "all",
    @SerializedName("cultureMode") val cultureMode: String = "GLOBAL",
    @SerializedName("toddlerLoopMinutes") val toddlerLoopMinutes: Int = 15,
    @SerializedName("toddlerCooldownMinutes") val toddlerCooldownMinutes: Int = 30,
    @SerializedName("toddlerSubStage") val toddlerSubStage: String = "AUTO",
    @SerializedName("toddlerEnabledTopics") val toddlerEnabledTopics: List<String> = emptyList(),
    @SerializedName("toddlerHiddenVideoIds") val toddlerHiddenVideoIds: List<String> = emptyList()
)

data class ToddlerTvDataDto(
    @SerializedName("channels") val channels: List<ToddlerTvChannelLoopDto> = emptyList(),
    @SerializedName("weekNumber") val weekNumber: Int = 0,
    @SerializedName("serverTime") val serverTime: String = "",
    @SerializedName("cooldownUntil") val cooldownUntil: String? = null,
    @SerializedName("settings") val settings: ToddlerTvSettingsDto = ToddlerTvSettingsDto()
)

data class ToddlerCooldownRequest(
    @SerializedName("action") val action: String = "START",
    @SerializedName("pin") val pin: String? = null
)

data class KidsFeedData(
    @SerializedName("channels") val channels: List<Channel> = emptyList(),
    @SerializedName("videos") val videos: List<Video> = emptyList(),
    @SerializedName("entitlements") val entitlements: PlanEntitlementsDto? = null,
    @SerializedName("parentalSettings") val parentalSettings: ParentalSettingsDto? = null
)

data class HomeShelfVideoDto(
    @SerializedName("youtubeVideoId") val youtubeVideoId: String,
    @SerializedName("curatedVideoId") val curatedVideoId: String? = null,
    @SerializedName("title") val title: String,
    @SerializedName("channelTitle") val channelTitle: String = "YouTube",
    @SerializedName("channelHandle") val channelHandle: String? = null,
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("publishedAt") val publishedAt: String? = null,
    @SerializedName("badgeLabel") val badgeLabel: String? = null
)

data class HomeShelvesDataDto(
    @SerializedName("dailySeed") val dailySeed: String = "",
    @SerializedName("watchedKeys") val watchedKeys: List<String> = emptyList(),
    @SerializedName("parentApproved") val parentApproved: List<HomeShelfVideoDto> = emptyList(),
    @SerializedName("trustedChannelVideos") val trustedChannelVideos: List<HomeShelfVideoDto> = emptyList(),
    @SerializedName("trustedChannelsCount") val trustedChannelsCount: Int = 0
)

// ==========================================
// KID YOUTUBE SEARCH, HISTORY & PLAYLISTS
// ==========================================

data class AuthMeResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("user") val user: AuthUser? = null
)

data class SearchSettings(
    @SerializedName("youtubeSearchEnabled") val youtubeSearchEnabled: Boolean = true,
    @SerializedName("searchViewLimit") val searchViewLimit: Int = 0,
    @SerializedName("searchViewsUsed") val searchViewsUsed: Int = 0,
    @SerializedName("searchRequireApproval") val searchRequireApproval: Boolean = true
)

data class YouTubeSearchResult(
    @SerializedName("youtubeVideoId") val youtubeVideoId: String,
    @SerializedName("title") val title: String,
    @SerializedName("channelTitle") val channelTitle: String = "YouTube",
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("durationSeconds") val durationSeconds: Int? = null,
    @SerializedName("sourceType") val sourceType: String = "YOUTUBE",
    @SerializedName("sourceUrl") val sourceUrl: String = "",
    @SerializedName("isCurated") val isCurated: Boolean = false,
    @SerializedName("curatedVideoId") val curatedVideoId: String? = null,
    @SerializedName("approvalStatus") val approvalStatus: String? = null,
    @SerializedName("inHistory") val inHistory: Boolean = false
)

data class YouTubeChannelSearchResult(
    @SerializedName("handle") val handle: String,
    @SerializedName("channelId") val channelId: String? = null,
    @SerializedName("title") val title: String,
    @SerializedName("avatarUrl") val avatarUrl: String = "",
    @SerializedName("description") val description: String? = null,
    @SerializedName("isSubscribed") val isSubscribed: Boolean = false,
    @SerializedName("trustLevel") val trustLevel: String = "SUPERVISED"
)

data class YouTubeChannelPlaylistDto(
    @SerializedName("playlistId") val playlistId: String,
    @SerializedName("title") val title: String,
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("videoCount") val videoCount: Int = 0
)

data class YouTubeChannelDetailData(
    @SerializedName("channel") val channel: YouTubeChannelSearchResult,
    @SerializedName("videos") val videos: List<YouTubeSearchResult> = emptyList(),
    @SerializedName("playlists") val playlists: List<YouTubeChannelPlaylistDto> = emptyList()
)

data class YouTubePlaylistDetailData(
    @SerializedName("playlistId") val playlistId: String,
    @SerializedName("title") val title: String,
    @SerializedName("handle") val handle: String? = null,
    @SerializedName("videos") val videos: List<YouTubeSearchResult> = emptyList()
)

data class SubscribeYouTubeChannelRequest(
    @SerializedName("handle") val handle: String,
    @SerializedName("channelId") val channelId: String? = null,
    @SerializedName("title") val title: String,
    @SerializedName("avatarUrl") val avatarUrl: String
)

data class YouTubeSearchData(
    @SerializedName("results") val results: List<YouTubeSearchResult> = emptyList(),
    @SerializedName("channels") val channels: List<YouTubeChannelSearchResult> = emptyList(),
    @SerializedName("searchSettings") val searchSettings: SearchSettings = SearchSettings()
)

data class YouTubeWatchRequest(
    @SerializedName("youtubeVideoId") val youtubeVideoId: String,
    @SerializedName("title") val title: String,
    @SerializedName("channelTitle") val channelTitle: String,
    @SerializedName("thumbnailUrl") val thumbnailUrl: String
)

data class YouTubeWatchData(
    @SerializedName("allowed") val allowed: Boolean = false,
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("searchSettings") val searchSettings: SearchSettings? = null
)

data class KidHistoryItem(
    @SerializedName("id") val id: String,
    @SerializedName("itemKey") val itemKey: String,
    @SerializedName("youtubeVideoId") val youtubeVideoId: String? = null,
    @SerializedName("videoId") val videoId: String? = null,
    @SerializedName("title") val title: String,
    @SerializedName("channelTitle") val channelTitle: String = "FamiSpace",
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("sourceType") val sourceType: String = "YOUTUBE",
    @SerializedName("sourceUrl") val sourceUrl: String = "",
    @SerializedName("isApprovedSearch") val isApprovedSearch: Boolean = false,
    @SerializedName("watchedAt") val watchedAt: String = ""
) {
    /**
     * Converts this history item to a [Video] while guarding against fields that Gson may
     * deserialize as null despite non-nullable Kotlin types.
     */
    fun toVideoOrNull(): Video? {
        val safeVideoId = videoId?.takeIf { it.isNotBlank() }
        val safeYtId = youtubeVideoId?.takeIf { it.isNotBlank() }
        val safeItemKey = (itemKey as String?)?.takeIf { it.isNotBlank() }
        val resolvedId = safeVideoId ?: safeYtId?.let { "yt:$it" } ?: safeItemKey ?: return null
        val safeTitle = (title as String?)?.takeIf { it.isNotBlank() } ?: "Untitled Video"
        val safeChannelTitle = (channelTitle as String?)?.takeIf { it.isNotBlank() } ?: "FamiSpace"
        val safeThumb = (thumbnailUrl as String?)
            ?: safeYtId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
            ?: ""
        val safeSourceUrl = (sourceUrl as String?)
            ?: safeYtId?.let { "https://www.youtube.com/watch?v=$it" }
            ?: ""
        val safeSourceType = if ((sourceType as String?) == "DIRECT") SourceType.DIRECT else SourceType.YOUTUBE

        return Video(
            id = resolvedId,
            title = safeTitle,
            description = if (isApprovedSearch) "Parent-approved YouTube video" else "",
            sourceType = safeSourceType,
            sourceUrl = safeSourceUrl,
            youtubeVideoId = safeYtId,
            thumbnailUrl = safeThumb,
            channelId = "",
            channelTitle = safeChannelTitle,
            channelAvatar = "",
            category = if (isApprovedSearch) "Approved Search" else "History",
            ageRating = AgeRating.ALL
        )
    }
}

data class KidHistoryPostRequest(
    @SerializedName("itemKey") val itemKey: String,
    @SerializedName("youtubeVideoId") val youtubeVideoId: String? = null,
    @SerializedName("videoId") val videoId: String? = null,
    @SerializedName("title") val title: String,
    @SerializedName("channelTitle") val channelTitle: String,
    @SerializedName("thumbnailUrl") val thumbnailUrl: String,
    @SerializedName("sourceType") val sourceType: String = "YOUTUBE",
    @SerializedName("sourceUrl") val sourceUrl: String
)

// ==========================================
// NOTIFICATION MODELS
// ==========================================

data class NotificationItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("userId") val userId: String = "",
    @SerializedName("type") val type: String = "SYSTEM",
    @SerializedName("title") val title: String,
    @SerializedName("message") val message: String,
    @SerializedName("relatedId") val relatedId: String? = null,
    @SerializedName("isRead") val isRead: Boolean = false,
    @SerializedName("createdAt") val createdAt: String = ""
)

data class NotificationsDataDto(
    @SerializedName("items") val items: List<NotificationItemDto> = emptyList(),
    @SerializedName("unreadCount") val unreadCount: Int = 0
)

data class TagDefinitionDto(
    @SerializedName("id") val id: String,
    @SerializedName("label") val label: String,
    @SerializedName("description") val description: String? = null
)

data class TagCategoryDto(
    @SerializedName("id") val id: String,
    @SerializedName("label") val label: String,
    @SerializedName("description") val description: String = "",
    @SerializedName("multiSelect") val multiSelect: Boolean = true,
    @SerializedName("tags") val tags: List<TagDefinitionDto> = emptyList()
)

data class ParentFilterPresetDto(
    @SerializedName("id") val id: String,
    @SerializedName("label") val label: String,
    @SerializedName("description") val description: String = "",
    @SerializedName("includeAllTags") val includeAllTags: List<String> = emptyList(),
    @SerializedName("includeAnyTags") val includeAnyTags: List<String> = emptyList(),
    @SerializedName("excludeTags") val excludeTags: List<String> = emptyList()
)

data class TagTaxonomyData(
    @SerializedName("categories") val categories: List<TagCategoryDto> = emptyList(),
    @SerializedName("presets") val presets: List<ParentFilterPresetDto> = emptyList()
)

data class KidPlaylistItem(
    @SerializedName("key") val key: String,
    @SerializedName("youtubeVideoId") val youtubeVideoId: String? = null,
    @SerializedName("videoId") val videoId: String? = null,
    @SerializedName("title") val title: String,
    @SerializedName("channelTitle") val channelTitle: String = "YouTube",
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("sourceType") val sourceType: String = "YOUTUBE",
    @SerializedName("sourceUrl") val sourceUrl: String = "",
    @SerializedName("addedAt") val addedAt: String = ""
)

data class KidPlaylist(
    @SerializedName("id") val id: String,
    @SerializedName("kidId") val kidId: String = "",
    @SerializedName("title") val title: String,
    @SerializedName("items") val items: List<KidPlaylistItem> = emptyList(),
    @SerializedName("createdAt") val createdAt: String = ""
)

data class CreateKidPlaylistRequest(
    @SerializedName("title") val title: String
)

data class AddKidPlaylistItemRequest(
    @SerializedName("key") val key: String,
    @SerializedName("youtubeVideoId") val youtubeVideoId: String? = null,
    @SerializedName("videoId") val videoId: String? = null,
    @SerializedName("title") val title: String,
    @SerializedName("channelTitle") val channelTitle: String,
    @SerializedName("thumbnailUrl") val thumbnailUrl: String,
    @SerializedName("sourceType") val sourceType: String = "YOUTUBE",
    @SerializedName("sourceUrl") val sourceUrl: String
)

// ==========================================
// PARENT MODE MODELS
// ==========================================

data class ParentChildDto(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("name") val name: String,
    @SerializedName("role") val role: String = "CHILD",
    @SerializedName("birthday") val birthday: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("avatarUrl") val avatarUrl: String? = null,
    @SerializedName("ageRating") val ageRating: String = "ALL",
    @SerializedName("youtubeSearchEnabled") val youtubeSearchEnabled: Boolean = true,
    @SerializedName("searchViewLimit") val searchViewLimit: Int = 0,
    @SerializedName("searchViewsUsed") val searchViewsUsed: Int = 0,
    @SerializedName("searchRequireApproval") val searchRequireApproval: Boolean = true,
    @SerializedName("parentPin") val parentPin: String = "1234",
    @SerializedName("dailyLimitMinutes") val dailyLimitMinutes: Int = 45,
    @SerializedName("contentLanguage") val contentLanguage: String = "all",
    @SerializedName("cultureMode") val cultureMode: String = "GLOBAL",
    @SerializedName("toddlerLoopMinutes") val toddlerLoopMinutes: Int = 15,
    @SerializedName("toddlerCooldownMinutes") val toddlerCooldownMinutes: Int = 30,
    @SerializedName("toddlerSubStage") val toddlerSubStage: String = "AUTO",
    @SerializedName("toddlerEnabledTopics") val toddlerEnabledTopics: List<String> = emptyList(),
    @SerializedName("toddlerHiddenVideoIds") val toddlerHiddenVideoIds: List<String> = emptyList(),
    @SerializedName("toddlerCooldownUntil") val toddlerCooldownUntil: String? = null,
    @SerializedName("religion") val religion: String? = null,
    @SerializedName("quietHoursEnabled") val quietHoursEnabled: Boolean = false,
    @SerializedName("quietHoursStart") val quietHoursStart: String = "20:00",
    @SerializedName("quietHoursEnd") val quietHoursEnd: String = "07:00",
    @SerializedName("episodeLimitPerSession") val episodeLimitPerSession: Int = 0,
    @SerializedName("curatedPlaylistIds") val curatedPlaylistIds: List<String> = emptyList(),
    @SerializedName("curatedChannelIds") val curatedChannelIds: List<String> = emptyList(),
    @SerializedName("curatedVideoIds") val curatedVideoIds: List<String> = emptyList(),
    @SerializedName("overrides") val overrides: Map<String, Any?> = emptyMap(),
    @SerializedName("isPasswordless") val isPasswordless: Boolean = false,
    @SerializedName("createdAt") val createdAt: String = ""
)

fun ParentChildDto.displaySubtitle(): String {
    return "Child Profile"
}

data class PairDeviceRequest(
    @SerializedName("code") val code: String
)

data class PairCodeDto(
    @SerializedName("code") val code: String,
    @SerializedName("expiresInSeconds") val expiresInSeconds: Int = 600,
    @SerializedName("childId") val childId: String = "",
    @SerializedName("childName") val childName: String = ""
)

data class SwitchSessionResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("token") val token: String? = null,
    @SerializedName("user") val user: ParentChildDto? = null,
    @SerializedName("message") val message: String? = null
)

data class GlobalParentalControlsDto(
    @SerializedName("parentPin") val parentPin: String = "1234",
    @SerializedName("dailyLimitMinutes") val dailyLimitMinutes: Int = 45,
    @SerializedName("ageRating") val ageRating: String = "ALL",
    @SerializedName("youtubeSearchEnabled") val youtubeSearchEnabled: Boolean = true,
    @SerializedName("searchViewLimit") val searchViewLimit: Int = 0,
    @SerializedName("searchRequireApproval") val searchRequireApproval: Boolean = true,
    @SerializedName("contentLanguage") val contentLanguage: String = "all",
    @SerializedName("cultureMode") val cultureMode: String = "GLOBAL",
    @SerializedName("religion") val religion: String? = null,
    @SerializedName("quietHoursEnabled") val quietHoursEnabled: Boolean = false,
    @SerializedName("quietHoursStart") val quietHoursStart: String = "20:00",
    @SerializedName("quietHoursEnd") val quietHoursEnd: String = "07:00",
    @SerializedName("episodeLimitPerSession") val episodeLimitPerSession: Int = 0
)

data class YouTubeSharePreviewRequest(
    @SerializedName("sharedText") val sharedText: String
)

data class YouTubeSharePreviewDto(
    @SerializedName("kind") val kind: String = "VIDEO",
    @SerializedName("youtubeVideoId") val youtubeVideoId: String? = null,
    @SerializedName("handle") val handle: String? = null,
    @SerializedName("title") val title: String = "",
    @SerializedName("channelTitle") val channelTitle: String = "",
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("sourceUrl") val sourceUrl: String = ""
)

data class QuickApproveYouTubeRequest(
    @SerializedName("sharedText") val sharedText: String,
    @SerializedName("childIds") val childIds: List<String> = emptyList(),
    @SerializedName("trustLevel") val trustLevel: String = "TRUSTED"
)

data class QuickApproveYouTubeResultDto(
    @SerializedName("kind") val kind: String = "VIDEO",
    @SerializedName("youtubeVideoId") val youtubeVideoId: String? = null,
    @SerializedName("handle") val handle: String? = null,
    @SerializedName("title") val title: String = "",
    @SerializedName("channelTitle") val channelTitle: String = "",
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("approvedChildNames") val approvedChildNames: List<String> = emptyList()
)

data class WeeklyTopicStatDto(
    @SerializedName("topic") val topic: String = "",
    @SerializedName("count") val count: Int = 0,
    @SerializedName("percent") val percent: Int = 0
)

data class WeeklyChannelStatDto(
    @SerializedName("channelTitle") val channelTitle: String = "",
    @SerializedName("count") val count: Int = 0
)

data class WeeklyTagStatDto(
    @SerializedName("tag") val tag: String = "",
    @SerializedName("count") val count: Int = 0,
    @SerializedName("percent") val percent: Int = 0
)

data class WeeklyKeywordStatDto(
    @SerializedName("keyword") val keyword: String = "",
    @SerializedName("count") val count: Int = 0
)

data class WeeklyChildInsightDto(
    @SerializedName("childId") val childId: String = "",
    @SerializedName("childName") val childName: String = "",
    @SerializedName("ageRating") val ageRating: String = "ALL",
    @SerializedName("videosWatched7d") val videosWatched7d: Int = 0,
    @SerializedName("approvedRequests7d") val approvedRequests7d: Int = 0,
    @SerializedName("searches7d") val searches7d: Int = 0,
    @SerializedName("topTopics") val topTopics: List<WeeklyTopicStatDto> = emptyList(),
    @SerializedName("topChannels") val topChannels: List<WeeklyChannelStatDto> = emptyList(),
    @SerializedName("topTags") val topTags: List<WeeklyTagStatDto> = emptyList(),
    @SerializedName("topKeywords") val topKeywords: List<WeeklyKeywordStatDto> = emptyList()
)

data class WeeklySummaryDto(
    @SerializedName("totalVideosWatched7d") val totalVideosWatched7d: Int = 0,
    @SerializedName("totalApprovedRequests7d") val totalApprovedRequests7d: Int = 0,
    @SerializedName("childrenCount") val childrenCount: Int = 0
)

data class WeeklyInsightsDataDto(
    @SerializedName("allowWeeklyInsights") val allowWeeklyInsights: Boolean = false,
    @SerializedName("plan") val plan: String = "FREE",
    @SerializedName("summary") val summary: WeeklySummaryDto = WeeklySummaryDto(),
    @SerializedName("children") val children: List<WeeklyChildInsightDto> = emptyList()
)

data class UpdateChildControlsRequest(
    @SerializedName("overrides") val overrides: Map<String, Any?>,
    @SerializedName("religion") val religion: String? = null
)

data class UpdateChildAvatarRequest(
    @SerializedName("avatarUrl") val avatarUrl: String?
)

data class RegisterChildRequest(
    @SerializedName("email") val email: String? = null,
    @SerializedName("name") val name: String,
    @SerializedName("password") val password: String? = null,
    @SerializedName("birthday") val birthday: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("avatarUrl") val avatarUrl: String? = null,
    @SerializedName("ageRating") val ageRating: String = "ALL",
    @SerializedName("religion") val religion: String? = null,
    @SerializedName("contentLanguage") val contentLanguage: String? = null,
    @SerializedName("curatedPlaylistIds") val curatedPlaylistIds: List<String> = emptyList(),
    @SerializedName("curatedChannelIds") val curatedChannelIds: List<String> = emptyList()
)

data class ChildCurationDataDto(
    @SerializedName("childId") val childId: String = "",
    @SerializedName("childAgeRating") val childAgeRating: String = "ALL",
    @SerializedName("curatedPlaylistIds") val curatedPlaylistIds: List<String> = emptyList(),
    @SerializedName("curatedChannelIds") val curatedChannelIds: List<String> = emptyList(),
    @SerializedName("curatedVideoIds") val curatedVideoIds: List<String> = emptyList(),
    @SerializedName("totalCuratedVideos") val totalCuratedVideos: Int = 0,
    @SerializedName("recommendedPlaylists") val recommendedPlaylists: List<Playlist> = emptyList(),
    @SerializedName("parentPlaylists") val parentPlaylists: List<Playlist> = emptyList(),
    @SerializedName("recommendedChannels") val recommendedChannels: List<Channel> = emptyList(),
    @SerializedName("addedVideos") val addedVideos: List<Video> = emptyList(),
    @SerializedName("parentPicksMode") val parentPicksMode: String = "TV",
    @SerializedName("parentPicks") val parentPicks: List<Video> = emptyList(),
    @SerializedName("hiddenParentPicks") val hiddenParentPicks: List<Video> = emptyList(),
    @SerializedName("unapprovedRequests") val unapprovedRequests: List<ParentVideoRequestDto> = emptyList()
)

data class ChildPlaylistMutationDto(
    @SerializedName("childId") val childId: String = "",
    @SerializedName("curatedPlaylistIds") val curatedPlaylistIds: List<String> = emptyList()
)

data class ChildChannelMutationDto(
    @SerializedName("childId") val childId: String = "",
    @SerializedName("curatedChannelIds") val curatedChannelIds: List<String> = emptyList()
)

data class PlaylistDetailDto(
    @SerializedName("playlist") val playlist: Playlist,
    @SerializedName("videos") val videos: List<Video> = emptyList()
)

data class AddChildVideoRequest(
    @SerializedName("videoId") val videoId: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("category") val category: String? = null
)

data class AddChildVideoResultDto(
    @SerializedName("childId") val childId: String = "",
    @SerializedName("curatedVideoIds") val curatedVideoIds: List<String> = emptyList(),
    @SerializedName("hiddenFromFeed") val hiddenFromFeed: Boolean = false,
    @SerializedName("video") val video: Video? = null
)

data class ParentVideoRequestDto(
    @SerializedName("id") val id: String,
    @SerializedName("kidId") val kidId: String = "",
    @SerializedName("kidName") val kidName: String = "",
    @SerializedName("kidEmail") val kidEmail: String = "",
    @SerializedName("youtubeVideoId") val youtubeVideoId: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("channelTitle") val channelTitle: String = "",
    @SerializedName("thumbnailUrl") val thumbnailUrl: String = "",
    @SerializedName("status") val status: String = "PENDING",
    @SerializedName("createdAt") val createdAt: String = ""
)

data class DecideVideoRequestBody(
    @SerializedName("decision") val decision: String
)

data class KidYouTubeSearchHistoryItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("kidId") val kidId: String = "",
    @SerializedName("query") val query: String,
    @SerializedName("resultsCount") val resultsCount: Int = 0,
    @SerializedName("regionCode") val regionCode: String? = null,
    @SerializedName("searchedAt") val searchedAt: String = ""
)

data class KidActivityHistoryData(
    @SerializedName("searchHistory") val searchHistory: List<KidYouTubeSearchHistoryItemDto> = emptyList(),
    @SerializedName("videoRequests") val videoRequests: List<ParentVideoRequestDto> = emptyList(),
    @SerializedName("watchHistory") val watchHistory: List<KidHistoryItem> = emptyList(),
    @SerializedName("youtubeSubscriptions") val youtubeSubscriptions: List<YouTubeChannelSearchResult> = emptyList()
)

data class UpdateYouTubeSubscriptionTrustRequest(
    @SerializedName("trustLevel") val trustLevel: String
)

data class ClientCrashReportDto(
    @SerializedName("appVersion") val appVersion: String = "",
    @SerializedName("deviceModel") val deviceModel: String = "",
    @SerializedName("osVersion") val osVersion: String = "",
    @SerializedName("currentRoute") val currentRoute: String = "",
    @SerializedName("errorType") val errorType: String = "",
    @SerializedName("message") val message: String = "",
    @SerializedName("stackTrace") val stackTrace: String = "",
    @SerializedName("userId") val userId: String? = null,
    @SerializedName("userRole") val userRole: String? = null,
    @SerializedName("timestamp") val timestamp: String = ""
)
