package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R

@Composable
fun SelectionCountHeader(
    text: String,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation? = null,
) {
    ListHeader(
        modifier = modifier.fillMaxWidth(),
        transformation = transformation,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
    ) {
        AutoMarqueeText(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun TransformingLazyColumnItemScope.SelectionCountHeader(
    transformationSpec: TransformationSpec,
    text: String,
) {
    RefreshItem(transformationSpec) {
        SelectionCountHeader(
            text = text,
            transformation = SurfaceTransformation(transformationSpec),
        )
    }
}

@Composable
fun SelectionToggleRow(
    allSelected: Boolean,
    onToggleAll: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onToggleAll,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.filledTonalButtonColors(),
        ) {
            AutoMarqueeText(
                text = stringResource(if (allSelected) R.string.action_select_none else R.string.action_select_all),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Button(
            onClick = onCancel,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.filledTonalButtonColors(),
        ) {
            AutoMarqueeText(stringResource(R.string.action_cancel), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SelectionActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().padding(horizontal = if (LocalConfiguration.current.isScreenRound) 24.dp else 4.dp),
        colors = ButtonDefaults.buttonColors(),
    ) {
        AutoMarqueeText(label, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}