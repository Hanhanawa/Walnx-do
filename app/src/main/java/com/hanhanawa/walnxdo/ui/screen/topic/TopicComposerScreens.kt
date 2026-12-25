package com.hanhanawa.walnxdo.ui.screen.topic

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ComposerDefaults
import com.hanhanawa.walnxdo.model.LocalTopicRevision
import com.hanhanawa.walnxdo.model.PollResultVisibility
import com.hanhanawa.walnxdo.model.topicDetailFor
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.ChipEmphasis
import com.hanhanawa.walnxdo.ui.component.CompactChipButton
import com.hanhanawa.walnxdo.ui.component.ComposeInputCard
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.EditorActionRow
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.MarkdownFormatDialog
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.ScreenListDefaults
import com.hanhanawa.walnxdo.ui.component.WearHtmlContent
import com.hanhanawa.walnxdo.ui.component.composeEditorPanel
import com.hanhanawa.walnxdo.ui.component.draftText
import com.hanhanawa.walnxdo.ui.component.editorActions
import com.hanhanawa.walnxdo.ui.component.editorHeight
import com.hanhanawa.walnxdo.ui.component.queryDisplayName
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberEditorBack
import com.hanhanawa.walnxdo.ui.component.rememberEditorListState
import com.hanhanawa.walnxdo.ui.component.rememberSystemDocumentPicker
import com.hanhanawa.walnxdo.ui.component.rememberSystemImagePicker
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalDraft
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

@Composable
private fun TransformingLazyColumnItemScope.TopicTitleInput(spec: TransformationSpec, input: TextFieldState) {
    ScaledItem(transformationSpec = spec) {
        ComposeInputCard(
            input = input,
            preview = false,
            singleLine = true,
            modifier = Modifier.fillMaxWidth().height(editorHeight(80.dp)),
            title = stringResource(R.string.composer_title),
            placeholder = stringResource(R.string.composer_title_hint),
        )
    }
}

@Composable
fun CreateTopicScreen(
    draftKey: String = "new",
    onSubmit: (LocalDraft) -> Unit,
    onBack: () -> Unit,
) {
    val key = rememberSaveable(draftKey) {
        if (draftKey == "new") java.util.UUID.randomUUID().toString() else draftKey
    }
    val saved = LocalForumStore.drafts.firstOrNull { it.key == key } ?: LocalDraft(key)
    val titleInput = rememberSaveable(key, saver = TextFieldState.Saver) { TextFieldState(saved.title) }
    val bodyInput = rememberSaveable(key, saver = TextFieldState.Saver) { TextFieldState(saved.body) }
    var category by rememberSaveable(key) { mutableStateOf(saved.category) }
    var selectedTags by rememberSaveable(key) { mutableStateOf(saved.tags) }
    var topicType by rememberSaveable(key) { mutableStateOf(saved.topicType) }
    val typeLabel = stringResource(
        when (topicType) {
            ComposerDefaults.TopicTypeNormal -> R.string.composer_type_normal
            ComposerDefaults.TopicTypeQuestion -> R.string.composer_type_question
            ComposerDefaults.TopicTypeShare -> R.string.composer_type_share
            else -> R.string.composer_type_discussion
        },
    )
    var selectedTemplateName by rememberSaveable(key) { mutableStateOf(saved.template) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var showTagValidation by rememberSaveable { mutableStateOf(false) }

    var showPublishConfirm by rememberSaveable { mutableStateOf(false) }
    var pollEnabled by rememberSaveable(key) { mutableStateOf(saved.pollEnabled) }
    val pollQuestionInput = rememberSaveable(key, saver = TextFieldState.Saver) { TextFieldState(saved.pollQuestion) }
    var optionCount by rememberSaveable(key) { mutableIntStateOf(saved.pollOptions.size) }
    val pollOptions = List(optionCount) { index ->
        rememberSaveable(key, index, saver = TextFieldState.Saver) {
            TextFieldState(saved.pollOptions.getOrNull(index).orEmpty())
        }
    }
    var pollMultiple by rememberSaveable(key) { mutableStateOf(saved.pollMultiple) }
    var pollRating by rememberSaveable(key) { mutableStateOf(saved.pollRating) }
    var pollVisibility by rememberSaveable(key) { mutableStateOf(saved.pollVisibility) }
    var pollDeadline by rememberSaveable(key) { mutableStateOf(saved.pollDeadline) }
    var showFormatDialog by rememberSaveable { mutableStateOf(false) }
    val attachments = rememberSaveable(key) { mutableStateListOf<String>().apply { addAll(saved.attachments) } }
    val categories = LocalForumStore.categories.toList()
    val activeCategory = categories.firstOrNull { it.name == category }
    val minRequiredTags = activeCategory?.minimumRequiredTags ?: 0
    val maxAllowedTags = activeCategory?.maximumTags ?: 0
    val tagsValid = selectedTags.size in minRequiredTags..maxAllowedTags
    val topicTemplates = listOfNotNull(
        Triple(ComposerDefaults.TemplateNone, stringResource(R.string.composer_template_none), ""),
        Triple("question", stringResource(R.string.composer_template_question), stringResource(R.string.composer_template_question_body)),
        Triple("tool", stringResource(R.string.composer_template_tool), stringResource(R.string.composer_template_tool_body)),
        Triple("discussion", stringResource(R.string.composer_template_discussion), stringResource(R.string.composer_template_discussion_body)),
        activeCategory?.topicTemplate?.takeIf { it.isNotBlank() }?.let {
            Triple("category", stringResource(R.string.composer_template_category), it)
        },
    )
    val templateLabel = topicTemplates.firstOrNull { it.first == selectedTemplateName }?.second ?: stringResource(R.string.composer_template_none)
    fun appendMarkdown(snippet: String) {
        if (bodyInput.draftText.isNotEmpty() && !bodyInput.draftText.endsWith("\n")) bodyInput.draftText += "\n"
        bodyInput.draftText += snippet
        if (!snippet.endsWith("\n")) bodyInput.draftText += "\n"
        preview = false
    }
    val context = rememberAppContext()
    val pickImage = rememberSystemImagePicker { uri ->
        val name = queryDisplayName(context, uri, context.getString(R.string.composer_picked_image))
        attachments.add(name)
        appendMarkdown("![$name]($uri)")
    }
    val pickAttachment = rememberSystemDocumentPicker { uri ->
        val name = queryDisplayName(context, uri, context.getString(R.string.composer_picked_attachment))
        attachments.add(name)
        appendMarkdown("[$name]($uri)")
    }

    SubNavigation { page, open, back ->
        if (page == "category") {
            ChoicePage(
                title = stringResource(R.string.composer_choose_category),
                choices = categories.map {
                    it.name to stringResource(R.string.composer_category_choice, it.name, it.topicCount)
                },
                selected = category,
                onBack = back,
                onChoose = {
                    category = it
                    topicType = categories.first { item -> item.name == it }.defaultTopicType
                    back()
                },
            )
            return@SubNavigation
        }
        if (page == "type") {
            ChoicePage(
                title = stringResource(R.string.composer_type_title),
                choices = listOf(
                    ComposerDefaults.TopicTypeNormal to stringResource(R.string.composer_type_normal_desc),
                    ComposerDefaults.TopicTypeDiscussion to stringResource(R.string.composer_type_discussion_desc),
                    ComposerDefaults.TopicTypeQuestion to stringResource(R.string.composer_type_question_desc),
                    ComposerDefaults.TopicTypeShare to stringResource(R.string.composer_type_share_desc),
                ),
                selected = topicType,
                onBack = back,
                onChoose = {
                    topicType = it
                    back()
                },
            )
            return@SubNavigation
        }
        if (page == "template") {
            ChoicePage(
                title = stringResource(R.string.composer_template_title),
                choices = topicTemplates.map { (key, label, text) ->
                    key to if (text.isBlank()) stringResource(R.string.composer_template_none_desc) else label
                },
                selected = selectedTemplateName,
                onBack = back,
                onChoose = { key ->
                    selectedTemplateName = key
                    val templateText = topicTemplates.firstOrNull { it.first == key }?.third.orEmpty()
                    if (templateText.isNotBlank()) {
                        bodyInput.draftText = if (bodyInput.draftText.isBlank()) templateText else bodyInput.draftText.trimEnd() + "\n\n" + templateText
                        preview = false
                    }
                    back()
                },
            )
            return@SubNavigation
        }
        if (page == "tags") {
            ScreenList(
                pageTitle = stringResource(R.string.composer_choose_tags),
                onBack = back,
            ) { spec ->
                items(LocalForumStore.tags.distinct(), key = { "tag-choice-$it" }) { tagItem ->
                    val checked = tagItem in selectedTags
                    val limitReached = !checked && selectedTags.size >= maxAllowedTags
                    ActionButton(
                        transformationSpec = spec,
                        icon = if (checked) Icons.Rounded.Check else Icons.Rounded.LocalOffer,
                        label = "#$tagItem",
                        enabled = checked || !limitReached,
                        colors = if (checked) ButtonDefaults.filledVariantButtonColors() else ButtonDefaults.filledTonalButtonColors(),
                        onClick = {
                            selectedTags = if (checked) selectedTags - tagItem else selectedTags + tagItem
                        },
                    )
                }
                item(key = "tag-done") {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Check,
                        label = stringResource(R.string.composer_tag_done, selectedTags.size),
                        secondaryText = when {
                            selectedTags.size < minRequiredTags -> stringResource(R.string.composer_tag_need_more, minRequiredTags - selectedTags.size)
                            selectedTags.size > maxAllowedTags -> stringResource(R.string.composer_tag_remove, selectedTags.size - maxAllowedTags)
                            else -> null
                        },
                        enabled = tagsValid,
                        colors = ButtonDefaults.buttonColors(),
                        onClick = back,
                    )
                }
            }
            return@SubNavigation
        }

        val paste = editorPasteAction {
            bodyInput.draftText += it
            preview = false
        }
        val canPublish = titleInput.draftText.isNotBlank() && bodyInput.draftText.isNotBlank()
        val publish = {
            if (canPublish) {
                showTagValidation = !tagsValid
                showPublishConfirm = tagsValid
            }
        }.takeIf { AppPreferences.loggedIn && activeCategory != null }
        val draft = LocalDraft(
            key = key, title = titleInput.draftText, body = bodyInput.draftText, category = category, tags = selectedTags,
            topicType = topicType, template = selectedTemplateName, attachments = attachments.toList(),
            pollEnabled = pollEnabled, pollQuestion = pollQuestionInput.draftText, pollOptions = pollOptions.map { it.draftText },
            pollMultiple = pollMultiple, pollRating = pollRating, pollVisibility = pollVisibility, pollDeadline = pollDeadline,
        )
        val exit = rememberEditorBack(preview, draft != saved, { preview = false }, onBack)
        ScreenList(
            modifier = Modifier.imePadding(),
            pageTitle = stringResource(R.string.composer_publish_topic),
            listState = rememberEditorListState(preview, inputIndex = 2),
            onBack = exit,
            onConfirm = publish,
            confirmLabel = stringResource(R.string.composer_publish),
            confirmEnabled = canPublish,
            itemSpacing = ScreenListDefaults.FormItemSpacing,
        ) { spec ->
            item(key = "composer-title") {
                TopicTitleInput(spec, titleInput)
            }
            composeEditorPanel(
                transformationSpec = spec,
                input = bodyInput,
                preview = preview,
                onTogglePreview = { preview = !preview },
                onSend = publish,
                title = context.getString(R.string.composer_body),
                placeholder = context.getString(R.string.composer_body_hint),
                onInsertQuote = {
                    bodyInput.draftText += if (bodyInput.draftText.isEmpty()) "> " else "\n> "
                    preview = false
                },
                onOpenImage = pickImage,
                onOpenAttachment = pickAttachment,
                attachmentLabel = if (attachments.isEmpty()) context.getString(R.string.composer_attachment) else context.getString(R.string.composer_attachment_count, attachments.size),
                onOpenFormat = { showFormatDialog = true },
                onPaste = paste,
                onInsertNewline = {
                    bodyInput.draftText += "\n"
                    preview = false
                },
            )
            item(key = "composer-draft-actions") {
                EditorActionRow(
                    spec,
                    IconAction(Icons.Rounded.DeleteSweep, stringResource(R.string.action_clear)) {
                        bodyInput.draftText = ""
                        attachments.clear()
                        preview = false
                    },
                    IconAction(Icons.Rounded.Save, stringResource(R.string.composer_save_draft)) {
                        LocalForumStore.saveDraft(draft)
                        Toast.makeText(context, context.getString(R.string.composer_draft_saved), Toast.LENGTH_SHORT).show()
                    },
                )
            }
            item(key = "composer-category") {
                SettingsJumpPageWidget(
                    spec = spec,
                    icon = Icons.Rounded.Category,
                    title = activeCategory?.let { stringResource(R.string.composer_category_label, it.name) }
                        ?: stringResource(R.string.composer_choose_category),
                    enabled = categories.isNotEmpty(),
                    onClick = { open("category") },
                )
            }
            item(key = "composer-type-template") {
                EditorActionRow(
                    spec,
                    IconAction(Icons.AutoMirrored.Rounded.Article, stringResource(R.string.composer_type_label, typeLabel)) {
                        open("type")
                    },
                    IconAction(Icons.Rounded.Description, stringResource(R.string.composer_template_label, templateLabel)) {
                        open("template")
                    },
                )
            }
            item(key = "composer-tags") {
                SettingsJumpPageWidget(
                    spec = spec,
                    icon = Icons.Rounded.LocalOffer,
                    title = selectedTags.takeIf { it.isNotEmpty() }?.let { tags ->
                        stringResource(R.string.composer_tags_label, tags.joinToString(" ") { "#$it" })
                    } ?: stringResource(R.string.composer_choose_tags),
                    enabled = activeCategory != null && LocalForumStore.tags.isNotEmpty(),
                    colors = if (tagsValid) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    onClick = { open("tags") },
                )
            }
            item(key = "composer-poll") {
                SettingsSwitchWidget(
                    transformationSpec = spec,
                    label = stringResource(R.string.composer_poll_add),
                    checked = pollEnabled,
                    onCheckedChange = { pollEnabled = it },
                    icon = Icons.Rounded.Poll,
                )
            }
            if (pollEnabled) {
                item {
                    InfoCard(
                        transformationSpec = spec,
                        modifier = Modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        shape = ButtonDefaults.shape,
                        contentPadding = ButtonDefaults.ContentPadding,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Badge(
                            text = stringResource(R.string.composer_poll_builder),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        EditorField(
                            state = pollQuestionInput,
                            hint = stringResource(R.string.composer_poll_question),
                            singleLine = true,
                        )
                        pollOptions.forEachIndexed { index, value ->
                            EditorField(
                                state = value,
                                hint = stringResource(R.string.composer_poll_option, index + 1),
                                singleLine = true,
                            )
                        }
                        if (pollOptions.size < 5) {
                            ActionButton(
                                icon = Icons.Rounded.Add,
                                label = stringResource(R.string.composer_poll_add_option),
                                colors = ButtonDefaults.filledTonalButtonColors(),
                                onClick = { optionCount++ },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            CompactChipButton(
                                label = stringResource(R.string.composer_poll_multiple),
                                onClick = { pollMultiple = !pollMultiple },
                                modifier = Modifier.weight(1f),
                                emphasis = if (pollMultiple) ChipEmphasis.HIGH else ChipEmphasis.MEDIUM,
                            )
                            CompactChipButton(
                                label = stringResource(R.string.composer_poll_rating),
                                onClick = { pollRating = !pollRating },
                                modifier = Modifier.weight(1f),
                                emphasis = if (pollRating) ChipEmphasis.HIGH else ChipEmphasis.MEDIUM,
                            )
                        }
                        Text(stringResource(R.string.composer_poll_visibility), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                PollResultVisibility.Always to stringResource(R.string.composer_poll_visible_short_always),
                                PollResultVisibility.AfterVote to stringResource(R.string.composer_poll_visible_short_voted),
                                PollResultVisibility.AfterClose to stringResource(R.string.composer_poll_visible_short_closed),
                            ).forEach { (mode, label) ->
                                CompactChipButton(
                                    label = label,
                                    onClick = { pollVisibility = mode },
                                    modifier = Modifier.weight(1f),
                                    emphasis = if (pollVisibility == mode) ChipEmphasis.HIGH else ChipEmphasis.MEDIUM,
                                )
                            }
                        }
                        Text(stringResource(R.string.composer_poll_deadline), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                ComposerDefaults.PollDeadlineSevenDays to stringResource(R.string.composer_poll_deadline_7d),
                                ComposerDefaults.PollDeadlineThirtyDays to stringResource(R.string.composer_poll_deadline_30d),
                                ComposerDefaults.PollDeadlineNever to stringResource(R.string.composer_poll_deadline_never),
                            ).forEach { (deadline, label) ->
                                CompactChipButton(
                                    label = label,
                                    onClick = { pollDeadline = deadline },
                                    modifier = Modifier.weight(1f),
                                    emphasis = if (pollDeadline == deadline) ChipEmphasis.HIGH else ChipEmphasis.MEDIUM,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showFormatDialog) {
            MarkdownFormatDialog(
                visible = true,
                onDismiss = { showFormatDialog = false },
                onInsert = { snippet ->
                    showFormatDialog = false
                    appendMarkdown(snippet)
                },
            )
        }
        if (showTagValidation) {
            NoticeDialog(
                visible = true,
                onDismissRequest = { showTagValidation = false },
                icon = { DialogIcon(Icons.Rounded.LocalOffer) },
                title = { AutoMarqueeText(stringResource(R.string.composer_tag_validation_title), maxLines = 2) },
                text = {
                    AutoMarqueeText(
                        stringResource(
                            R.string.composer_tag_validation_desc,
                            category,
                            minRequiredTags,
                            maxAllowedTags,
                            selectedTags.size,
                        ),
                        maxLines = 3,
                    )
                },
                confirmLabel = stringResource(R.string.composer_go_select),
                showDismissButton = true,
                onConfirm = {
                    showTagValidation = false
                    open("tags")
                },
            )
        }
        ConfirmDialog(
            visible = showPublishConfirm && publish != null,
            title = stringResource(R.string.composer_publish_confirm),
            message = buildString {
                append("$typeLabel · #$category")
                selectedTags.forEach { append(" #$it") }
                if (pollEnabled) append(stringResource(R.string.composer_publish_has_poll))
                append(stringResource(R.string.composer_publish_confirm_note))
            },
            icon = Icons.AutoMirrored.Rounded.Article,
            onDismiss = { showPublishConfirm = false },
            onConfirm = {
                showPublishConfirm = false
                onSubmit(draft)
                onBack()
            },
        )
    }
}

@Composable
fun EditTopicScreen(
    topicId: Long,
    onBack: () -> Unit,
) {
    val detail = topicDetailFor(topicId) ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val mainPost = detail.posts.firstOrNull { it.floor == 1 }
        ?: return LoadFailurePage(R.string.failure_post_not_found, onBack)
    val titleInput = rememberSaveable(topicId, saver = TextFieldState.Saver) { TextFieldState(detail.title) }
    val bodyInput = rememberSaveable(mainPost.id, saver = TextFieldState.Saver) { TextFieldState(mainPost.markdown) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var showFormatDialog by rememberSaveable { mutableStateOf(false) }
    val attachments = remember { mutableStateListOf<String>() }
    fun appendMarkdown(snippet: String) {
        if (bodyInput.draftText.isNotEmpty() && !bodyInput.draftText.endsWith("\n")) bodyInput.draftText += "\n"
        bodyInput.draftText += snippet
        if (!snippet.endsWith("\n")) bodyInput.draftText += "\n"
        preview = false
    }
    val context = rememberAppContext()
    val pickImage = rememberSystemImagePicker { uri ->
        val name = queryDisplayName(context, uri, context.getString(R.string.composer_picked_image))
        attachments.add(name)
        appendMarkdown("![$name]($uri)")
    }
    val pickAttachment = rememberSystemDocumentPicker { uri ->
        val name = queryDisplayName(context, uri, context.getString(R.string.composer_picked_attachment))
        attachments.add(name)
        appendMarkdown("[$name]($uri)")
    }

    SubNavigation { page, open, back ->
        if (page == "revisions") {
            TopicRevisionScreen(
                revisions = LocalForumStore.revisions[mainPost.id].orEmpty(),
                currentBody = bodyInput.draftText,
                onBack = back,
                onRestore = { restored ->
                    bodyInput.draftText = restored
                    back()
                },
            )
            return@SubNavigation
        }

        val exit = rememberEditorBack(
            preview, titleInput.draftText != detail.title || bodyInput.draftText != mainPost.markdown,
            { preview = false }, onBack,
        )
        ScreenList(
            modifier = Modifier.imePadding(),
            pageTitle = stringResource(R.string.composer_edit_topic),
            listState = rememberEditorListState(preview, inputIndex = 3),
            itemSpacing = ScreenListDefaults.FormItemSpacing,
            onBack = exit,
            onConfirm = {
                LocalForumStore.editedTitles[topicId] = titleInput.draftText
                LocalForumStore.editedBodies[mainPost.id] = bodyInput.draftText
                Toast.makeText(context, context.getString(R.string.composer_modified_saved), Toast.LENGTH_SHORT).show()
                onBack()
            },
            confirmLabel = stringResource(R.string.composer_save),
            confirmEnabled = titleInput.draftText.isNotBlank() && bodyInput.draftText.isNotBlank(),
        ) { spec ->
            item {
                SettingsJumpPageWidget(
                    spec = spec,
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.composer_revisions),
                    onClick = { open("revisions") },
                )
            }
            item(key = "composer-title") {
                TopicTitleInput(spec, titleInput)
            }
            composeEditorPanel(
                transformationSpec = spec,
                input = bodyInput,
                title = context.getString(R.string.composer_body),
                placeholder = context.getString(R.string.composer_markdown_hint),
                inputHeight = 120.dp,
                preview = preview,
                onTogglePreview = { preview = !preview },
                onOpenFormat = { showFormatDialog = true },
                onOpenImage = pickImage,
                onOpenAttachment = pickAttachment,
                attachmentLabel = if (attachments.isEmpty()) context.getString(R.string.composer_add_attachment) else context.getString(R.string.composer_inserted_files, attachments.size, attachments.joinToString(context.getString(R.string.composer_post_type_join))),
            )
        }
    }

    if (showFormatDialog) {
        MarkdownFormatDialog(
            visible = true,
            onDismiss = { showFormatDialog = false },
            onInsert = { snippet ->
                showFormatDialog = false
                appendMarkdown(snippet)
            },
        )
    }

}

@Composable
fun EditPostScreen(
    topicId: Long,
    postId: Long,
    onBack: () -> Unit,
) {
    val post = topicDetailFor(topicId)?.posts?.firstOrNull { it.id == postId }
        ?: return LoadFailurePage(R.string.failure_post_not_found, onBack)
    EditPostContent(
        label = stringResource(R.string.composer_floor_label, post.author, post.floor),
        initialBody = post.markdown,
        revisions = LocalForumStore.revisions[postId].orEmpty(),
        save = { LocalForumStore.editedBodies[postId] = it },
        onBack = onBack,
    )
}

@Composable
internal fun EditPostContent(
    label: String,
    initialBody: String,
    save: (String) -> Unit,
    onBack: () -> Unit,
    revisions: List<LocalTopicRevision> = emptyList(),
) {
    val bodyInput = rememberSaveable(saver = TextFieldState.Saver) { TextFieldState(initialBody) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var showFormatDialog by rememberSaveable { mutableStateOf(false) }
    val attachments = remember { mutableStateListOf<String>() }
    fun appendMarkdown(snippet: String) {
        if (bodyInput.draftText.isNotEmpty() && !bodyInput.draftText.endsWith("\n")) bodyInput.draftText += "\n"
        bodyInput.draftText += snippet
        if (!snippet.endsWith("\n")) bodyInput.draftText += "\n"
        preview = false
    }
    val context = rememberAppContext()
    val pickImage = rememberSystemImagePicker { uri ->
        val name = queryDisplayName(context, uri, context.getString(R.string.composer_picked_image))
        attachments.add(name)
        appendMarkdown("![$name]($uri)")
    }
    val pickAttachment = rememberSystemDocumentPicker { uri ->
        val name = queryDisplayName(context, uri, context.getString(R.string.composer_picked_attachment))
        attachments.add(name)
        appendMarkdown("[$name]($uri)")
    }

    SubNavigation { page, open, back ->
        if (page == "revisions") {
            TopicRevisionScreen(
                revisions = revisions,
                currentBody = bodyInput.draftText,
                onBack = back,
                onRestore = { restored ->
                    bodyInput.draftText = restored
                    back()
                },
            )
            return@SubNavigation
        }

        val exit = rememberEditorBack(preview, bodyInput.draftText != initialBody, { preview = false }, onBack)
        ScreenList(
            modifier = Modifier.imePadding(),
            pageTitle = stringResource(R.string.composer_edit_post),
            onBack = exit,
            onConfirm = {
                save(bodyInput.draftText)
                Toast.makeText(context, context.getString(R.string.composer_post_updated), Toast.LENGTH_SHORT).show()
                onBack()
            },
            confirmLabel = stringResource(R.string.composer_save),
            confirmEnabled = bodyInput.draftText.isNotBlank(),
        ) { spec ->
            item {
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    shape = ButtonDefaults.shape,
                    contentPadding = ButtonDefaults.ContentPadding,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Badge(
                        text = label,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    if (preview) {
                        WearHtmlContent(
                            markdown = bodyInput.draftText.ifBlank { stringResource(R.string.composer_empty_content) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                        )
                    } else {
                        EditorField(
                            state = bodyInput,
                            hint = stringResource(R.string.composer_post_hint),
                            singleLine = false,
                            modifier = Modifier.height(editorHeight(120.dp)),
                        )
                    }
                }
            }
            editorActions(
                spec = spec,
                preview = preview,
                onTogglePreview = { preview = !preview },
                onOpenFormat = { showFormatDialog = true },
                onOpenImage = pickImage,
                onOpenAttachment = pickAttachment,
                attachmentLabel = if (attachments.isEmpty()) context.getString(R.string.composer_add_attachment) else context.getString(R.string.composer_inserted_files, attachments.size, attachments.joinToString(context.getString(R.string.composer_post_type_join))),
            )
            item {
                SettingsJumpPageWidget(
                    spec = spec,
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.composer_revisions),
                    onClick = { open("revisions") },
                )
            }
        }
    }

    if (showFormatDialog) {
        MarkdownFormatDialog(
            visible = true,
            onDismiss = { showFormatDialog = false },
            onInsert = { snippet ->
                showFormatDialog = false
                appendMarkdown(snippet)
            },
        )
    }

}

@Composable
private fun EditorField(
    state: TextFieldState,
    hint: String,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    BasicTextField(
        state = state,
        lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(),
        textStyle = MaterialTheme.typography.bodySmall.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        decorator = { field ->
            if (state.text.isEmpty()) {
                AutoMarqueeText(hint, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            field()
        },
    )
}
