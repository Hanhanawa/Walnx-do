package com.hanhanawa.walnxdo.ui.component.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.LocalListFocus

@Composable
fun TransformingLazyColumnItemScope.SettingsTextFieldWidget(
    spec: TransformationSpec,
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    icon: ImageVector? = null,
    iconContent: (@Composable BoxScope.() -> Unit)? = null,
    enabled: Boolean = true,
    multiline: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    inputTransformation: InputTransformation? = null,
    placeholder: String = stringResource(R.string.input_hint, title),
    errorHint: String? = null,
    isError: Boolean = errorHint != null,
    passwordVisible: Boolean = false,
    autofillType: ContentType? = null,
    onTogglePasswordVisibility: (() -> Unit)? = null,
) {
    val password = keyboardType == KeyboardType.Password
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val listFocus = LocalListFocus.current
    val keyboard = LocalSoftwareKeyboardController.current
    var editing by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    // Advertise both credentials together, without focusing either until tapped.
    val field = if (enabled && (editing || autofillType != null)) remember { TextFieldState(value) } else null
    val currentValue by rememberUpdatedState(value)
    val updateValue by rememberUpdatedState(onValueChange)
    fun commitField() {
        val currentField = field ?: return
        val text = currentField.text.toString()
        if (text != currentValue) updateValue(text)
    }
    fun finishEditing() {
        commitField()
        if (listFocus != null) listFocus.requestFocus() else focusManager.clearFocus()
    }
    if (field != null) {
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        var imeOpened by remember(focused) { mutableStateOf(false) }
        LaunchedEffect(imeVisible, focused) {
            if (focused && imeVisible) imeOpened = true
            if (focused && imeOpened && !imeVisible) finishEditing()
        }
        LaunchedEffect(value) {
            if (field.text.toString() != value) field.setTextAndPlaceCursorAtEnd(value)
        }
        LaunchedEffect(field) {
            snapshotFlow { field.text.toString() }.collect {
                if (it != currentValue) updateValue(it)
            }
        }
        LaunchedEffect(editing) {
            if (!editing) return@LaunchedEffect
            focus.requestFocus()
            keyboard?.show()
        }
    }
    val toggle = onTogglePasswordVisibility?.takeIf { password && field != null }
    val visibilityIcon: (@Composable BoxScope.() -> Unit)? = toggle?.let { onToggle ->
        {
            // Reuse the lock slot without changing the subtitle height.
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(ButtonDefaults.IconSize).wrapContentSize(unbounded = true),
            ) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(if (passwordVisible) R.string.password_hide else R.string.password_show),
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
            }
        }
    }
    SettingsJumpPageWidget(
        spec,
        title,
        onClick = {
            if (editing) keyboard?.show()
            editing = true
        },
        icon = icon,
        iconContent = visibilityIcon ?: iconContent,
        enabled = enabled,
        secondaryLabelContent = {
            val color = if (isError) MaterialTheme.colorScheme.error else LocalContentColor.current
            Column(Modifier.fillMaxWidth()) {
                if (field != null) {
                    val fieldModifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged {
                        if (focused && !it.isFocused) {
                            commitField()
                            editing = false
                        }
                        focused = it.isFocused
                    }.semantics {
                        contentDescription = title
                        if (autofillType != null) contentType = autofillType
                        if (errorHint != null) error(errorHint)
                    }
                    val cursor = SolidColor(MaterialTheme.colorScheme.primary)
                    val hint = TextFieldDecorator { innerTextField ->
                        Box {
                            if (field.text.isEmpty()) Text(placeholder, color = color, maxLines = 2)
                            innerTextField()
                        }
                    }
                    if (password) {
                        BasicSecureTextField(
                            state = field,
                            modifier = fieldModifier,
                            inputTransformation = inputTransformation,
                            textStyle = LocalTextStyle.current.copy(color = color),
                            cursorBrush = cursor,
                            decorator = hint,
                            textObfuscationMode = if (passwordVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                            onKeyboardAction = { finishEditing() },
                        )
                    } else {
                        BasicTextField(
                            state = field,
                            modifier = fieldModifier,
                            inputTransformation = inputTransformation,
                            lineLimits = if (multiline) TextFieldLineLimits.MultiLine(maxHeightInLines = 4) else TextFieldLineLimits.SingleLine,
                            textStyle = LocalTextStyle.current.copy(color = color),
                            cursorBrush = cursor,
                            decorator = hint,
                            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = if (multiline) ImeAction.Default else ImeAction.Done),
                            onKeyboardAction = if (multiline) null else KeyboardActionHandler { finishEditing() },
                        )
                    }
                } else {
                    val display = if (password) "•".repeat(value.length) else value
                    AutoMarqueeText(display.ifEmpty { placeholder }, maxLines = if (password) 1 else 2, color = color)
                }
                if (errorHint != null) Text(errorHint, color = color)
            }
        },
    )
}
