package com.hanhanawa.walnxdo

import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.hanhanawa.walnxdo.data.reactions.loadReactionImages
import com.hanhanawa.walnxdo.data.withAppLanguage
import com.hanhanawa.walnxdo.ui.component.LocalReactionImages
import com.hanhanawa.walnxdo.ui.component.LocalTimeOptions
import com.hanhanawa.walnxdo.ui.component.StartupHost
import com.hanhanawa.walnxdo.ui.component.TimeOptions
import com.hanhanawa.walnxdo.ui.navigation.WalnxDoNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.theme.PaletteStyle
import com.hanhanawa.walnxdo.ui.theme.ThemeSettings
import com.hanhanawa.walnxdo.ui.theme.WalnxDoTheme
import com.hanhanawa.walnxdo.ui.theme.coerceCompatibleWith
import com.materialkolor.dynamiccolor.ColorSpec
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private class StartupViewModel(cacheDir: File) : ViewModel() {
    var reactionImages by mutableStateOf(emptyMap<String, Bitmap?>())
        private set

    init {
        AppPreferences.appliedUiScale = AppPreferences.uiScale
        viewModelScope.launch { reactionImages = loadReactionImages(cacheDir) }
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
        AppPreferences.initialize(applicationContext)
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
            val startup = viewModel { StartupViewModel(application.cacheDir) }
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
            var dynamicColor by rememberSaveable { mutableStateOf(true) }
            var highContrast by rememberSaveable { mutableStateOf(false) }
            var themeSeed by rememberSaveable { mutableIntStateOf(com.hanhanawa.walnxdo.ui.theme.DefaultSeedColor) }
            var paletteName by rememberSaveable { mutableStateOf(PaletteStyle.TonalSpot.name) }
            var colorSpecName by rememberSaveable { mutableStateOf(ColorSpec.SpecVersion.SPEC_2021.name) }
            val paletteStyle = PaletteStyle.entries.firstOrNull { it.name == paletteName } ?: PaletteStyle.TonalSpot
            val colorSpec = ColorSpec.SpecVersion.entries.firstOrNull { it.name == colorSpecName } ?: ColorSpec.SpecVersion.SPEC_2021
            val themeSettings = ThemeSettings(
                dynamicColor = dynamicColor,
                highContrast = highContrast,
                seedColor = themeSeed,
                paletteStyle = paletteStyle.coerceCompatibleWith(colorSpec),
                colorSpec = colorSpec,
            )

            val reduceMotion = LocalReduceMotion.current || motion.systemScale == 0f || AppPreferences.animationSpeed == 0f
            val keepScreenOn = AppPreferences.keepScreenOn
            SideEffect {
                motion.reduced = reduceMotion
                val keepOn = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                window.setFlags(if (keepScreenOn) keepOn else 0, keepOn)
            }
            WalnxDoTheme(settings = themeSettings) {
                CompositionLocalProvider(
                    LocalReactionImages provides startup.reactionImages,
                    LocalContext provides appContext,
                    LocalConfiguration provides appliedConfiguration,
                    LocalDensity provides appliedDensity,
                    LocalReduceMotion provides reduceMotion,
                    LocalTimeOptions provides TimeOptions(AppPreferences.timeDisplay, AppPreferences.immersiveTime),
                ) {
                    StartupHost(onboarding = !AppPreferences.onboardingCompleted) { entrance ->
                        WalnxDoNavigation(
                            themeSettings = themeSettings,
                            welcomeEntrance = entrance,
                            onThemeSettingsChanged = { settings ->
                                dynamicColor = settings.dynamicColor
                                highContrast = settings.highContrast
                                themeSeed = settings.seedColor
                                paletteName = settings.paletteStyle.coerceCompatibleWith(settings.colorSpec).name
                                colorSpecName = settings.colorSpec.name
                            },
                        )
                    }
                }
            }
        }
    }
}
