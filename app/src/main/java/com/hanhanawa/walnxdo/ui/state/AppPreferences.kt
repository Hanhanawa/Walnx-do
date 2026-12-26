package com.hanhanawa.walnxdo.ui.state

import androidx.core.content.edit
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hanhanawa.walnxdo.data.SystemLanguage
import com.hanhanawa.walnxdo.data.appLanguageTag
import com.hanhanawa.walnxdo.data.applyAppLanguage
import com.hanhanawa.walnxdo.data.startupPreferences

// Store stable keys, never translated labels.
object PrefValues {
    const val WidthAdaptive = "adaptive"
    const val WidthNarrow = "narrow"
    const val WidthFull = "full"
    const val DensityCompact = "compact"
    const val DensityComfort = "comfort"
    const val DensityLoose = "loose"
    const val FontSmall = "small"
    const val FontStandard = "standard"
    const val FontLarge = "large"
    const val FontExtraLarge = "xlarge"
    const val LineCompact = "compact"
    const val LineComfort = "comfort"
    const val LineLoose = "loose"
    const val CodeWrap = "wrap"
    const val CodeScroll = "scroll"
    const val CodeFold = "fold"
    const val TableGrid = "grid"
    const val TableMinimal = "minimal"
    const val QuoteLine = "line"
    const val QuoteCard = "card"
    const val LinkUnderline = "underline"
    const val TableWide = "wide"
    const val DefaultCategoryAll = "all"
    const val SortLatest = "latest"
    const val SortNewReplies = "new_replies"
    const val SortUnread = "unread"
}

object AppPreferences {
    private lateinit var startupPreferences: SharedPreferences

    fun initialize(context: Context) {
        startupPreferences = context.startupPreferences
        onboardingCompleted = startupPreferences.getBoolean(OnboardingCompletedKey, false)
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

    // Reading
    var fontSize by mutableStateOf(PrefValues.FontStandard)
    var lineHeight by mutableStateOf(PrefValues.LineComfort)
    var contentWidth by mutableStateOf(PrefValues.WidthAdaptive)
    var codeStyle by mutableStateOf(PrefValues.CodeWrap)
    var codeFoldLines by mutableIntStateOf(12)
    var tableStyle by mutableStateOf(PrefValues.TableGrid)
    var tableWidth by mutableStateOf(PrefValues.WidthAdaptive)
    var collapseLongPosts by mutableStateOf(true)
    var longPostLines by mutableIntStateOf(5)
    var foldCode by mutableStateOf(false)
    var showImages by mutableStateOf(true)
    var showSignature by mutableStateOf(true)
    var showPostActions by mutableStateOf(true)

    // Post layout
    var contentDensity by mutableStateOf(PrefValues.DensityComfort)
    var showAvatars by mutableStateOf(true)
    var showBadges by mutableStateOf(true)
    var showUserTitle by mutableStateOf(true)
    var quoteStyle by mutableStateOf(PrefValues.QuoteLine)
    var linkStyle by mutableStateOf(PrefValues.LinkUnderline)

    fun resetReading() {
        fontSize = PrefValues.FontStandard
        lineHeight = PrefValues.LineComfort
        contentWidth = PrefValues.WidthAdaptive
        codeStyle = PrefValues.CodeWrap
        codeFoldLines = 12
        tableStyle = PrefValues.TableGrid
        tableWidth = PrefValues.WidthAdaptive
        collapseLongPosts = true
        longPostLines = 5
        foldCode = false
        showImages = true
        showSignature = true
        showPostActions = true
        contentDensity = PrefValues.DensityComfort
        showAvatars = true
        showBadges = true
        showUserTitle = true
        quoteStyle = PrefValues.QuoteLine
        statusPrompt = true
    }

    // General and privacy
    var defaultCategory by mutableStateOf(PrefValues.DefaultCategoryAll)
    var restoreLastPage by mutableStateOf(true)
    var tapStatusToTop by mutableStateOf(true)
    var longPressPreview by mutableStateOf(true)
    var clipboardLink by mutableStateOf(true)
    var crashReport by mutableStateOf(false)
    var anonymousShare by mutableStateOf(false)
    var autoFillLogin by mutableStateOf(true)

    // Display and touch
    var timeDisplay by mutableStateOf("time")
    var immersiveTime by mutableStateOf(false)
    var languageTag by mutableStateOf(SystemLanguage)
        private set
    var animationSpeed by mutableFloatStateOf(1f)
    val uiScaleRange = 0.75f..1.35f
    const val UiScaleSteps = 11 // 0.05 increments, excluding the endpoints.
    var uiScale by mutableFloatStateOf(1f)
    var appliedUiScale by mutableFloatStateOf(1f)
    var keepScreenOn by mutableStateOf(false)
    var longPressHaptics by mutableStateOf(true)
    var blockBackKey by mutableStateOf(false)
    var disableSwipeBack by mutableStateOf(false)
    var screenShape by mutableStateOf("auto")

    // Content filters
    var keywordFilterEnabled by mutableStateOf(false)
    val keywords = mutableStateListOf<String>()
    var blockUsersEnabled by mutableStateOf(false)
    val blockedUsers = mutableStateListOf<String>()
    var showFilterPrompt by mutableStateOf(true)
    var wholeWordMatch by mutableStateOf(false)
    var filterReplies by mutableStateOf(true)
    var statusPrompt by mutableStateOf(true)

    fun addKeyword(value: String): Boolean {
        val text = value.trim()
        if (text.isEmpty() || keywords.any { it.equals(text, ignoreCase = true) }) return false
        keywords.add(text)
        return true
    }

    fun keywordMatches(text: String): Boolean {
        if (!keywordFilterEnabled) return false
        val lower = text.lowercase()
        return keywords.any { keyword ->
            val k = keyword.trim().lowercase()
            if (k.isEmpty()) return@any false
            if (wholeWordMatch && k.all { it.code < 128 }) {
                Regex("(?<![a-z0-9_])${Regex.escape(k)}(?![a-z0-9_])").containsMatchIn(lower)
            } else {
                lower.contains(k)
            }
        }
    }

    fun isTopicFiltered(title: String, author: String, content: String = ""): Boolean {
        if (blockUsersEnabled && isBlockedUser(author)) return true
        return keywordMatches(title + "\n" + content)
    }

    fun isPostFiltered(author: String, content: String): Boolean {
        if (!filterReplies) return false
        if (blockUsersEnabled && isBlockedUser(author)) return true
        return keywordMatches(content)
    }

    fun isBlockedUser(author: String): Boolean =
        blockedUsers.any { it.equals(author, ignoreCase = true) }

    // Blocking a user must not change the reply filter setting.
    fun setUserBlocked(author: String, blocked: Boolean) {
        if (blocked) {
            addBlockedUser(author)
            blockUsersEnabled = true
        } else {
            blockedUsers.removeAll { it.equals(author, ignoreCase = true) }
        }
    }

    fun addBlockedUser(value: String): Boolean {
        val text = value.trim().trimStart('@')
        if (text.isEmpty() || isBlockedUser(text)) return false
        blockedUsers.add(text)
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
    var fcmEnabled by mutableStateOf(true)
    var systemNotificationLevel by mutableStateOf("all")
    var notificationSound by mutableStateOf(true)
    var notificationVibration by mutableStateOf(true)
    var notificationPreview by mutableStateOf(false)
    var notificationBadge by mutableStateOf(true)

}

private const val OnboardingCompletedKey = "onboarding_completed"
