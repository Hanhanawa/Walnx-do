package com.hanhanawa.walnxdo.ui.screen.login

import androidx.compose.ui.platform.LocalDensity
import com.hanhanawa.walnxdo.ui.component.LoadingIndicator
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.PageFooterButton
import com.hanhanawa.walnxdo.ui.component.RefreshItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.ScreenListDefaults
import com.hanhanawa.walnxdo.ui.component.StartupBrand
import com.hanhanawa.walnxdo.ui.component.WelcomeEntrance
import com.hanhanawa.walnxdo.ui.component.screenContentWidthFraction
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.state.AppPreferences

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
fun OnboardingScreen(
    onFinish: () -> Unit,
    welcomeEntrance: WelcomeEntrance? = null,
) {
    var stepName by rememberSaveable { mutableStateOf(OnboardingStep.Welcome.name) }
    val step = OnboardingStep.valueOf(stepName)

    val reduceMotion = LocalReduceMotion.current
    AnimatedContent(
        targetState = step,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            if (reduceMotion) {
                return@AnimatedContent (EnterTransition.None togetherWith ExitTransition.None).using(null)
            }
            val enter = slideInHorizontally(tween(260)) { it }
            val exit = slideOutHorizontally(tween(260)) { -it }
            (enter togetherWith exit).using(null)
        },
        label = "onboarding",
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
                LoginScreen(onSkip = onFinish)
            }
        }
    }
}

@Composable
private fun OnboardingWelcomePage(entrance: WelcomeEntrance?, onNext: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val iconDescription = stringResource(R.string.onboarding_app_icon_description)
        val nextDescription = stringResource(R.string.onboarding_next)
        StartupBrand(iconDescription = iconDescription)
        // Allow taps during the entrance animation.
        val modifier = Modifier.align(Alignment.BottomCenter).welcomeButtonEntrance(entrance)
        val next = Icons.AutoMirrored.Rounded.ArrowForward
        if (LocalConfiguration.current.isScreenRound) {
            EdgeButton(onClick = onNext, modifier = modifier) {
                Icon(next, contentDescription = nextDescription)
            }
            return@Box
        }
        PageFooterButton(
            onClick = onNext,
            modifier = modifier.padding(bottom = 4.dp),
            icon = next,
            contentDescription = nextDescription,
        )
    }
}

// Animate the drawing, not the button's hit area.
private fun Modifier.welcomeButtonEntrance(entrance: WelcomeEntrance?): Modifier {
    if (entrance == null) return this
    return graphicsLayer { alpha = entrance.buttonProgress.value }.drawWithContent {
        val progress = entrance.buttonProgress.value
        val scale = lerp(0.88f, 1f, progress)
        val offsetY = 4.dp.toPx() * (1f - progress)
        withTransform({
            translate(top = offsetY)
            scale(scale, scale)
        }) {
            this@drawWithContent.drawContent()
        }
    }
}

@Composable
private fun OnboardingScreenShapePage(onNext: () -> Unit) {
    // Apply the shape on confirmation to avoid reflow while choosing.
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
            AutoMarqueeText(
                text = stringResource(R.string.onboarding_screen_shape_title),
                modifier = Modifier.fillMaxWidth().padding(bottom = 11.dp),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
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

@Composable
internal fun LoginLoadingPage(@StringRes title: Int, @StringRes description: Int) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth, maxHeight)
        Column(
            modifier = Modifier.fillMaxWidth(screenContentWidthFraction()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            if (LocalReduceMotion.current) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher),
                    contentDescription = null,
                    modifier = Modifier.size(minOf(side * 0.18f, 90.dp) / fontScale),
                )
            } else {
                LoadingIndicator(Modifier.size(minOf(side * 0.18f, 40.dp) / fontScale))
            }
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}