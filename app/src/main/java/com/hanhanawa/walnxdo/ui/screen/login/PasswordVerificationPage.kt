package com.hanhanawa.walnxdo.ui.screen.login

import android.widget.Toast
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Password
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.browser.WebFailure
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.login.CaptchaBrowser
import com.hanhanawa.walnxdo.data.login.PasswordLogin
import com.hanhanawa.walnxdo.data.login.browserLoginTimeout
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.navigation.PageBackHandler
import com.hanhanawa.walnxdo.ui.screen.browser.BrowserLoadingPage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private class CodePrompt(val retry: Boolean) {
    val answer = CompletableDeferred<String>()
}

@Composable
internal fun PasswordVerificationPage(
    login: String,
    password: String,
    onPassword: suspend (PasswordLogin) -> ForumResult.Failure?,
    onBack: () -> Unit,
    onVerify: () -> Unit,
    onResult: (ForumResult.Failure?) -> Unit,
) {
    val context = rememberAppContext()
    val captcha = remember { CaptchaBrowser() }
    var solving by remember { mutableStateOf(true) }
    var prompt by remember { mutableStateOf<CodePrompt?>(null) }

    PageBackHandler(true, onBack)
    LaunchedEffect(captcha) {
        val token = withTimeoutOrNull(browserLoginTimeout) { captcha.answer.await() }
        if (token == null) {
            Toast.makeText(context, R.string.login_authorization_expired, Toast.LENGTH_LONG).show()
            return@LaunchedEffect onBack()
        }
        solving = false
        val attempt = PasswordLogin(login, password, token) { retry ->
            withContext(Dispatchers.Main.immediate) {
                val next = CodePrompt(retry)
                prompt = next
                val code = next.answer.await()
                prompt = null
                code
            }
        }
        onResult(onPassword(attempt))
    }

    val code = prompt
    when {
        solving -> {
            DisposableEffect(captcha) { onDispose { captcha.disconnect() } }
            LoginWebAttempt(captcha, false, R.string.login_captcha, onBack, hint = null) { failure ->
                if (failure == WebFailure.Unavailable) return@LoginWebAttempt onVerify()
                Toast.makeText(context, failure.loginMessage, Toast.LENGTH_LONG).show()
                onBack()
            }
        }
        code != null -> key(code) { AuthenticatorCodePage(code, onBack, onVerify) }
        else -> BrowserLoadingPage(R.string.login_checking_account)
    }
}

@Composable
private fun AuthenticatorCodePage(prompt: CodePrompt, onBack: () -> Unit, onVerify: () -> Unit) {
    var code by remember { mutableStateOf("") }
    ScreenList(pageTitle = stringResource(R.string.settings_two_factor), onBack = onBack) { spec ->
        item {
            SettingsTextFieldWidget(
                spec, stringResource(R.string.login_code), code,
                onValueChange = {
                    code = it
                    if (it.length == 6) prompt.answer.complete(it)
                },
                icon = Icons.Rounded.Password,
                keyboardType = KeyboardType.Number,
                inputTransformation = InputTransformation {
                    if (length > 6 || asCharSequence().any { it !in '0'..'9' }) revertAllChanges()
                },
                placeholder = stringResource(R.string.login_code_hint),
                errorHint = if (prompt.retry && code.isEmpty()) stringResource(R.string.login_code_invalid) else null,
            )
        }
        item {
            SettingsJumpPageWidget(
                spec, stringResource(R.string.login_backup_code),
                onClick = onVerify, icon = Icons.Rounded.Language,
            )
        }
    }
}
