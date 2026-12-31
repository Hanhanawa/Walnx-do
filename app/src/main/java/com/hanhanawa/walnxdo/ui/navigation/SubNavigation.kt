package com.hanhanawa.walnxdo.ui.navigation

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.foundation.LocalReduceMotion
import com.hanhanawa.walnxdo.ui.component.Background
import com.hanhanawa.walnxdo.ui.component.rememberOperationsSceneStrategy

@Composable
internal fun SubNavigation(
    content: @Composable (page: String, open: (String) -> Unit, back: () -> Unit) -> Unit,
) {
    val stack = rememberNavBackStack(AppRoute.SubPage("root"))
    val navigator = remember(stack) { Navigator(stack) }
    val open: (String) -> Unit = { name ->
        val route = AppRoute.SubPage(name)
        if (navigator.top != route) navigator.open(route)
    }
    val back = navigator::back
    SubNavigation(stack, back, content = { name -> content(name, open, back) })
}

@Composable
internal fun SubNavigation(
    stack: List<NavKey>,
    onBack: () -> Unit,
    swipeEnabled: Boolean = true,
    content: @Composable (String) -> Unit,
) {
    val legacyBack = remember { LegacyBack() }
    LegacyBackOwner(stack.size > 1 || legacyBack.intercepted)
    CompositionLocalProvider(LocalBack provides legacyBack) {
        NavDisplay(
            modifier = Modifier.legacyBackGesture(legacyBack),
            backStack = stack,
            onBack = onBack,
            sceneStrategies = listOf(
                rememberOperationsSceneStrategy(
                    isUserSwipeEnabled = swipeEnabled &&
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA || legacyBack.allowSwipe),
                ),
            ),
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
            entryProvider = withPageTransitions(LocalReduceMotion.current, entryProvider<NavKey> {
                entry<AppRoute.SubPage> { route ->
                    Background { content(route.name) }
                }
            }),
        )
    }
}
