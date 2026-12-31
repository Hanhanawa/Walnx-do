package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.forum.TagSearchResponse
import com.hanhanawa.walnxdo.data.forum.forumPoll
import com.hanhanawa.walnxdo.model.ComposerDefaults
import com.hanhanawa.walnxdo.model.PollResultVisibility
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.ScreenListDefaults
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.LocalComposerLimits
import com.hanhanawa.walnxdo.ui.state.LocalForumSections
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.message
import kotlinx.coroutines.delay

private val templateVariable = Regex("""%\{(\w+)(?:,fallback:([^}]*))?\}""")

private fun String.fillTemplate(title: String): String = templateVariable.replace(this) { match ->
    val value = when (match.groupValues[1]) {
        "my_username" -> LocalForumStore.currentUsername
        "my_name" -> LocalForumStore.currentUser?.displayName
        "topic_title", "context_title" -> title
        "topic_url", "context_url", "chat_channel_name", "chat_channel_url", "chat_thread_name", "chat_thread_url",
        "original_poster_username", "original_poster_name", "reply_to_username", "reply_to_name",
        "last_poster_username", "reply_to_or_last_poster_username" -> null
        else -> return@replace match.value
    }
    value?.takeIf(String::isNotBlank) ?: match.groupValues[2]
}

@Composable
internal fun TopicTemplatePage(
    categoryTemplate: String,
    title: String,
    onBack: () -> Unit,
    onInsert: (String, String) -> Unit,
) {
    val sections = LocalForumSections.current
    val request = sections.templates
    val templates = sections.topicTemplates
    val hasContent = templates.isNotEmpty() || categoryTemplate.isNotBlank()
    LaunchedEffect(request) { request?.open() }
    if (request.showLoadFailure(onBack, hasContent)) return
    ScreenList(
        pageTitle = stringResource(R.string.composer_template_title),
        isLoading = request?.pageLoading(hasContent) == true,
        isRefreshing = request?.refreshing == true,
        onBack = onBack,
    ) { spec ->
        if (categoryTemplate.isNotBlank()) {
            item(key = "category") {
                ActionButton(spec, Icons.Rounded.Description, stringResource(R.string.composer_template_category), {
                    onInsert("", categoryTemplate)
                })
            }
        }
        items(templates, key = { it.id }) { template ->
            ActionButton(spec, Icons.Rounded.Description, template.title, {
                onInsert(template.title.fillTemplate(title), template.content.fillTemplate(title))
            })
        }
        if (!hasContent && request?.showEmpty != false) {
            item { EmptyState(spec, Icons.Rounded.Description, stringResource(R.string.composer_no_templates)) }
        }
        pageRetry(spec, request)
    }
}

@Composable
internal fun TopicTagsPage(
    categoryId: Long?,
    initial: List<String>,
    minimum: Int,
    onBack: () -> Unit,
    onDone: (List<String>) -> Unit,
) {
    val sections = LocalForumSections.current
    val maximum = LocalComposerLimits.current.maxTags
    var selected by rememberSaveable { mutableStateOf<Map<String, Long?>>(initial.associateWith { null }) }
    var query by rememberSaveable { mutableStateOf("") }
    var attempt by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<ForumResult<TagSearchResponse>?>(null) }
    val term = query.trim()
    LaunchedEffect(sections, categoryId, term, selected, attempt) {
        result = null
        if (term.isNotEmpty()) delay(350)
        result = sections.tagChoices(categoryId, term, selected)
    }
    val response = (result as? ForumResult.Success)?.value
    val error = (result as? ForumResult.Failure)?.reason
    val remaining = maxOf(minimum - selected.size, response?.requiredGroup?.remaining ?: 0)
    val excess = selected.size - (maximum ?: selected.size)
    val limitReached = maximum != null && selected.size >= maximum
    val choices = response?.results.orEmpty().filterNot { it.name in selected }
    ScreenList(
        modifier = Modifier.imePadding(),
        pageTitle = stringResource(R.string.composer_choose_tags),
        onBack = onBack,
        onConfirm = { onDone(selected.keys.toList()) },
        confirmLabel = stringResource(R.string.composer_tag_done, selected.size),
        confirmEnabled = remaining == 0 && excess <= 0 && response != null,
    ) { spec ->
        item(key = "query") {
            SettingsTextFieldWidget(
                spec, stringResource(R.string.composer_search_tags), query, { query = it }, icon = Icons.Rounded.Search,
                errorHint = when {
                    excess > 0 -> stringResource(R.string.composer_tag_remove, excess)
                    remaining > 0 -> stringResource(R.string.composer_tag_need_more, remaining)
                    else -> response?.forbiddenMessage
                },
            )
        }
        items(selected.keys.toList(), key = { "selected:$it" }) { name ->
            ActionButton(
                spec, Icons.Rounded.Check, "#$name", { selected = selected - name },
                colors = ButtonDefaults.filledVariantButtonColors(),
            )
        }
        if (error != null) {
            item(key = "retry") {
                ActionButton(spec, Icons.Rounded.Refresh, stringResource(R.string.network_retry), { attempt++ },
                    secondaryText = stringResource(error.message))
            }
        }
        if (choices.isEmpty() && response != null && !limitReached) {
            item { EmptyState(spec, Icons.Rounded.LocalOffer, stringResource(R.string.search_no_results)) }
        }
        items(choices, key = { it.id }) { tag ->
            ActionButton(
                spec, Icons.Rounded.LocalOffer, "#${tag.name}", { selected = selected + (tag.name to tag.id) },
                enabled = !limitReached && !tag.disabled,
                secondaryText = tag.title.takeIf { tag.disabled },
            )
        }
    }
}

@Composable
internal fun PollEditor(body: String, onBack: () -> Unit, onInsert: (String) -> Unit) {
    val maximum = LocalComposerLimits.current.maxPollOptions
    var question by rememberSaveable { mutableStateOf("") }
    var options by rememberSaveable { mutableStateOf(listOf("", "")) }
    var type by rememberSaveable { mutableStateOf("regular") }
    var visibility by rememberSaveable { mutableStateOf(PollResultVisibility.Always) }
    var deadline by rememberSaveable { mutableStateOf(ComposerDefaults.PollDeadlineNever) }
    val types = buildList {
        add("regular" to stringResource(R.string.composer_poll_single))
        add("multiple" to stringResource(R.string.composer_poll_multiple))
        if (maximum == null || maximum >= 5) add("number" to stringResource(R.string.composer_poll_rating))
    }
    val selectedType = types.firstOrNull { it.first == type } ?: types.first()
    val visibilities = listOf(
        PollResultVisibility.Always to stringResource(R.string.composer_poll_visible_short_always),
        PollResultVisibility.AfterVote to stringResource(R.string.composer_poll_visible_short_voted),
        PollResultVisibility.AfterClose to stringResource(R.string.composer_poll_visible_short_closed),
    )
    val deadlines = listOf(
        ComposerDefaults.PollDeadlineNever to stringResource(R.string.composer_poll_deadline_never),
        ComposerDefaults.PollDeadlineSevenDays to stringResource(R.string.composer_poll_deadline_7d),
        ComposerDefaults.PollDeadlineThirtyDays to stringResource(R.string.composer_poll_deadline_30d),
    )
    SubNavigation { page, open, back ->
        when (page) {
            "type" -> return@SubNavigation ChoicePage(
                stringResource(R.string.composer_poll_type), types, selectedType.first, back,
            ) {
                type = it
                back()
            }
            "visibility" -> return@SubNavigation ChoicePage(
                stringResource(R.string.composer_poll_visibility), visibilities, visibility, back,
            ) {
                visibility = it
                back()
            }
            "deadline" -> return@SubNavigation ChoicePage(
                stringResource(R.string.composer_poll_deadline), deadlines, deadline, back,
            ) {
                deadline = it
                back()
            }
        }
        val choices = options.map(String::trim)
        val valid = selectedType.first == "number" || choices.none(String::isEmpty) && choices.distinct().size == choices.size &&
            (maximum == null || choices.size <= maximum)
        ScreenList(
            modifier = Modifier.imePadding(),
            pageTitle = stringResource(R.string.composer_poll_builder),
            itemSpacing = ScreenListDefaults.FormItemSpacing,
            onBack = onBack,
            onConfirm = { onInsert(forumPoll(body, question, choices, selectedType.first, visibility, deadline)) },
            confirmLabel = stringResource(R.string.composer_poll_insert),
            confirmEnabled = valid,
        ) { spec ->
            item(key = "type") {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.composer_poll_type), { open("type") },
                    icon = Icons.Rounded.Poll, description = selectedType.second,
                )
            }
            item(key = "question") {
                SettingsTextFieldWidget(spec, stringResource(R.string.composer_poll_question), question, { question = it })
            }
            if (selectedType.first != "number") {
                items(options.size, key = { "option:$it" }) { index ->
                    SettingsTextFieldWidget(
                        spec, stringResource(R.string.composer_poll_option, index + 1), options[index],
                        onValueChange = { value -> options = options.toMutableList().apply { set(index, value) } },
                        errorHint = if (choices[index].isNotEmpty() && choices.indexOf(choices[index]) != index) {
                            stringResource(R.string.composer_poll_duplicate)
                        } else null,
                    )
                }
                if (maximum == null || options.size < maximum) {
                    item(key = "add") {
                        ActionButton(spec, Icons.Rounded.Add, stringResource(R.string.composer_poll_add_option), { options += "" })
                    }
                }
                if (options.size > 1) {
                    item(key = "remove") {
                        ActionButton(spec, Icons.Rounded.Remove, stringResource(R.string.composer_poll_remove_option), {
                            options = options.dropLast(1)
                        })
                    }
                }
            }
            item(key = "visibility") {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.composer_poll_visibility), { open("visibility") },
                    description = visibilities.first { it.first == visibility }.second,
                )
            }
            item(key = "deadline") {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.composer_poll_deadline), { open("deadline") },
                    description = deadlines.first { it.first == deadline }.second,
                )
            }
        }
    }
}
