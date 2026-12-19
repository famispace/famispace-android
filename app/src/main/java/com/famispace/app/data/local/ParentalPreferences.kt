package com.famispace.app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.famispace.app.data.model.AddKidPlaylistItemRequest
import com.famispace.app.data.model.KidPlaylist
import com.famispace.app.data.model.KidPlaylistItem
import com.famispace.app.data.model.ParentChildDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class ParentalPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("famispace_parental_prefs", Context.MODE_PRIVATE)

    private val _ageFilterFlow = MutableStateFlow(prefs.getString(KEY_AGE_FILTER, "ALL") ?: "ALL")
    val ageFilterFlow: StateFlow<String> = _ageFilterFlow.asStateFlow()

    private val _themeModeFlow = MutableStateFlow(prefs.getString(KEY_THEME_MODE, "LIGHT") ?: "LIGHT")
    val themeModeFlow: StateFlow<String> = _themeModeFlow.asStateFlow()

    private val _favoriteIdsFlow = MutableStateFlow(prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet())
    val favoriteIdsFlow: StateFlow<Set<String>> = _favoriteIdsFlow.asStateFlow()

    companion object {
        private const val KEY_PARENT_PIN = "parent_pin"
        private const val KEY_DAILY_LIMIT_MINS = "daily_limit_mins"
        private const val KEY_USED_SECONDS_TODAY = "used_seconds_today"
        private const val KEY_LAST_USAGE_DATE = "last_usage_date"
        private const val KEY_AGE_FILTER = "age_filter"
        private const val KEY_BACKEND_URL = "backend_url"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_PARENT_BACKUP_TOKEN = "parent_backup_token"
        private const val KEY_PARENT_BACKUP_EMAIL = "parent_backup_email"
        private const val KEY_PARENT_BACKUP_NAME = "parent_backup_name"
        private const val KEY_CACHED_CHILDREN_JSON = "parent_cached_children_json"
        private const val KEY_FAVORITES = "favorite_videos_set"
        private const val KEY_HISTORY = "history_videos_list"
        private const val KEY_KID_PLAYLISTS = "kid_custom_playlists_json"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_CONTENT_LANGUAGE = "content_language"
        private const val KEY_CULTURE_MODE = "culture_mode"
        private const val KEY_TODDLER_LOOP_MINS = "toddler_loop_mins"
        private const val KEY_TODDLER_COOLDOWN_MINS = "toddler_cooldown_mins"
        private const val KEY_TODDLER_SUB_STAGE = "toddler_sub_stage"
        private const val KEY_TODDLER_ENABLED_TOPICS = "toddler_enabled_topics_json"
        private const val KEY_TODDLER_HIDDEN_VIDEOS = "toddler_hidden_videos_json"
        private const val KEY_TODDLER_COOLDOWN_UNTIL_MS = "toddler_cooldown_until_ms"
        private const val KEY_TODDLER_SESSION_SECS = "toddler_session_secs"
        private const val KEY_TODDLER_PLAYHEADS = "toddler_playheads_json"
        private const val KEY_QUIET_HOURS_ENABLED = "quiet_hours_enabled"
        private const val KEY_QUIET_HOURS_START = "quiet_hours_start"
        private const val KEY_QUIET_HOURS_END = "quiet_hours_end"
        private const val KEY_QUIET_HOURS_SNOOZE_UNTIL = "quiet_hours_snooze_until"
        private const val KEY_EPISODE_LIMIT_PER_SESSION = "episode_limit_per_session"
        private const val KEY_SESSION_EPISODES_WATCHED = "session_episodes_watched"
        private const val KEY_CREATOR_UPSELL_DISMISSED = "creator_upsell_dismissed"
        private const val KEY_SHARE_TIP_DISMISSED = "share_tip_dismissed"
        private const val KEY_USER_AVATAR_URL = "user_avatar_url"
        private const val KEY_USER_GENDER = "user_gender"

        val DEFAULT_TODDLER_TOPICS = listOf(
            "Music & Rhymes",
            "Animals & Nature",
            "Learning & ABCs",
            "Art & Crafts",
            "Kids Yoga & Active",
            "Stories & Reading"
        )
    }

    data class ToddlerPlayhead(
        val index: Int = 0,
        val elapsedSeconds: Int = 0,
        val lastLeftAtMs: Long = 0L
    )

    var contentLanguage: String
        get() = prefs.getString(KEY_CONTENT_LANGUAGE, "all") ?: "all"
        set(value) = prefs.edit().putString(KEY_CONTENT_LANGUAGE, value.lowercase()).apply()

    var loggedInAvatarUrl: String
        get() = prefs.getString(KEY_USER_AVATAR_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_AVATAR_URL, value).apply()

    var loggedInGender: String
        get() = prefs.getString(KEY_USER_GENDER, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_GENDER, value).apply()

    var creatorUpsellDismissed: Boolean
        get() = prefs.getBoolean(KEY_CREATOR_UPSELL_DISMISSED, false)
        set(value) = prefs.edit().putBoolean(KEY_CREATOR_UPSELL_DISMISSED, value).apply()

    var shareTipDismissed: Boolean
        get() = prefs.getBoolean(KEY_SHARE_TIP_DISMISSED, false)
        set(value) = prefs.edit().putBoolean(KEY_SHARE_TIP_DISMISSED, value).apply()

    var cultureMode: String
        get() = prefs.getString(KEY_CULTURE_MODE, "GLOBAL") ?: "GLOBAL"
        set(value) = prefs.edit().putString(KEY_CULTURE_MODE, value.uppercase()).apply()

    var toddlerLoopMinutes: Int
        get() = prefs.getInt(KEY_TODDLER_LOOP_MINS, 15).coerceIn(5, 60)
        set(value) = prefs.edit().putInt(KEY_TODDLER_LOOP_MINS, value.coerceIn(5, 60)).apply()

    var toddlerCooldownMinutes: Int
        get() = prefs.getInt(KEY_TODDLER_COOLDOWN_MINS, 30).coerceIn(5, 240)
        set(value) = prefs.edit().putInt(KEY_TODDLER_COOLDOWN_MINS, value.coerceIn(5, 240)).apply()

    var toddlerSubStage: String
        get() = prefs.getString(KEY_TODDLER_SUB_STAGE, "AUTO") ?: "AUTO"
        set(value) = prefs.edit().putString(KEY_TODDLER_SUB_STAGE, value.uppercase()).apply()

    var toddlerEnabledTopics: List<String>
        get() {
            val raw = prefs.getString(KEY_TODDLER_ENABLED_TOPICS, null) ?: return DEFAULT_TODDLER_TOPICS
            return try {
                val type = object : TypeToken<List<String>>() {}.type
                val parsed = gson.fromJson<List<String>>(raw, type)
                if (parsed.isNullOrEmpty()) DEFAULT_TODDLER_TOPICS else parsed
            } catch (_: Exception) {
                DEFAULT_TODDLER_TOPICS
            }
        }
        set(value) {
            val list = if (value.isEmpty()) DEFAULT_TODDLER_TOPICS else value
            prefs.edit().putString(KEY_TODDLER_ENABLED_TOPICS, gson.toJson(list)).apply()
        }

    var toddlerHiddenVideoIds: List<String>
        get() {
            val raw = prefs.getString(KEY_TODDLER_HIDDEN_VIDEOS, null) ?: return emptyList()
            return try {
                val type = object : TypeToken<List<String>>() {}.type
                gson.fromJson<List<String>>(raw, type) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }
        set(value) {
            prefs.edit().putString(KEY_TODDLER_HIDDEN_VIDEOS, gson.toJson(value)).apply()
        }

    var toddlerCooldownUntilMs: Long
        get() = prefs.getLong(KEY_TODDLER_COOLDOWN_UNTIL_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_TODDLER_COOLDOWN_UNTIL_MS, value).apply()

    var toddlerSessionWatchedSeconds: Int
        get() = prefs.getInt(KEY_TODDLER_SESSION_SECS, 0).coerceAtLeast(0)
        set(value) = prefs.edit().putInt(KEY_TODDLER_SESSION_SECS, value.coerceAtLeast(0)).apply()

    fun isToddlerCoolingDown(): Boolean = toddlerCooldownUntilMs > System.currentTimeMillis()

    fun getToddlerCooldownRemainingMinutes(): Int {
        val rem = (toddlerCooldownUntilMs - System.currentTimeMillis()).coerceAtLeast(0L)
        return if (rem <= 0L) 0 else ((rem + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
    }

    fun startToddlerCooldown() {
        toddlerCooldownUntilMs = System.currentTimeMillis() + (toddlerCooldownMinutes * 60_000L)
        toddlerSessionWatchedSeconds = 0
    }

    fun wakeToddlerTv() {
        toddlerCooldownUntilMs = 0L
        toddlerSessionWatchedSeconds = 0
    }

    private fun readToddlerPlayheads(): MutableMap<String, ToddlerPlayhead> {
        val raw = prefs.getString(KEY_TODDLER_PLAYHEADS, null) ?: return mutableMapOf()
        return try {
            val type = object : TypeToken<MutableMap<String, ToddlerPlayhead>>() {}.type
            gson.fromJson<MutableMap<String, ToddlerPlayhead>>(raw, type) ?: mutableMapOf()
        } catch (_: Exception) {
            mutableMapOf()
        }
    }

    fun getToddlerPlayhead(topic: String): ToddlerPlayhead {
        return readToddlerPlayheads()[topic] ?: ToddlerPlayhead()
    }

    fun saveToddlerPlayhead(topic: String, playhead: ToddlerPlayhead) {
        val map = readToddlerPlayheads()
        map[topic] = playhead
        prefs.edit().putString(KEY_TODDLER_PLAYHEADS, gson.toJson(map)).apply()
    }

    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, "LIGHT") ?: "LIGHT"
        set(value) {
            val normalized = value.uppercase().let {
                if (it in listOf("SYSTEM", "LIGHT", "DARK")) it else "LIGHT"
            }
            prefs.edit().putString(KEY_THEME_MODE, normalized).apply()
            _themeModeFlow.value = normalized
        }

    var parentPin: String
        get() = prefs.getString(KEY_PARENT_PIN, "1234") ?: "1234"
        set(value) = prefs.edit().putString(KEY_PARENT_PIN, value).apply()

    var dailyLimitMinutes: Int
        get() = prefs.getInt(KEY_DAILY_LIMIT_MINS, 45)
        set(value) = prefs.edit().putInt(KEY_DAILY_LIMIT_MINS, value).apply()

    var selectedAgeFilter: String
        get() = prefs.getString(KEY_AGE_FILTER, "ALL") ?: "ALL"
        set(value) {
            prefs.edit().putString(KEY_AGE_FILTER, value).apply()
            _ageFilterFlow.value = value
        }

    fun isSimpleKidMode(): Boolean =
        selectedAgeFilter == "TODDLER"

    var backendUrl: String
        get() = com.famispace.app.data.remote.NetworkModule.DEFAULT_BASE_URL
        set(_) { /* Hardcoded to production FamiSpace API */ }

    var authToken: String
        get() = prefs.getString(KEY_AUTH_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_AUTH_TOKEN, value).apply()

    var loggedInEmail: String
        get() = prefs.getString(KEY_USER_EMAIL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_EMAIL, value).apply()

    var loggedInName: String
        get() = prefs.getString(KEY_USER_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_NAME, value).apply()

    var loggedInRole: String
        get() = prefs.getString(KEY_USER_ROLE, "CHILD") ?: "CHILD"
        set(value) = prefs.edit().putString(KEY_USER_ROLE, value.uppercase()).apply()

    fun isParentAccount(): Boolean = loggedInRole.equals("PARENT", ignoreCase = true)

    var parentBackupToken: String
        get() = prefs.getString(KEY_PARENT_BACKUP_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PARENT_BACKUP_TOKEN, value).apply()

    var parentBackupEmail: String
        get() = prefs.getString(KEY_PARENT_BACKUP_EMAIL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PARENT_BACKUP_EMAIL, value).apply()

    var parentBackupName: String
        get() = prefs.getString(KEY_PARENT_BACKUP_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PARENT_BACKUP_NAME, value).apply()

    fun hasParentBackupSession(): Boolean = parentBackupToken.isNotBlank()

    fun saveCachedChildren(children: List<ParentChildDto>) {
        prefs.edit().putString(KEY_CACHED_CHILDREN_JSON, gson.toJson(children)).apply()
    }

    fun getCachedChildren(): List<ParentChildDto> {
        val raw = prefs.getString(KEY_CACHED_CHILDREN_JSON, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ParentChildDto>>() {}.type
            gson.fromJson<List<ParentChildDto>>(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    var quietHoursEnabled: Boolean
        get() = prefs.getBoolean(KEY_QUIET_HOURS_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_QUIET_HOURS_ENABLED, value).apply()

    var quietHoursStart: String
        get() = prefs.getString(KEY_QUIET_HOURS_START, "20:00") ?: "20:00"
        set(value) = prefs.edit().putString(KEY_QUIET_HOURS_START, normalizeTimeHm(value, "20:00")).apply()

    var quietHoursEnd: String
        get() = prefs.getString(KEY_QUIET_HOURS_END, "07:00") ?: "07:00"
        set(value) = prefs.edit().putString(KEY_QUIET_HOURS_END, normalizeTimeHm(value, "07:00")).apply()

    var quietHoursSnoozeUntilMs: Long
        get() = prefs.getLong(KEY_QUIET_HOURS_SNOOZE_UNTIL, 0L)
        set(value) = prefs.edit().putLong(KEY_QUIET_HOURS_SNOOZE_UNTIL, value).apply()

    var episodeLimitPerSession: Int
        get() = prefs.getInt(KEY_EPISODE_LIMIT_PER_SESSION, 0).coerceIn(0, 20)
        set(value) = prefs.edit().putInt(KEY_EPISODE_LIMIT_PER_SESSION, value.coerceIn(0, 20)).apply()

    var sessionEpisodesWatched: Int
        get() = prefs.getInt(KEY_SESSION_EPISODES_WATCHED, 0).coerceAtLeast(0)
        set(value) = prefs.edit().putInt(KEY_SESSION_EPISODES_WATCHED, value.coerceAtLeast(0)).apply()

    private fun normalizeTimeHm(raw: String, fallback: String): String {
        val s = raw.trim()
        return if (Regex("^([01]\\d|2[0-3]):([0-5]\\d)$").matches(s)) s else fallback
    }

    private fun parseHmMinutes(hm: String): Int {
        val parts = hm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return 0
        return h * 60 + m
    }

    fun isCurrentlyQuietHours(): Boolean {
        if (!quietHoursEnabled) return false
        if (quietHoursSnoozeUntilMs > System.currentTimeMillis()) return false
        val cal = java.util.Calendar.getInstance()
        val nowMins = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val startMins = parseHmMinutes(quietHoursStart)
        val endMins = parseHmMinutes(quietHoursEnd)
        return if (startMins > endMins) {
            nowMins >= startMins || nowMins < endMins
        } else if (startMins < endMins) {
            nowMins in startMins until endMins
        } else {
            false
        }
    }

    fun snoozeQuietHoursTwoHours() {
        quietHoursSnoozeUntilMs = System.currentTimeMillis() + 2L * 60L * 60L * 1000L
    }

    fun isEpisodeLimitReached(): Boolean {
        val limit = episodeLimitPerSession
        return limit > 0 && sessionEpisodesWatched >= limit
    }

    fun recordEpisodeCompleted() {
        sessionEpisodesWatched += 1
    }

    fun resetSessionEpisodes() {
        sessionEpisodesWatched = 0
    }

    fun applyChildProfilePrefs(child: ParentChildDto) {
        selectedAgeFilter = child.ageRating.ifBlank { "ALL" }
        loggedInAvatarUrl = child.avatarUrl ?: ""
        loggedInGender = child.gender ?: ""
        dailyLimitMinutes = child.dailyLimitMinutes
        if (child.parentPin.isNotBlank()) parentPin = child.parentPin
        contentLanguage = child.contentLanguage
        cultureMode = child.cultureMode
        toddlerLoopMinutes = child.toddlerLoopMinutes
        toddlerCooldownMinutes = child.toddlerCooldownMinutes
        if (child.toddlerEnabledTopics.isNotEmpty()) {
            toddlerEnabledTopics = child.toddlerEnabledTopics
        }
        toddlerHiddenVideoIds = child.toddlerHiddenVideoIds
        quietHoursEnabled = child.quietHoursEnabled
        quietHoursStart = child.quietHoursStart
        quietHoursEnd = child.quietHoursEnd
        episodeLimitPerSession = child.episodeLimitPerSession
        sessionEpisodesWatched = 0
        val cooldownMs = child.toddlerCooldownUntil?.let { raw ->
            try {
                java.time.Instant.parse(raw).toEpochMilli()
            } catch (_: Exception) {
                0L
            }
        } ?: 0L
        toddlerCooldownUntilMs = cooldownMs
    }

    fun clearAuthSession() {
        prefs.edit()
            .remove(KEY_AUTH_TOKEN)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_ROLE)
            .remove(KEY_PARENT_BACKUP_TOKEN)
            .remove(KEY_PARENT_BACKUP_EMAIL)
            .remove(KEY_PARENT_BACKUP_NAME)
            .remove(KEY_CACHED_CHILDREN_JSON)
            .remove(KEY_USER_AVATAR_URL)
            .remove(KEY_USER_GENDER)
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        return pin.trim() == parentPin
    }

    fun getUsedSecondsToday(): Int {
        checkAndResetDailyCounter()
        return prefs.getInt(KEY_USED_SECONDS_TODAY, 0)
    }

    fun addUsedWatchTime(seconds: Int) {
        checkAndResetDailyCounter()
        val current = getUsedSecondsToday()
        prefs.edit().putInt(KEY_USED_SECONDS_TODAY, current + seconds).apply()
    }

    fun isDailyLimitExceeded(): Boolean {
        if (dailyLimitMinutes <= 0) return false
        val usedMins = getUsedSecondsToday() / 60
        return usedMins >= dailyLimitMinutes
    }

    fun getRemainingMinutes(): Int {
        if (dailyLimitMinutes <= 0) return -1
        val remaining = dailyLimitMinutes - (getUsedSecondsToday() / 60)
        return if (remaining < 0) 0 else remaining
    }

    fun getRemainingSecondsToday(): Int {
        if (dailyLimitMinutes <= 0) return Int.MAX_VALUE
        val remaining = (dailyLimitMinutes * 60) - getUsedSecondsToday()
        return if (remaining < 0) 0 else remaining
    }

    private fun checkAndResetDailyCounter() {
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val lastDate = prefs.getString(KEY_LAST_USAGE_DATE, "")
        if (todayStr != lastDate) {
            prefs.edit()
                .putString(KEY_LAST_USAGE_DATE, todayStr)
                .putInt(KEY_USED_SECONDS_TODAY, 0)
                .apply()
        }
    }

    // Favorites
    fun getFavoriteIds(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
    }

    fun toggleFavorite(videoId: String): Boolean {
        val current = getFavoriteIds().toMutableSet()
        val isNowFav: Boolean
        if (current.contains(videoId)) {
            current.remove(videoId)
            isNowFav = false
        } else {
            current.add(videoId)
            isNowFav = true
        }
        prefs.edit().putStringSet(KEY_FAVORITES, current).apply()
        _favoriteIdsFlow.value = current.toSet()
        return isNowFav
    }

    fun isFavorite(videoId: String): Boolean {
        return getFavoriteIds().contains(videoId)
    }

    // History
    fun addToHistory(videoId: String) {
        val raw = prefs.getString(KEY_HISTORY, "") ?: ""
        val list = raw.split(",").filter { it.isNotBlank() && it != videoId }.toMutableList()
        list.add(0, videoId)
        val trimmed = list.take(50).joinToString(",")
        prefs.edit().putString(KEY_HISTORY, trimmed).apply()
    }

    fun getHistoryIds(): List<String> {
        val raw = prefs.getString(KEY_HISTORY, "") ?: ""
        return raw.split(",").filter { it.isNotBlank() }
    }

    // Kid Playlists / Library
    private val gson = Gson()

    fun getKidPlaylists(): List<KidPlaylist> {
        val json = prefs.getString(KEY_KID_PLAYLISTS, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<KidPlaylist>>() {}.type
            gson.fromJson<List<KidPlaylist>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveKidPlaylists(playlists: List<KidPlaylist>) {
        val json = gson.toJson(playlists)
        prefs.edit().putString(KEY_KID_PLAYLISTS, json).apply()
    }

    fun createKidPlaylist(title: String): KidPlaylist {
        val current = getKidPlaylists().toMutableList()
        val newPlaylist = KidPlaylist(
            id = "local_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            title = title.trim(),
            items = emptyList(),
            createdAt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).format(java.util.Date())
        )
        current.add(0, newPlaylist)
        saveKidPlaylists(current)
        return newPlaylist
    }

    fun addKidPlaylistItem(playlistId: String, item: AddKidPlaylistItemRequest): KidPlaylist? {
        val current = getKidPlaylists().toMutableList()
        val index = current.indexOfFirst { it.id == playlistId }
        if (index == -1) return null
        val target = current[index]
        if (target.items.any { it.key == item.key || (item.youtubeVideoId != null && it.youtubeVideoId == item.youtubeVideoId) || (item.videoId != null && it.videoId == item.videoId) }) {
            return target
        }
        val newItem = KidPlaylistItem(
            key = item.key.ifBlank { "item_${System.currentTimeMillis()}" },
            youtubeVideoId = item.youtubeVideoId,
            videoId = item.videoId,
            title = item.title,
            channelTitle = item.channelTitle,
            thumbnailUrl = item.thumbnailUrl,
            sourceType = item.sourceType,
            sourceUrl = item.sourceUrl,
            addedAt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).format(java.util.Date())
        )
        val updated = target.copy(items = target.items + newItem)
        current[index] = updated
        saveKidPlaylists(current)
        return updated
    }

    fun removeKidPlaylistItem(playlistId: String, itemKey: String): KidPlaylist? {
        val current = getKidPlaylists().toMutableList()
        val index = current.indexOfFirst { it.id == playlistId }
        if (index == -1) return null
        val target = current[index]
        val updated = target.copy(items = target.items.filter { it.key != itemKey && it.videoId != itemKey && it.youtubeVideoId != itemKey })
        current[index] = updated
        saveKidPlaylists(current)
        return updated
    }

    fun deleteKidPlaylist(playlistId: String): Boolean {
        val current = getKidPlaylists().toMutableList()
        val removed = current.removeAll { it.id == playlistId }
        if (removed) saveKidPlaylists(current)
        return removed
    }
}
