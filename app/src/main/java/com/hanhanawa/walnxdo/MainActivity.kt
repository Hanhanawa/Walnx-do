package com.hanhanawa.walnxdo

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.view.KeyEvent
import android.provider.Settings
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.LocalReduceMotion
import com.hanhanawa.walnxdo.data.forumNotificationOwner
import com.hanhanawa.walnxdo.data.forum.ForumRepository
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.login.BrowserCallbackActivity
import com.hanhanawa.walnxdo.data.login.ForumSessionStore
import com.hanhanawa.walnxdo.data.reactions.loadReactionImages
import com.hanhanawa.walnxdo.model.ComposerLimits
import com.hanhanawa.walnxdo.model.EmojiCatalog
import com.hanhanawa.walnxdo.ui.state.LocalComposerLimits
import com.hanhanawa.walnxdo.data.withAppLanguage
import com.hanhanawa.walnxdo.ui.component.LocalReactionImages
import com.hanhanawa.walnxdo.ui.component.LocalReactionSources
import com.hanhanawa.walnxdo.ui.component.LocalTimeOptions
import com.hanhanawa.walnxdo.ui.component.StartupHost
import com.hanhanawa.walnxdo.ui.component.TimeOptions
import com.hanhanawa.walnxdo.ui.component.markdown.LocalEmojiCatalogRevision
import com.hanhanawa.walnxdo.ui.navigation.WalnxDoNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.ForumViewModel
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.theme.WalnxDoTheme
import kotlin.math.roundToInt
import androidx.compose.runtime.mutableLongStateOf
import kotlinx.coroutines.launch

private class StartupViewModel(context: Context) : ViewModel() {
    var limits by mutableStateOf(ComposerLimits())
        private set
    var reactionSources by mutableStateOf<Set<String>?>(null)
        private set
    var emojiCatalogRevision by mutableLongStateOf(EmojiCatalog.revision)
        private set
    val reactionImages = mutableStateMapOf<String, Bitmap?>()

    init {
        viewModelScope.launch {
            loadReactionImages(
                context,
                onSettings = { limits = it },
                onSources = { reactionSources = it },
                onImage = { id, bitmap -> reactionImages[id] = bitmap },
            )
        }
        viewModelScope.launch {
            when (val result = ForumRepository(null).emojiSources()) {
                is ForumResult.Success -> {
                    EmojiCatalog.replace(result.value)
                    emojiCatalogRevision = EmojiCatalog.revision
                }
                is ForumResult.Failure -> Unit
            }
        }
    }
}

internal class AppMotionScale : MotionDurationScale {
    var systemScale by mutableFloatStateOf(1f)
    var reduced by mutableStateOf(false)

    override val scaleFactor: Float
        get() {
            val speed = AppPreferences.animationSpeed
            if (reduced || speed == 0f) return 0f
            return systemScale / speed
        }
}

class MainActivity : ComponentActivity() {
    private var notificationOwner by mutableStateOf<Long?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        notificationOwner = intent.forumNotificationOwner()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppPreferences.refreshLanguage(this)
    }

    override fun onResume() {
        super.onResume()
        AppPreferences.refreshLanguage(this)
    }

    // Block the physical Back key without intercepting predictive back.
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        (keyCode == KeyEvent.KEYCODE_BACK && AppPreferences.blockBackKey) || super.onKeyDown(keyCode, event)

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        (keyCode == KeyEvent.KEYCODE_BACK && AppPreferences.blockBackKey) || super.onKeyUp(keyCode, event)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        BrowserCallbackActivity.resetIfIdle(applicationContext)
        AppPreferences.initialize(applicationContext)
        if (savedInstanceState == null) notificationOwner = intent.forumNotificationOwner()
        val motion = AppMotionScale()
        val parent = window.decorView.createLifecycleAwareWindowRecomposer(motion, lifecycle)
        setContent(parent = parent) {
            DisposableEffect(motion) {
                val key = Settings.Global.ANIMATOR_DURATION_SCALE
                val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        motion.systemScale = Settings.Global.getFloat(contentResolver, key, 1f)
                    }
                }
                contentResolver.registerContentObserver(Settings.Global.getUriFor(key), false, observer)
                observer.onChange(false)
                onDispose { contentResolver.unregisterContentObserver(observer) }
            }
            val startup = viewModel { StartupViewModel(application) }
            val forum = viewModel { ForumViewModel(ForumSessionStore(application)) }
            val baseConfiguration = LocalConfiguration.current
            val languageTag = AppPreferences.languageTag
            val appContext = remember(languageTag) { withAppLanguage(languageTag) }
            val baseDensity = LocalDensity.current
            val scale = AppPreferences.appliedUiScale
            val appliedDensity = remember(baseDensity, scale) {
                Density(baseDensity.density * scale, baseDensity.fontScale)
            }
            val windowSize = LocalWindowInfo.current.containerSize
            val shape = AppPreferences.screenShape
            val appliedConfiguration = remember(baseConfiguration, appContext, appliedDensity, windowSize, shape) {
                Configuration(baseConfiguration).apply {
                    setLocales(appContext.resources.configuration.locales)
                    // Wear M3 reads screen dimensions from Configuration, not LocalDensity.
                    screenWidthDp = (windowSize.width / appliedDensity.density).roundToInt()
                    screenHeightDp = (windowSize.height / appliedDensity.density).roundToInt()
                    smallestScreenWidthDp = (baseConfiguration.smallestScreenWidthDp / scale).roundToInt()
                    densityDpi = (appliedDensity.density * android.util.DisplayMetrics.DENSITY_DEFAULT).roundToInt()
                    if (shape != "auto") {
                        screenLayout = (screenLayout and Configuration.SCREENLAYOUT_ROUND_MASK.inv()) or
                            if (shape == "round") Configuration.SCREENLAYOUT_ROUND_YES
                            else Configuration.SCREENLAYOUT_ROUND_NO
                    }
                }
            }
            val themeSettings = AppPreferences.themeSettings
            val reduceMotion = LocalReduceMotion.current || motion.systemScale == 0f || AppPreferences.animationSpeed == 0f
            val keepScreenOn = AppPreferences.keepScreenOn
            SideEffect {
                motion.reduced = reduceMotion
                val keepOn = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                window.setFlags(if (keepScreenOn) keepOn else 0, keepOn)
            }
            CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
                WalnxDoTheme(settings = themeSettings) {
                    CompositionLocalProvider(
                        LocalReactionImages provides startup.reactionImages,
                        LocalReactionSources provides startup.reactionSources,
                        LocalEmojiCatalogRevision provides startup.emojiCatalogRevision,
                        LocalComposerLimits provides startup.limits,
                        LocalContext provides appContext,
                        LocalConfiguration provides appliedConfiguration,
                        LocalDensity provides appliedDensity,
                        LocalTimeOptions provides TimeOptions(AppPreferences.timeDisplay, AppPreferences.immersiveTime),
                    ) {
                        StartupHost(
                            onboarding = !AppPreferences.onboardingCompleted,
                            ready = { !forum.initializing && !forum.site.loading && !forum.feed.pageLoading(LocalForumStore.topics.isNotEmpty()) },
                        ) { entrance ->
                            WalnxDoNavigation(
                                forum = forum,
                                themeSettings = themeSettings,
                                welcomeEntrance = entrance,
                                notificationOwner = notificationOwner,
                                onNotificationHandled = { notificationOwner = null },
                                onThemeSettingsChanged = AppPreferences::changeTheme,
                            )
                        }
                    }
                }
            }
        }
    }
}
