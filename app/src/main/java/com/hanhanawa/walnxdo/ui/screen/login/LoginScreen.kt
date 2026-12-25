package com.hanhanawa.walnxdo.ui.screen.login

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.groupGap
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation

@Composable
fun LoginScreen(
    onBack: (() -> Unit)? = null,
    onSkip: (() -> Unit)? = null,
) {
    SubNavigation { page, open, back ->
        if (page == "web-login") {
            LoginWebPage(onBack = back)
            return@SubNavigation
        }
        ScreenList(pageTitle = stringResource(R.string.login_choose_method), onBack = onBack) { spec ->
            item(key = "web-login") {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.login_other_entry),
                    onClick = { open("web-login") }, icon = Icons.Rounded.OpenInBrowser,
                    description = stringResource(R.string.login_web_scope),
                )
            }
            if (onSkip != null) {
                groupGap("skip-gap")
                item(key = "skip") {
                    SettingsJumpPageWidget(
                        spec, stringResource(R.string.login_skip),
                        onClick = onSkip, icon = Icons.Rounded.SkipNext,
                    )
                }
            }
        }
    }
}
