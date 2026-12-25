package com.hanhanawa.walnxdo.ui.screen.main

import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.model.homeTopics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.OperationsMenuPanel

@Composable
fun OperationsPanel(
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    onOpenCreateTopic: () -> Unit = {},
    onOpenFilter: () -> Unit = {},
    selectedCategory: String? = null,
    onOpenCategories: () -> Unit,
    closeRequested: Boolean,
    onClosing: () -> Unit = {},
    isRefreshing: Boolean = false,
) {
    val allLabel = stringResource(R.string.home_filter_all)
    val categoryLabel = stringResource(R.string.ops_current, selectedCategory ?: allLabel)
    val topicLabel = stringResource(R.string.ops_topic)
    val refreshAction = IconAction(
        Icons.Rounded.Refresh,
        stringResource(R.string.ops_refresh),
        onRefresh,
        enabled = !isRefreshing,
    )
    val categoryAction = IconAction(Icons.Rounded.Category, topicLabel, onOpenCategories)
    val actions = listOf(
        IconAction(Icons.Rounded.Search, stringResource(R.string.ops_search), onOpenSearch),
        IconAction(Icons.Rounded.EditNote, stringResource(R.string.ops_create), onOpenCreateTopic),
        IconAction(Icons.Rounded.FilterAlt, stringResource(R.string.ops_filter), onOpenFilter),
        categoryAction,
        refreshAction,
    )
    OperationsMenuPanel(
        title = stringResource(R.string.ops_home_title),
        actions = actions,
        descriptions = mapOf(topicLabel to categoryLabel),
        closeRequested = closeRequested,
        onClose = onBack,
        onClosing = onClosing,
        closeBeforeAction = { it != categoryAction },
    )
}

@Composable
internal fun HomeCategoryScreen(
    selectedCategory: String?,
    onBack: () -> Unit,
    onChoose: (String) -> Unit,
) {
    ChoicePage(
        title = stringResource(R.string.ops_categories),
        choices = listOf("" to stringResource(R.string.home_filter_all)) +
            homeTopics().map { it.category }.distinct().map { it to it },
        selected = selectedCategory.orEmpty(),
        onBack = onBack,
        onChoose = onChoose,
    )
}
