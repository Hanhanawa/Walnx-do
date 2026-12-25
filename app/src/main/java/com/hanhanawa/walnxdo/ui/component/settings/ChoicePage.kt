package com.hanhanawa.walnxdo.ui.component.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.RefreshItem
import com.hanhanawa.walnxdo.ui.component.ScreenList

@Composable
fun ChoicePage(
    title: String,
    choices: List<Pair<String, String>>,
    selected: String,
    onBack: () -> Unit,
    showEdgeButton: Boolean = true,
    enabled: Boolean = true,
    icon: ((String) -> ImageVector)? = null,
    iconContent: (@Composable (String) -> Unit)? = null,
    extraContent: TransformingLazyColumnScope.(TransformationSpec) -> Unit = {},
    onChoose: (String) -> Unit,
) {
    ScreenList(
        pageTitle = title,
        onBack = onBack,
        showEdgeButton = showEdgeButton,
    ) { spec ->
        choiceRows(spec, "choice", choices, selected, enabled, icon, iconContent, onChoose)
        extraContent(spec)
    }
}

// Prefix keys so multiple choice groups can share a list.
internal fun TransformingLazyColumnScope.choiceRows(
    spec: TransformationSpec,
    prefix: String,
    choices: List<Pair<String, String>>,
    selected: String,
    enabled: Boolean = true,
    icon: ((String) -> ImageVector)? = null,
    iconContent: (@Composable (String) -> Unit)? = null,
    onChoose: (String) -> Unit,
) {
    lazySegmentedColumn(choices, { "$prefix-${it.first}" }) { (value, label) ->
        RefreshItem(spec, Modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)) {
            RadioButton(
                selected = value == selected,
                onSelect = { onChoose(value) },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                transformation = SurfaceTransformation(spec),
                icon = iconContent?.let { { it(value) } } ?: icon?.let { { Icon(it(value), contentDescription = null) } },
                label = { AutoMarqueeText(label) },
            )
        }
    }
}
