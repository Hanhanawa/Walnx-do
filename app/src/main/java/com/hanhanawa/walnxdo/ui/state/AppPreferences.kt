package com.hanhanawa.walnxdo.ui.state

import androidx.core.content.edit
import androidx.compose.runtime.mutableFloatStateOf
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hanhanawa.walnxdo.data.SystemLanguage
import com.hanhanawa.walnxdo.data.appLanguageTag
import com.hanhanawa.walnxdo.data.applyAppLanguage
import com.hanhanawa.walnxdo.data.startupPreferences
import com.hanhanawa.walnxdo.ui.theme.PaletteStyle
import com.hanhanawa.walnxdo.ui.theme.ThemeSettings
import com.hanhanawa.walnxdo.ui.theme.coerceCompatibleWith
import com.hanhanawa.walnxdo.ui.theme.supportedColorSpecs
import com.hanhanawa.walnxdo.ui.theme.themePrimaryColor
import com.materialkolor.dynamiccolor.ColorSpec
import java.util.UUID
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import kotlinx.serialization.json.Json

// Store stable keys, never translated labels.
object PrefValues {
    const val DefaultCategoryAll = "all"
    const val SortLatest = "latest"
    const val SortNewReplies = "new_replies"
    const val SortUnread = "unread"
}

internal data class ReadingPosition(
    val topicId: Long,
    val postId: Long,
    val offset: Int,
    val top: Int,
    val reopen: Boolean = true,
)

object AppPreferences {
    private lateinit var startupPreferences: SharedPreferences
    private val switches = mutableListOf<Switch>()

    private class Switch(val key: String, val initial: Boolean = false) : ReadWriteProperty<AppPreferences, Boolean> {
        var checked by mutableStateOf(initial)

        init {
            switches.add(this)
        }

        override fun getValue(thisRef: AppPreferences, property: KProperty<*>) = checked

        override fun setValue(thisRef: AppPreferences, property: KProperty<*>, value: Boolean) {
            checked = value
            startupPreferences.edit { putBoolean(key, value) }
        }
    }

    fun initialize(context: Context) {
        startupPreferences = context.startupPreferences
        for (setting in switches) setting.checked = startupPreferences.getBoolean(setting.key, setting.initial)
        savedTimeDisplay = startupPreferences.getString("time_display", null) ?: "time"
        savedSpeed = startupPreferences.getFloat("animation_speed", 1f)
        savedScale = startupPreferences.getFloat("ui_scale", 1f).coerceIn(uiScaleRange)
        uiScale = savedScale
        keywords.clear()
        keywords.addAll(Json.decodeFromString<List<String>>(startupPreferences.getString("keywords", null) ?: "[]"))
        blockedUsers.clear()
        blockedUsers.addAll(Json.decodeFromString<List<String>>(startupPreferences.getString("blocked_users", null) ?: "[]"))
        refreshLanguage(context)
        val specName = startupPreferences.getString("color_spec", null)
        val paletteName = startupPreferences.getString("palette_style", null)
        val spec = supportedColorSpecs.firstOrNull { it.name == specName } ?: ColorSpec.SpecVersion.SPEC_2021
        val palette = PaletteStyle.entries.firstOrNull { it.name == paletteName } ?: PaletteStyle.TonalSpot
        themeSettings = ThemeSettings(
            dynamicColor = startupPreferences.getBoolean("dynamic_color", true),
            highContrast = startupPreferences.getBoolean("high_contrast", false),
            seedColor = startupPreferences.getInt("theme_seed_color", context.themePrimaryColor()),
            paletteStyle = palette.coerceCompatibleWith(spec),
            colorSpec = spec,
        )
        savedShape = startupPreferences.getString("screen_shape", "auto") ?: "auto"
        onboardingCompleted = startupPreferences.getBoolean(OnboardingCompletedKey, false)
        marqueeEnabled = startupPreferences.getBoolean(MarqueeEnabledKey, true)
        restoreLastPage = startupPreferences.getBoolean(RestoreLastPageKey, true)
        selectReader(LocalForumStore.currentUser?.id)
        longPressHaptics = startupPreferences.getBoolean(LongPressHapticsKey, true)
        clipboardLink = startupPreferences.getBoolean(ClipboardLinkKey, false)
        anonymousShare = startupPreferences.getBoolean(AnonymousShareKey, false)
        autoFillLogin = startupPreferences.getBoolean(AutoFillLoginKey, true)
        crashReport = startupPreferences.getBoolean(CrashReportKey, false)
        crashReportSince = startupPreferences.getLong(CrashReportSinceKey, 0L)
        systemNotificationsEnabled = startupPreferences.getBoolean(SystemNotificationsKey, false)
        val level = startupPreferences.getString(SystemLevelKey, null)
        systemNotificationLevel = SystemNotificationLevel.entries.firstOrNull { it.key == level } ?: SystemNotificationLevel.All
    }

    fun refreshLanguage(context: Context) {
        languageTag = context.appLanguageTag()
    }

    fun changeLanguage(context: Context, tag: String) {
        if (languageTag == tag) return
        context.applyAppLanguage(tag)
        languageTag = tag
    }

    fun markOnboardingCompleted() {
        onboardingCompleted = true
        startupPreferences.edit { putBoolean(OnboardingCompletedKey, true) }
    }

    val loggedIn get() = LocalForumStore.currentUser != null

    internal val deviceClientId: String by lazy {
        startupPreferences.getString("device_client_id", null) ?: UUID.randomUUID().toString().also { id ->
            startupPreferences.edit { putString("device_client_id", id) }
        }
    }

    // Display
    var marqueeEnabled by mutableStateOf(true)
        private set

    fun changeMarquee(enabled: Boolean) {
        marqueeEnabled = enabled
        startupPreferences.edit { putBoolean(MarqueeEnabledKey, enabled) }
    }

    // General and privacy
    var defaultCategory by mutableStateOf(PrefValues.DefaultCategoryAll)
        private set

    fun changeDefaultCategory(value: String) {
        defaultCategory = value
        startupPreferences.edit { putString(defaultCategoryKey, value) }
    }

    var restoreLastPage by mutableStateOf(true)
        private set
    var tapStatusToTop by Switch("tap_status_to_top", true)
    var clipboardLink by mutableStateOf(false)
        private set
    var crashReport by mutableStateOf(false)
        private set
    var anonymousShare by mutableStateOf(false)
        private set
    var autoFillLogin by mutableStateOf(true)
        private set

    internal var crashReportSince = 0L
        private set

    private var readingOwner: Long? = null
    private var lastPosition: ReadingPosition? = null
    private val readingKey get() = ReadingPositionKey + (readingOwner?.toString() ?: "guest")
    private val defaultCategoryKey get() = "default_category:" + (readingOwner?.toString() ?: "guest")

    internal var hiddenVisits: Set<Long> = emptySet()
        private set

    internal fun saveHiddenVisits(ids: Set<Long>) {
        val owner = readingOwner ?: return
        hiddenVisits = ids
        startupPreferences.edit { putStringSet("hidden_visits:$owner", ids.mapTo(mutableSetOf()) { it.toString() }) }
    }

    internal fun selectReader(accountId: Long?) {
        readingOwner = accountId
        lastPosition = null
        hiddenVisits = emptySet()
        if (!::startupPreferences.isInitialized) return
        defaultCategory = startupPreferences.getString(defaultCategoryKey, null) ?: PrefValues.DefaultCategoryAll
        if (accountId != null) {
            hiddenVisits = startupPreferences.getStringSet("hidden_visits:$accountId", null).orEmpty()
                .mapNotNullTo(mutableSetOf()) { it.toLongOrNull() }
        }
        if (!restoreLastPage) return
        val fields = startupPreferences.getString(readingKey, null)?.split(':') ?: return
        if (fields.size != 5) return
        lastPosition = ReadingPosition(
            topicId = fields[0].toLongOrNull()?.takeIf { it > 0 } ?: return,
            postId = fields[1].toLongOrNull()?.takeIf { it > 0 } ?: return,
            offset = fields[2].toIntOrNull() ?: return,
            top = fields[3].toIntOrNull() ?: return,
            reopen = fields[4] == "true",
        )
    }

    internal fun readingPosition(accountId: Long?): ReadingPosition? =
        lastPosition.takeIf { restoreLastPage && readingOwner == accountId }

    internal fun saveReadingPosition(accountId: Long?, position: ReadingPosition?) {
        if (!restoreLastPage || readingOwner != accountId || !::startupPreferences.isInitialized || position == lastPosition) return
        lastPosition = position
        val record = position?.run { "$topicId:$postId:$offset:$top:$reopen" }
        startupPreferences.edit { putString(readingKey, record) }
    }

    fun changeRestoreLastPage(enabled: Boolean) {
        restoreLastPage = enabled
        startupPreferences.edit {
            putBoolean(RestoreLastPageKey, enabled)
            if (!enabled) {
                lastPosition = null
                startupPreferences.all.keys.filter { it.startsWith(ReadingPositionKey) }.forEach { remove(it) }
            }
        }
    }

    fun changeClipboardLink(enabled: Boolean) {
        clipboardLink = enabled
        startupPreferences.edit { putBoolean(ClipboardLinkKey, enabled) }
    }

    fun changeAnonymousShare(enabled: Boolean) {
        anonymousShare = enabled
        startupPreferences.edit { putBoolean(AnonymousShareKey, enabled) }
    }

    fun changeAutoFillLogin(enabled: Boolean) {
        autoFillLogin = enabled
        startupPreferences.edit { putBoolean(AutoFillLoginKey, enabled) }
    }

    fun changeCrashReport(enabled: Boolean) {
        crashReport = enabled
        crashReportSince = if (enabled) System.currentTimeMillis() else 0L
        startupPreferences.edit {
            putBoolean(CrashReportKey, enabled)
            if (enabled) putLong(CrashReportSinceKey, crashReportSince) else remove(CrashReportSinceKey)
        }
    }

    // Theme
    var themeSettings by mutableStateOf(ThemeSettings())
        private set

    fun changeTheme(settings: ThemeSettings) {
        themeSettings = settings
        startupPreferences.edit {
            putBoolean("dynamic_color", settings.dynamicColor)
            putBoolean("high_contrast", settings.highContrast)
            putInt("theme_seed_color", settings.seedColor)
            putString("palette_style", settings.paletteStyle.name)
            putString("color_spec", settings.colorSpec.name)
        }
    }

    // Display and touch
    private var savedTimeDisplay by mutableStateOf("time")
    var timeDisplay: String
        get() = savedTimeDisplay
        set(value) {
            savedTimeDisplay = value
            startupPreferences.edit { putString("time_display", value) }
        }
    var immersiveTime by Switch("immersive_time")
    var languageTag by mutableStateOf(SystemLanguage)
        private set
    private var savedSpeed by mutableFloatStateOf(1f)
    var animationSpeed: Float
        get() = savedSpeed
        set(value) {
            savedSpeed = value
            startupPreferences.edit { putFloat("animation_speed", value) }
        }
    val uiScaleRange = 0.75f..1.35f
    const val UiScaleSteps = 11 // 0.05 increments, excluding the endpoints.
    var uiScale by mutableFloatStateOf(1f)
    private var savedScale by mutableFloatStateOf(1f)
    var appliedUiScale: Float
        get() = savedScale
        set(value) {
            savedScale = value
            startupPreferences.edit { putFloat("ui_scale", value) }
        }
    var keepScreenOn by Switch("keep_screen_on")
    var longPressHaptics by mutableStateOf(true)
        private set
    var blockBackKey by Switch("block_back_key")
    var disableSwipeBack by Switch("disable_swipe_back")
    private var savedShape by mutableStateOf("auto")
    var screenShape: String
        get() = savedShape
        set(value) {
            savedShape = value
            startupPreferences.edit { putString("screen_shape", value) }
        }

    fun changeLongPressHaptics(enabled: Boolean) {
        longPressHaptics = enabled
        startupPreferences.edit { putBoolean(LongPressHapticsKey, enabled) }
    }

    // Content filters
    var keywordFilterEnabled by Switch("keyword_filter_enabled")
    val keywords = mutableStateListOf<String>()
    var blockUsersEnabled by Switch("block_users_enabled")
    val blockedUsers = mutableStateListOf<String>()
    internal val ignoredUsers = mutableStateListOf<String>()
    var showFilterPrompt by Switch("show_filter_prompt", true)
    var wholeWordMatch by Switch("whole_word_match")
    var filterReplies by Switch("filter_replies", true)

    internal fun editRules(users: Boolean, edit: MutableList<String>.() -> Unit) {
        val rules = if (users) blockedUsers else keywords
        rules.edit()
        startupPreferences.edit {
            putString(if (users) "blocked_users" else "keywords", Json.encodeToString(rules.toList()))
        }
    }

    fun addKeyword(value: String): Boolean {
        val text = value.trim()
        if (text.isEmpty() || keywords.any { it.equals(text, ignoreCase = true) }) return false
        editRules(users = false) { add(text) }
        return true
    }

    private val keywordMatchers by derivedStateOf {
        val wholeWord = wholeWordMatch
        keywords.mapNotNull { keyword ->
            val term = keyword.trim().lowercase()
            when {
                term.isEmpty() -> null
                wholeWord && term.all { it.code < 128 } ->
                    Regex("(?<![a-z0-9_])${Regex.escape(term)}(?![a-z0-9_])")::containsMatchIn
                else -> { text: String -> text.contains(term) }
            }
        }
    }

    fun keywordMatches(text: String): Boolean {
        if (!keywordFilterEnabled) return false
        val matchers = keywordMatchers
        if (matchers.isEmpty()) return false
        val lower = text.lowercase()
        return matchers.any { it(lower) }
    }

    internal val filteredAuthors by derivedStateOf {
        val names = ignoredUsers.toSortedSet(String.CASE_INSENSITIVE_ORDER)
        if (blockUsersEnabled) names.addAll(blockedUsers)
        names
    }

    internal fun isAuthorFiltered(author: String): Boolean = author in filteredAuthors

    fun isTopicFiltered(title: String, author: String, content: String = ""): Boolean =
        isAuthorFiltered(author) || keywordFilterEnabled && keywordMatches(title + "\n" + content)

    fun isPostFiltered(author: String, content: String): Boolean =
        filterReplies && (isAuthorFiltered(author) || keywordMatches(content))

    fun isBlockedUser(author: String): Boolean =
        blockedUsers.any { it.equals(author, true) } || ignoredUsers.any { it.equals(author, true) }

    // Blocking a user must not change the reply filter setting.
    fun setUserBlocked(author: String, blocked: Boolean) {
        if (blocked) {
            addBlockedUser(author)
            blockUsersEnabled = true
        } else {
            editRules(users = true) { removeAll { it.equals(author, ignoreCase = true) } }
        }
    }

    fun addBlockedUser(value: String): Boolean {
        val text = value.trim().trimStart('@')
        if (text.isEmpty() || isBlockedUser(text)) return false
        editRules(users = true) { add(text) }
        return true
    }

    // Onboarding
    var onboardingCompleted by mutableStateOf(false)
        private set

    // Feed
    var homeFeedSort by mutableStateOf(PrefValues.SortLatest)
    var homeFeedTag by mutableStateOf("")

    // Notifications
    var notificationShowUnreadCount by mutableStateOf(true)
    var systemNotificationsEnabled by mutableStateOf(false)
        private set
    internal var systemNotificationLevel by mutableStateOf(SystemNotificationLevel.All)
        private set

    fun changeSystemNotifications(enabled: Boolean) {
        systemNotificationsEnabled = enabled
        startupPreferences.edit { putBoolean(SystemNotificationsKey, enabled) }
    }

    internal fun changeNotificationLevel(level: SystemNotificationLevel) {
        systemNotificationLevel = level
        startupPreferences.edit { putString(SystemLevelKey, level.key) }
    }
}

private const val OnboardingCompletedKey = "onboarding_completed"
private const val MarqueeEnabledKey = "marquee_enabled"
private const val RestoreLastPageKey = "restore_last_page"
private const val ReadingPositionKey = "reading_position:"
private const val LongPressHapticsKey = "long_press_haptics"
private const val ClipboardLinkKey = "clipboard_link"
private const val AnonymousShareKey = "anonymous_share"
private const val AutoFillLoginKey = "auto_fill_login"
private const val CrashReportKey = "crash_report"
private const val CrashReportSinceKey = "crash_report_since"
private const val SystemNotificationsKey = "system_notifications_enabled"
private const val SystemLevelKey = "system_notification_level"
