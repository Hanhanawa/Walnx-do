package com.hanhanawa.walnxdo.ui.screen.login

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.login.BrowserGrant
import com.hanhanawa.walnxdo.data.login.PasswordLogin
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.PageFooterButton
import com.hanhanawa.walnxdo.ui.component.RefreshItem
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.ScreenListDefaults
import com.hanhanawa.walnxdo.ui.component.StartupBrand
import com.hanhanawa.walnxdo.ui.component.WelcomeEntrance
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import kotlin.math.roundToInt

private enum class OnboardingStep {
    Welcome,
    ScreenSize,
    Login,
}

private data class ScreenShapeOption(
    val value: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val screenShapeOptions = listOf(
    ScreenShapeOption("auto", R.string.onboarding_screen_shape_auto, Icons.Rounded.Sync),
    ScreenShapeOption("round", R.string.onboarding_screen_shape_round, Icons.Rounded.Watch),
    ScreenShapeOption("square", R.string.onboarding_screen_shape_square, Icons.Rounded.CropSquare),
)

@Composable
internal fun OnboardingScreen(
    onFinish: () -> Unit,
    onSignIn: suspend (String) -> ForumFailure?,
    onPassword: suspend (PasswordLogin) -> ForumResult.Failure?,
    onAuthorize: suspend (BrowserGrant) -> ForumFailure?,
    welcomeEntrance: WelcomeEntrance? = null,
) {
    var stepName by rememberSaveable { mutableStateOf(OnboardingStep.Welcome.name) }
    val step = OnboardingStep.valueOf(stepName)

    val reduceMotion = LocalReduceMotion.current
    val pages = remember { SeekableTransitionState(step) }
    val transition = rememberTransition(pages, label = "onboarding")
    LaunchedEffect(step, reduceMotion) {
        if (reduceMotion) return@LaunchedEffect pages.snapTo(step)
        if (pages.currentState == step) return@LaunchedEffect
        // Measure the incoming list before sliding.
        pages.seekTo(0f, step)
        withFrameNanos { }
        pages.animateTo(step)
    }
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    transition.AnimatedContent(
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val enter = slideInHorizontally(spatialSpec) { it }
            val exit = slideOutHorizontally(spatialSpec) { -it }
            (enter togetherWith exit).using(null)
        },
    ) { page ->
        when (page) {
            OnboardingStep.Welcome -> {
                OnboardingWelcomePage(welcomeEntrance) {
                    welcomeEntrance?.finish()
                    stepName = OnboardingStep.ScreenSize.name
                }
            }

            OnboardingStep.ScreenSize -> {
                OnboardingScreenShapePage(onNext = { stepName = OnboardingStep.Login.name })
            }

            OnboardingStep.Login -> {
                LoginScreen(
                    onSkip = onFinish,
                    onSignIn = onSignIn,
                    onPassword = onPassword,
                    onAuthorize = onAuthorize,
                    onSignedIn = onFinish,
                )
            }
        }
    }
}

@Composable
private fun OnboardingWelcomePage(entrance: WelcomeEntrance?, onNext: () -> Unit) {
    ScreenScaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        timeText = {},
    ) {
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                StartupBrand(iconDescription = stringResource(R.string.onboarding_app_icon_description))
                val nextDescription = stringResource(R.string.onboarding_next)
                val buttonModifier = Modifier.welcomeButtonEntrance(entrance)
                val next = Icons.AutoMirrored.Rounded.ArrowForward
                if (LocalConfiguration.current.isScreenRound) {
                    EdgeButton(onClick = onNext, modifier = buttonModifier) {
                        Icon(next, contentDescription = nextDescription)
                    }
                    return@Layout
                }
                PageFooterButton(
                    onClick = onNext,
                    modifier = buttonModifier.padding(bottom = 4.dp),
                    icon = next,
                    contentDescription = nextDescription,
                )
            },
        ) { items, constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val brand = items[0].measure(loose)
            val button = items[1].measure(loose)
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val centered = (height - brand.height) / 2
            val shift = (button.height + 10.dp.roundToPx() - centered).coerceIn(0, centered)
            layout(width, height) {
                val progress = entrance?.buttonProgress?.value ?: 1f
                brand.place((width - brand.width) / 2, centered - (shift * progress).roundToInt())
                button.place((width - button.width) / 2, height - button.height)
            }
        }
    }
}

private fun Modifier.welcomeButtonEntrance(entrance: WelcomeEntrance?): Modifier {
    if (entrance == null) return this
    return graphicsLayer {
        val progress = entrance.buttonProgress.value
        alpha = progress
        scaleX = lerp(0.88f, 1f, progress)
        scaleY = scaleX
        translationY = 4.dp.toPx() * (1f - progress)
    }
}

@Composable
private fun OnboardingScreenShapePage(onNext: () -> Unit) {
    // Defer reflow until confirmation.
    var selectedShape by rememberSaveable { mutableStateOf(AppPreferences.screenShape) }
    ScreenList(
        pageTitle = null,
        onConfirm = {
            AppPreferences.screenShape = selectedShape
            onNext()
        },
        confirmIcon = Icons.AutoMirrored.Rounded.ArrowForward,
        itemSpacing = ScreenListDefaults.FormItemSpacing,
        topContentPadding = 7.dp,
    ) { spec ->
        item(key = "screen-shape-title") {
            ScaledItem(transformationSpec = spec) {
                AutoMarqueeText(
                    text = stringResource(R.string.onboarding_screen_shape_title),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 11.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
        // Screen shape
        lazySegmentedColumn(screenShapeOptions, { it.value }) { option ->
            RefreshItem(
                spec,
                Modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
            ) {
                RadioButton(
                    selected = selectedShape == option.value,
                    onSelect = { selectedShape = option.value },
                    modifier = Modifier.fillMaxWidth(),
                    transformation = SurfaceTransformation(spec),
                    icon = { Icon(option.icon, contentDescription = null) },
                    label = { AutoMarqueeText(stringResource(option.labelRes)) },
                )
            }
        }
    }
}
