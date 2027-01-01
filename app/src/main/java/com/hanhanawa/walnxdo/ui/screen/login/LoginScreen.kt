package com.hanhanawa.walnxdo.ui.screen.login

import androidx.compose.material.icons.rounded.Password
import androidx.compose.ui.text.style.TextAlign
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.Toast
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.wear.compose.foundation.LocalScreenIsActive
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.login.BrowserGrant
import com.hanhanawa.walnxdo.data.login.PasswordLogin
import com.hanhanawa.walnxdo.data.login.watchBrowser
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.groupGap
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.message

@Composable
internal fun LoginScreen(
    onSignIn: suspend (String) -> ForumFailure?,
    onPassword: suspend (PasswordLogin) -> ForumResult.Failure?,
    onAuthorize: suspend (BrowserGrant) -> ForumFailure?,
    onSignedIn: () -> Unit,
    onBack: (() -> Unit)? = null,
    onSkip: (() -> Unit)? = null,
) {
    var welcome by rememberSaveable { mutableStateOf(false) }
    val account = LocalForumStore.currentUser
    if (welcome && account != null) {
        NoticeDialog(
            visible = true,
            onDismissRequest = onSignedIn,
            icon = { UserAvatar(account.username) },
            title = {
                AutoMarqueeText(
                    stringResource(R.string.login_welcome_back, account.displayName.ifBlank { account.username }),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                )
            },
        )
        return
    }
    val showWelcome = { welcome = true }
    val context = LocalContext.current
    val packages = context.packageManager
    val webView = remember(packages) { packages.hasSystemFeature(PackageManager.FEATURE_WEBVIEW) }
    val browser = remember(packages) { packages.watchBrowser() }
    val canOpenWeb = webView || browser != null
    SubNavigation { page, open, back ->
        if (page == "user-key") {
            UserKeyPage(onSignIn, showWelcome, back)
            return@SubNavigation
        }
        if (page == "web-login" || page == "password-verification") {
            LoginWebPage(webView, browser, onAuthorize, showWelcome, back, fromPassword = page == "password-verification")
            return@SubNavigation
        }

        if (page == "password") {
            val verify = { open("password-verification") }
            PasswordPage(onPassword, showWelcome, back, verify)
            return@SubNavigation
        }
        ScreenList(pageTitle = stringResource(R.string.login_choose_method), onBack = onBack) { spec ->
            item(key = "password") {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.login_password_entry),
                    onClick = {
                        when {
                            webView -> open("password")
                            browser != null -> open("password-verification")
                            else -> Toast.makeText(context, R.string.login_browser_required, Toast.LENGTH_LONG).show()
                        }
                    },
                    icon = Icons.Rounded.Password,
                )
            }
            if (canOpenWeb) {
                item(key = "web-login") {
                    SettingsJumpPageWidget(
                        spec, stringResource(R.string.login_web),
                        onClick = { open("web-login") }, icon = Icons.Rounded.Language,
                    )
                }
            }
            item(key = "user-key") {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.forum_key_login),
                    onClick = { open("user-key") }, icon = Icons.Rounded.Key,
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

@Composable
private fun PasswordPage(
    onPassword: suspend (PasswordLogin) -> ForumResult.Failure?,
    onSignedIn: () -> Unit,
    onBack: () -> Unit,
    onVerify: () -> Unit,
) {
    var login by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val autofill = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && AppPreferences.autoFillLogin
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !autofill) {
        // AndroidComposeView always reports YES. Exclude it from its parent instead.
        val view = LocalView.current.parent as? View
        if (view != null) {
            DisposableEffect(view) {
                val previous = view.importantForAutofill
                view.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                onDispose { view.importantForAutofill = previous }
            }
        }
    }
    var checking by remember { mutableStateOf(false) }
    val context = rememberAppContext()
    val active = LocalScreenIsActive.current
    fun reset() {
        password = ""
        checking = false
    }
    LaunchedEffect(active) { if (!active) reset() }
    if (checking && active) {
        PasswordVerificationPage(
            login.trim(), password, onPassword,
            onBack = ::reset,
            onVerify = {
                reset()
                onVerify()
            },
        ) { error ->
            reset()
            if (error == null) return@PasswordVerificationPage onSignedIn()
            val message = when (error.reason) {
                ForumFailure.VerificationRequired, ForumFailure.Forbidden, ForumFailure.SignInRequired ->
                    return@PasswordVerificationPage onVerify()
                ForumFailure.WriteRejected -> context.getString(R.string.login_request_rejected)
                else -> error.detail ?: context.getString(error.reason.message)
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
        return
    }
    ScreenList(
        pageTitle = stringResource(R.string.login_password_entry),
        onBack = onBack,
        isLoading = checking,
        onConfirm = { checking = true },
        confirmEnabled = !checking && login.isNotBlank() && password.isNotEmpty(),
        confirmLabel = stringResource(R.string.login_submit),
    ) { spec ->
        item(key = "login") {
            SettingsTextFieldWidget(
                spec, stringResource(R.string.login_identifier), login,
                onValueChange = { login = it },
                icon = Icons.Rounded.Person,
                keyboardType = KeyboardType.Email,
                placeholder = stringResource(R.string.login_identifier_hint),
                autofillType = if (autofill) ContentType.Username else null,
                enabled = !checking,
            )
        }
        item(key = "password") {
            SettingsTextFieldWidget(
                spec, stringResource(R.string.login_password), password,
                onValueChange = { password = it },
                icon = Icons.Rounded.Lock,
                keyboardType = KeyboardType.Password,
                autofillType = if (autofill) ContentType.Password else null,
                enabled = !checking,
            )
        }
    }
}

@Composable
private fun UserKeyPage(
    onSignIn: suspend (String) -> ForumFailure?,
    onSignedIn: () -> Unit,
    onBack: () -> Unit,
) {
    var key by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<ForumFailure?>(null) }
    val active = LocalScreenIsActive.current
    LaunchedEffect(checking, active) {
        if (!checking) return@LaunchedEffect
        if (!active) {
            checking = false
            return@LaunchedEffect
        }
        failure = onSignIn(key.trim())
        checking = false
        if (failure != null) return@LaunchedEffect
        key = ""
        onSignedIn()
    }
    ScreenList(
        pageTitle = stringResource(R.string.forum_key_login),
        onBack = onBack,
        isLoading = checking,
        onConfirm = { checking = true },
        confirmEnabled = key.isNotBlank() && !checking,
        confirmLabel = stringResource(R.string.forum_verify_key),
    ) { spec ->
        item {
            SettingsTextFieldWidget(
                spec, stringResource(R.string.forum_user_key), key,
                onValueChange = {
                    key = it
                    failure = null
                },
                icon = Icons.Rounded.Key,
                keyboardType = KeyboardType.Password,
                enabled = !checking,
                placeholder = stringResource(R.string.forum_key_hint),
                errorHint = failure?.let {
                    stringResource(when (it) {
                        ForumFailure.SignInRequired -> R.string.forum_invalid_key
                        else -> it.message
                    })
                },
            )
        }
    }
}
