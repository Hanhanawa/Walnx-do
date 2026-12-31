package com.hanhanawa.walnxdo.ui.component

import androidx.compose.ui.graphics.vector.ImageVector

// Author: Hanhan_awa

data class IconAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val primary: Boolean = false,
    val destructive: Boolean = false,
    val onLongClick: (() -> Unit)? = null,
    val onLongClickLabel: String? = null,
) {
    constructor(icon: ImageVector, label: String, onClick: () -> Unit) : this(icon, label, onClick, true)
}
