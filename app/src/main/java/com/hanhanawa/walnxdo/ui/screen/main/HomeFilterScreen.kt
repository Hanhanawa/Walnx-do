package com.hanhanawa.walnxdo.ui.screen.main

import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.component.settings.choiceRows
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.PrefValues

@Composable
fun HomeFilterScreen(
    onBack: () -> Unit,
    onJumpTopic: (Long) -> Unit,
) {
    val notFound = stringResource(R.string.home_jump_not_found)
    val sortOptions = listOf(
        PrefValues.SortLatest to stringResource(R.string.home_sort_latest),
        PrefValues.SortNewReplies to stringResource(R.string.home_sort_replies),
        PrefValues.SortUnread to stringResource(R.string.home_sort_unread),
    )
    val all = stringResource(R.string.home_filter_all)
    val tagTitle = stringResource(R.string.home_filter_tag_title)
    val sort = AppPreferences.homeFeedSort
    val tag = AppPreferences.homeFeedTag
    var jumpInput by rememberSaveable { mutableStateOf("") }
    var jumpError by rememberSaveable { mutableStateOf<String?>(null) }
    SubNavigation { page, open, back ->
        if (page == "tags") {
            ChoicePage(
                title = tagTitle,
                choices = listOf("" to all) + LocalForumStore.tags.distinct().map { it to "#$it" },
                selected = tag,
                onBack = back,
            ) {
                AppPreferences.homeFeedTag = it
                back()
            }
            return@SubNavigation
        }
        ScreenList(pageTitle = stringResource(R.string.home_filter_title), onBack = onBack) { spec ->
            item { SectionHeader(spec, stringResource(R.string.home_sort_title)) }
            choiceRows(spec, "sort", sortOptions, sort) { AppPreferences.homeFeedSort = it }
            item {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.filter_selected_value, tagTitle, tag.ifBlank { all }),
                    onClick = { open("tags") }, icon = Icons.AutoMirrored.Rounded.Label,
                )
            }
            item {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.home_filter_clear),
                    onClick = {
                        AppPreferences.homeFeedSort = PrefValues.SortLatest
                        AppPreferences.homeFeedTag = ""
                    },
                    enabled = tag.isNotEmpty() || sort != PrefValues.SortLatest,
                    icon = Icons.Rounded.ClearAll,
                )
            }
            item {
                SettingsTextFieldWidget(
                    spec, stringResource(R.string.home_jump_title), jumpInput,
                    onValueChange = { jumpInput = it.trim().take(32); jumpError = null },
                    icon = Icons.Rounded.Tag,
                    placeholder = stringResource(R.string.home_jump_placeholder),
                    errorHint = jumpError,
                )
            }
            item {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.home_jump_open),
                    onClick = {
                        val id = jumpInput.removePrefix("/t/").trimEnd('/').toLongOrNull()
                        if (id == null || id <= 0) {
                            jumpError = notFound
                            return@SettingsJumpPageWidget
                        }
                        jumpError = null
                        onJumpTopic(id)
                    },
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                )
            }
        }
    }
}
