package com.hanhanawa.walnxdo.ui.screen.topic

import com.hanhanawa.walnxdo.model.PostVoting
import com.hanhanawa.walnxdo.ui.state.LocalComposerLimits
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.ui.state.LocalForumSections
import com.hanhanawa.walnxdo.ui.state.newTopicDraftKey
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.forum.PickedAttachment
import androidx.compose.runtime.LaunchedEffect
import com.hanhanawa.walnxdo.ui.state.message
import com.hanhanawa.walnxdo.model.TopicPost
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Category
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
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.CategoryIcon
import com.hanhanawa.walnxdo.ui.state.topicDetailFor
import com.hanhanawa.walnxdo.ui.state.ForumLoad
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.ComposeInputCard
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.EditorActionRow
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.MarkdownFormatDialog
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.ScreenListDefaults
import com.hanhanawa.walnxdo.ui.component.WearHtmlContent
import com.hanhanawa.walnxdo.ui.component.composeEditorPanel
import com.hanhanawa.walnxdo.ui.component.appendMarkdownBlock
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
import com.hanhanawa.walnxdo.ui.state.LocalDraft
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

@Composable
private fun TransformingLazyColumnItemScope.TopicTitleInput(
    spec: TransformationSpec,
    input: TextFieldState,
    placeholder: String? = null,
) {
    ScaledItem(transformationSpec = spec) {
        ComposeInputCard(
            input = input,
            preview = false,
            singleLine = true,
            modifier = Modifier.fillMaxWidth().height(editorHeight(80.dp)),
            title = stringResource(R.string.composer_title),
            placeholder = placeholder ?: stringResource(R.string.composer_title_hint),
        )
    }
}

@Composable
private fun rememberAttachmentPickers(
    files: MutableList<PickedAttachment>,
    names: MutableList<String>,
    onInsert: (String) -> Unit,
): Pair<() -> Unit, () -> Unit> {
    val context = rememberAppContext()
    fun insert(uri: Uri, image: Boolean) {
        val fallback = if (image) R.string.composer_picked_image else R.string.composer_picked_attachment
        val name = queryDisplayName(context, uri, context.getString(fallback))
        files.add(PickedAttachment(context, uri, name))
        names.add(name)
        onInsert(if (image) "![$name]($uri)" else "[$name]($uri)")
    }
    val image = rememberSystemImagePicker { insert(it, image = true) }
    val document = rememberSystemDocumentPicker { insert(it, image = false) }
    return image to document
}

private fun Context.attachmentLabel(names: List<String>): String {
    if (names.isEmpty()) return getString(R.string.composer_add_attachment)
    return getString(R.string.composer_inserted_files, names.size, names.joinToString(getString(R.string.composer_post_type_join)))
}

@Composable
internal fun CreateTopicScreen(
    draftKey: String = "new",
    site: ForumLoad,
    onRetrySite: () -> Unit,
    onSubmit: (LocalDraft, Long) -> Unit,
    onBack: () -> Unit,
) {
    val actions = LocalForumActions.current
    val sections = LocalForumSections.current
    val limits = LocalComposerLimits.current
    val key = rememberSaveable(draftKey) { if (draftKey == "new") newTopicDraftKey() else draftKey }
    val original = remember(key, sections) { LocalForumStore.draft(key) }
    if (draftKey != "new" && original == null) return LoadFailurePage(R.string.failure_draft_not_found, onBack)
    var saved by remember(key) { mutableStateOf(original ?: LocalDraft(key)) }
    val titleInput = rememberSaveable(key, saver = TextFieldState.Saver) { TextFieldState(saved.title) }
    val bodyInput = rememberSaveable(key, saver = TextFieldState.Saver) { TextFieldState(saved.body) }
    var categoryId by rememberSaveable(key) { mutableStateOf(saved.categoryId) }
    var selectedTags by rememberSaveable(key) { mutableStateOf(saved.tags) }
    var selectedType by rememberSaveable(key) { mutableStateOf(saved.archetypeId) }
    var selectedVoting by rememberSaveable(key) { mutableStateOf(saved.postVoting) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var showPublishConfirm by rememberSaveable { mutableStateOf(false) }
    var showFormatDialog by rememberSaveable { mutableStateOf(false) }
    val attachments = rememberSaveable(key) { mutableStateListOf<String>().apply { addAll(saved.attachments) } }
    val files = remember(key) { saved.pickedFiles.toMutableList() }
    val categories = LocalForumStore.composerCategories
    val activeCategory = categories.firstOrNull { it.id == categoryId }
    val types = LocalForumStore.topicTypes.filter {
        it.id != "banner" || actions.canCreateBanner && activeCategory?.restricted == false
    }
    val topicType = types.firstOrNull { it.id == selectedType } ?: types.firstOrNull()
    val voting = when {
        limits.postVotingEnabled == false -> null
        activeCategory?.postVoting == PostVoting.Only -> true
        activeCategory?.postVoting == PostVoting.Default -> selectedVoting ?: true
        activeCategory?.postVoting == PostVoting.Optional -> selectedVoting ?: false
        else -> null
    }
    val minimumTags = activeCategory?.minimumRequiredTags ?: 0
    val tagHint = when {
        selectedTags.size < minimumTags -> stringResource(R.string.composer_tag_need_more, minimumTags - selectedTags.size)
        limits.maxTags != null && selectedTags.size > limits.maxTags ->
            stringResource(R.string.composer_tag_remove, selectedTags.size - limits.maxTags)
        else -> null
    }
    val canTag = LocalForumStore.canTagTopics && activeCategory != null
    val categoryTemplate = activeCategory?.topicTemplate.orEmpty()
    val canChooseTemplate = categoryTemplate.isNotBlank() || sections.templates != null
    val canInsertPoll = actions.canCreatePoll && limits.pollEnabled != false
    val context = rememberAppContext()
    val insertMarkdown: (String) -> Unit = { snippet ->
        bodyInput.appendMarkdownBlock(snippet)
        preview = false
    }
    val (pickImage, pickAttachment) = rememberAttachmentPickers(files, attachments, insertMarkdown)

    SubNavigation { page, open, back ->
        if (page == "category") {
            ChoicePage(
                title = stringResource(R.string.composer_choose_category),
                choices = categories.map { it.id.toString() to it.name },
                selected = categoryId.toString(),
                iconContent = { CategoryIcon(it.toLong()) },
                onBack = back,
                onChoose = { value ->
                    val next = categories.first { it.id == value.toLong() }
                    if (next.id != categoryId) {
                        if (bodyInput.draftText.isBlank() || bodyInput.draftText == categoryTemplate) {
                            bodyInput.draftText = next.topicTemplate
                        }
                        if (next.restricted && selectedType == "banner") selectedType = null
                        categoryId = next.id
                        selectedVoting = null
                    }
                    back()
                },
            )
            return@SubNavigation
        }
        if (page == "type") {
            ChoicePage(
                title = stringResource(R.string.composer_type_title),
                choices = types.map { it.id to it.name },
                selected = topicType?.id.orEmpty(),
                onBack = back,
                onChoose = {
                    selectedType = it
                    back()
                },
            )
            return@SubNavigation
        }
        if (page == "template") {
            TopicTemplatePage(categoryTemplate, titleInput.draftText, back) { title, text ->
                if (titleInput.draftText.isBlank()) titleInput.draftText = title
                if (bodyInput.draftText.isNotBlank() && bodyInput.draftText != categoryTemplate) {
                    insertMarkdown(text)
                    return@TopicTemplatePage back()
                }
                bodyInput.draftText = text
                preview = false
                back()
            }
            return@SubNavigation
        }
        if (page == "tags") {
            TopicTagsPage(categoryId, selectedTags, minimumTags, back) {
                selectedTags = it
                back()
            }
            return@SubNavigation
        }
        if (page == "poll" && canInsertPoll) {
            PollEditor(bodyInput.draftText, back) {
                insertMarkdown(it)
                back()
            }
            return@SubNavigation
        }

        val paste = editorPasteAction {
            bodyInput.draftText += it
            preview = false
        }
        val edited = saved.copy(
            title = titleInput.draftText, body = bodyInput.draftText, categoryId = categoryId,
            tags = selectedTags, archetypeId = selectedType, postVoting = selectedVoting,
            attachments = attachments.toList(), pickedFiles = files.toList(),
        )
        val draft = edited.copy(
            category = activeCategory?.name ?: saved.category,
            archetypeId = topicType?.id ?: selectedType,
            postVoting = voting,
        )
        val unchangedTemplate = categoryTemplate.isNotBlank() && draft.body.trim() == categoryTemplate.trim()
        val canPublish = actions.canCreateTopic && !actions.sending && activeCategory != null &&
            draft.title.isNotBlank() && draft.body.isNotBlank() && !unchangedTemplate && (tagHint == null || canTag)
        val publish = {
            if (canPublish && tagHint != null) open("tags")
            if (canPublish && tagHint == null) showPublishConfirm = true
        }.takeIf { actions.canCreateTopic }
        val saveDraft = {
            val snapshotBody = draft.body
            val uploadedFiles = draft.pickedFiles
            val uploadedAttachments = draft.attachments
            actions.saveDraft(draft) {
                val remote = LocalForumStore.serverDrafts.firstOrNull { it.key == draft.cloudKey } ?: return@saveDraft
                val synced = mergeSavedDraftBody(bodyInput.draftText, snapshotBody, remote.body, uploadedFiles)
                if (synced != null) {
                    bodyInput.draftText = synced
                    val uploadedAddresses = uploadedFiles.mapTo(mutableSetOf()) { it.address }
                    files.removeAll { it.address in uploadedAddresses }
                    attachments.removeAll(uploadedAttachments.toSet())
                }
                saved = edited.copy(body = remote.body, remote = remote, attachments = emptyList(), pickedFiles = emptyList())
                Toast.makeText(context, R.string.draft_synced, Toast.LENGTH_SHORT).show()
            }
        }
        val exit = rememberEditorBack(preview, edited != saved, { preview = false }, onBack)
        ScreenList(
            modifier = Modifier.imePadding(),
            pageTitle = stringResource(R.string.composer_publish_topic),
            listState = rememberEditorListState(preview, inputIndex = 2),
            onBack = exit,
            onConfirm = publish,
            confirmLabel = stringResource(R.string.composer_publish),
            confirmIcon = Icons.AutoMirrored.Rounded.Send,
            confirmEnabled = canPublish,
            itemSpacing = ScreenListDefaults.FormItemSpacing,
        ) { spec ->
            item(key = "composer-title") {
                TopicTitleInput(spec, titleInput, activeCategory?.titlePlaceholder)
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
                        files.clear()
                        attachments.clear()
                        preview = false
                    },
                    IconAction(
                        Icons.Rounded.Save,
                        stringResource(R.string.composer_save_draft),
                        saveDraft,
                        enabled = !actions.sending && edited != saved && (draft.title.isNotBlank() || draft.body.isNotBlank()),
                    ).takeIf { actions.writable },
                )
            }
            item(key = "composer-category") {
                SettingsJumpPageWidget(
                    spec = spec,
                    icon = Icons.Rounded.Category.takeIf { activeCategory == null },
                    iconContent = activeCategory?.let { category -> { CategoryIcon(category.id) } },
                    title = when {
                        activeCategory != null -> stringResource(R.string.composer_category_label, activeCategory.name)
                        categories.isNotEmpty() -> stringResource(R.string.composer_choose_category)
                        site.loading -> stringResource(R.string.wear_loading)
                        site.failure != null -> stringResource(R.string.network_retry)
                        else -> stringResource(R.string.composer_no_categories)
                    },
                    enabled = categories.isNotEmpty() || site.failure != null,
                    description = when {
                        unchangedTemplate -> stringResource(R.string.composer_edit_template)
                        categories.isEmpty() -> site.failure?.let { stringResource(it.message) }
                        else -> null
                    },
                    onClick = {
                        if (categories.isEmpty()) return@SettingsJumpPageWidget onRetrySite()
                        open("category")
                    },
                )
            }
            if (canTag) {
                item(key = "composer-tags") {
                    SettingsJumpPageWidget(
                        spec, stringResource(R.string.composer_choose_tags), { open("tags") },
                        icon = Icons.Rounded.LocalOffer,
                        description = tagHint ?: selectedTags.takeIf { it.isNotEmpty() }?.joinToString(" ") { "#$it" },
                    )
                }
            }
            if (topicType != null && types.size > 1) {
                item(key = "composer-type") {
                    SettingsJumpPageWidget(
                        spec, stringResource(R.string.composer_type_title), { open("type") },
                        icon = Icons.AutoMirrored.Rounded.Article,
                        description = topicType.name,
                    )
                }
            }
            if (voting != null) {
                item(key = "composer-voting") {
                    SettingsSwitchWidget(
                        spec, stringResource(R.string.composer_post_voting), voting,
                        onCheckedChange = { selectedVoting = it },
                        enabled = activeCategory?.postVoting != PostVoting.Only,
                    )
                }
            }
            if (canChooseTemplate) {
                item(key = "composer-template") {
                    SettingsJumpPageWidget(
                        spec, stringResource(R.string.composer_template_title), { open("template") },
                        icon = Icons.Rounded.Description,
                    )
                }
            }
            if (canInsertPoll) {
                item(key = "composer-poll") {
                    SettingsJumpPageWidget(
                        spec, stringResource(R.string.composer_poll_add), { open("poll") },
                        icon = Icons.Rounded.Poll,
                    )
                }
            }
        }

        MarkdownFormatDialog(showFormatDialog, onDismiss = { showFormatDialog = false }, onInsert = insertMarkdown)
        ConfirmDialog(
            visible = showPublishConfirm && canPublish,
            title = stringResource(R.string.composer_publish_confirm),
            message = buildString {
                topicType?.let { append(it.name).append(" · ") }
                append("#").append(draft.category)
                selectedTags.forEach { append(" #$it") }
                if (draft.body.contains("[poll", ignoreCase = true)) append(stringResource(R.string.composer_publish_has_poll))
                append(stringResource(R.string.composer_publish_confirm_note))
            },
            icon = Icons.AutoMirrored.Rounded.Article,
            onDismiss = { showPublishConfirm = false },
            onConfirm = {
                showPublishConfirm = false
                activeCategory?.id?.let { onSubmit(draft, it) }
            },
        )
    }
}

@Composable
private fun OriginalPost(post: TopicPost, onBack: () -> Unit, content: @Composable (String) -> Unit) {
    val actions = LocalForumActions.current
    var result by remember(post.id) { mutableStateOf<ForumResult<String>?>(null) }
    var attempt by remember(post.id) { mutableIntStateOf(0) }
    LaunchedEffect(post.id, attempt) {
        result = null
        result = actions.rawPost(post.id)
    }
    when (val loaded = result) {
        null -> ScreenList(isLoading = true, onBack = onBack) {}
        is ForumResult.Failure -> LoadFailurePage(loaded.reason.message, onBack) { attempt++ }
        is ForumResult.Success -> content(loaded.value)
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
    OriginalPost(mainPost, onBack) { raw -> EditTopicContent(topicId, mainPost, raw, detail.title, onBack) }
}

@Composable
private fun EditTopicContent(topicId: Long, mainPost: TopicPost, raw: String, title: String, onBack: () -> Unit) {
    val actions = LocalForumActions.current
    val titleInput = rememberSaveable(topicId, saver = TextFieldState.Saver) { TextFieldState(title) }
    val bodyInput = rememberSaveable(mainPost.id, saver = TextFieldState.Saver) { TextFieldState(raw) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var showFormatDialog by rememberSaveable { mutableStateOf(false) }
    val files = remember { mutableListOf<PickedAttachment>() }
    val attachments = remember { mutableStateListOf<String>() }
    val context = rememberAppContext()
    val insertMarkdown: (String) -> Unit = { snippet ->
        bodyInput.appendMarkdownBlock(snippet)
        preview = false
    }
    val (pickImage, pickAttachment) = rememberAttachmentPickers(files, attachments, insertMarkdown)

    SubNavigation { page, open, back ->
        if (page == "revisions") {
            TopicRevisionScreen(
                postId = mainPost.id,
                currentBody = bodyInput.draftText,
                onBack = back,
                onRestore = { restored ->
                    bodyInput.draftText = restored
                    back()
                },
            )
            return@SubNavigation
        }

        val hasRevisions = mainPost.canViewHistory && mainPost.editCount > 0
        val exit = rememberEditorBack(
            preview, titleInput.draftText != title || bodyInput.draftText != raw,
            { preview = false }, onBack,
        )
        ScreenList(
            modifier = Modifier.imePadding(),
            pageTitle = stringResource(R.string.composer_edit_topic),
            listState = rememberEditorListState(preview, inputIndex = if (hasRevisions) 3 else 2),
            itemSpacing = ScreenListDefaults.FormItemSpacing,
            onBack = exit,
            onConfirm = {
                actions.edit(
                    topicId, mainPost, titleInput.draftText.takeIf { it != title },
                    bodyInput.draftText.takeIf { it != raw }, files.toList(), onBack,
                )
            },
            confirmLabel = stringResource(R.string.composer_save),
            confirmIcon = Icons.Rounded.Save,
            confirmEnabled = !actions.sending && titleInput.draftText.isNotBlank() && bodyInput.draftText.isNotBlank(),
        ) { spec ->
            if (hasRevisions) item {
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
                attachmentLabel = context.attachmentLabel(attachments),
            )
        }
    }

    MarkdownFormatDialog(showFormatDialog, onDismiss = { showFormatDialog = false }, onInsert = insertMarkdown)
}

@Composable
fun EditPostScreen(
    topicId: Long,
    postId: Long,
    onBack: () -> Unit,
) {
    val post = topicDetailFor(topicId)?.posts?.firstOrNull { it.id == postId }
        ?: return LoadFailurePage(R.string.failure_post_not_found, onBack)
    val actions = LocalForumActions.current
    OriginalPost(post, onBack) { raw ->
        EditPostContent(
            label = stringResource(R.string.composer_floor_label, post.author, post.floor),
            initialBody = raw,
            revisionPostId = postId.takeIf { post.canViewHistory && post.editCount > 0 },
            save = { text, files -> actions.edit(topicId, post, null, text, files, onBack) },
            onBack = onBack,
        )
    }
}

@Composable
internal fun EditPostContent(
    label: String,
    initialBody: String,
    save: (String, List<PickedAttachment>) -> Unit,
    onBack: () -> Unit,
    revisionPostId: Long? = null,
) {
    val bodyInput = rememberSaveable(saver = TextFieldState.Saver) { TextFieldState(initialBody) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var showFormatDialog by rememberSaveable { mutableStateOf(false) }
    val files = remember { mutableListOf<PickedAttachment>() }
    val attachments = remember { mutableStateListOf<String>() }
    val context = rememberAppContext()
    val insertMarkdown: (String) -> Unit = { snippet ->
        bodyInput.appendMarkdownBlock(snippet)
        preview = false
    }
    val (pickImage, pickAttachment) = rememberAttachmentPickers(files, attachments, insertMarkdown)

    SubNavigation { page, open, back ->
        if (page == "revisions" && revisionPostId != null) {
            TopicRevisionScreen(
                postId = revisionPostId,
                currentBody = bodyInput.draftText,
                onBack = back,
                onRestore = { restored ->
                    bodyInput.draftText = restored
                    back()
                },
            )
            return@SubNavigation
        }

        val actions = LocalForumActions.current
        val exit = rememberEditorBack(preview, bodyInput.draftText != initialBody, { preview = false }, onBack)
        ScreenList(
            modifier = Modifier.imePadding(),
            pageTitle = stringResource(R.string.composer_edit_post),
            onBack = exit,
            onConfirm = {
                save(bodyInput.draftText, files.toList())
            },
            confirmLabel = stringResource(R.string.composer_save),
            confirmIcon = Icons.Rounded.Save,
            confirmEnabled = !actions.sending && bodyInput.draftText.isNotBlank(),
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
                attachmentLabel = context.attachmentLabel(attachments),
            )
            if (revisionPostId != null) item {
                SettingsJumpPageWidget(
                    spec = spec,
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.composer_revisions),
                    onClick = { open("revisions") },
                )
            }
        }
    }

    MarkdownFormatDialog(showFormatDialog, onDismiss = { showFormatDialog = false }, onInsert = insertMarkdown)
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

private val draftUploadUrl = Regex("""upload://[^\s)]+""")

private fun mergeSavedDraftBody(
    currentBody: String,
    snapshotBody: String,
    remoteBody: String,
    uploadedFiles: List<PickedAttachment>,
): String? {
    if (currentBody == snapshotBody) return remoteBody
    if (uploadedFiles.isEmpty()) return null
    if (currentBody.startsWith(snapshotBody)) {
        return remoteBody + currentBody.removePrefix(snapshotBody)
    }
    val newUploads = draftUploadUrl.findAll(remoteBody).map { it.value }.toMutableList()
    draftUploadUrl.findAll(snapshotBody).forEach { newUploads.remove(it.value) }
    val localUrls = uploadedFiles.map { it.address }.distinct().filter { "($it)" in snapshotBody }
    if (localUrls.size != newUploads.size) return null
    return localUrls.zip(newUploads).fold(currentBody) { text, (local, short) ->
        text.replace("($local)", "($short)")
    }
}
