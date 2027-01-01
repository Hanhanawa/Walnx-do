package com.hanhanawa.walnxdo.ui.component.settings

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.SwitchButtonColors
import androidx.wear.compose.material3.SwitchButtonDefaults
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.compactRow

// Author: Hanhan_awa

@Composable
fun TransformingLazyColumnItemScope.SettingsSwitchWidget(
    transformationSpec: TransformationSpec,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    secondaryLabel: String? = null,
    secondaryLabelContent: (@Composable RowScope.() -> Unit)? = null,
    compact: Boolean = false,
    largeIcon: Boolean = false,
    iconContent: (@Composable BoxScope.() -> Unit)? = null,
    transformed: Boolean = true,
    transformSurface: Boolean = transformed,
    colors: SwitchButtonColors = SwitchButtonDefaults.switchButtonColors(),
) {
    SwitchButton(
        modifier = (if (transformed) Modifier.transformedHeight(this, transformationSpec) else Modifier).fillMaxWidth()
            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
            .compactRow(compact),
        contentPadding = if (compact) ButtonDefaults.ContentPadding else SwitchButtonDefaults.ContentPadding,
        transformation = if (transformSurface) SurfaceTransformation(transformationSpec) else null,
        checked = checked,
        colors = colors,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        icon = iconContent ?: icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(if (largeIcon) ButtonDefaults.LargeIconSize else ButtonDefaults.IconSize)) } },
        secondaryLabel = secondaryLabelContent ?: secondaryLabel?.let { text ->
            { AutoMarqueeText(text, maxLines = 2) }
        },
        label = { AutoMarqueeText(label) },
    )
}
