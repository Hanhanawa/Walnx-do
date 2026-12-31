package com.hanhanawa.walnxdo.ui.screen.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.CategoryChoiceIcon
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.OperationsMenuPanel
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.settings.choiceRows
import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import com.hanhanawa.walnxdo.ui.state.ForumLoad
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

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
    val actions = listOfNotNull(
        IconAction(Icons.Rounded.Search, stringResource(R.string.ops_search), onOpenSearch),
        IconAction(Icons.Rounded.EditNote, stringResource(R.string.ops_create), onOpenCreateTopic).takeIf { LocalForumActions.current.canCreateTopic },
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
    site: ForumLoad,
    onRetry: () -> Unit,
    selectedCategory: String?,
    onBack: () -> Unit,
    onChoose: (String) -> Unit,
) {
    val categories = LocalForumStore.categories
    if (site.showLoadFailure(onBack, categories.isNotEmpty() || selectedCategory != null, onRetry)) return
    val choices = listOf("" to stringResource(R.string.home_filter_all)) + categories.map { it.id.toString() to it.name }
    ScreenList(
        pageTitle = stringResource(R.string.ops_categories),
        isLoading = site.pageLoading(categories.isNotEmpty()),
        onBack = onBack,
    ) { spec ->
        choiceRows(
            spec, "choice", choices, selectedCategory.orEmpty(),
            iconContent = { CategoryChoiceIcon(it) },
            onChoose = onChoose,
        )
    }
}
