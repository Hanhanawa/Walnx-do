package com.hanhanawa.walnxdo.ui.screen.topic

import com.hanhanawa.walnxdo.ui.component.rememberDialogExit
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.ComposeFloatingActionBar
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.LongPressMenuButton
import com.hanhanawa.walnxdo.ui.component.LongPressMenuPage
import com.hanhanawa.walnxdo.ui.component.MarkdownDocument
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.ReadingReturnChip
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.markdown.LocalReadingDocument
import com.hanhanawa.walnxdo.ui.component.markdown.rememberReadingDocument
import com.hanhanawa.walnxdo.ui.component.screenContentWidth
import com.hanhanawa.walnxdo.ui.navigation.AppRoute
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// The page and article headers precede the document items.
private const val BodyStart = 2

@Composable
internal fun TopicReaderScreen(
    route: AppRoute.TopicReader,
    onBack: () -> Unit,
    onOpenMermaid: () -> Unit,
) {
    val title = stringResource(R.string.reader_mode)
    val detail = rememberTopicPostView(route.topicId)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val post = detail.posts.firstOrNull { it.floor == 1 && it.id == route.postId }
    if (post == null || post.content.isBlank()) {
        ScreenList(pageTitle = title, onBack = onBack) { spec ->
            item { EmptyState(spec, Icons.Rounded.Info, stringResource(R.string.reader_unavailable)) }
        }
        return
    }
    ReadingProgress(route.topicId) { post }
    val state = rememberTransformingLazyColumnState()
    val insets = readingJumpInsets()
    val prepared = rememberReadingDocument(post)
    CompositionLocalProvider(LocalReadingDocument provides prepared) {
        MarkdownDocument(
            markdown = post.content,
            format = post.format,
            loadPostImages = post.cooked != null,
            onOpenMermaid = { onOpenMermaid() },
            reveal = { state.scrollItemToTop(BodyStart + it, insets) },
        ) { document, gutter ->
            if (document == null || document.itemCount == 0) {
                ScreenList(pageTitle = title, onBack = onBack, isLoading = document == null) { spec ->
                    if (document != null) item { EmptyState(spec, Icons.Rounded.Info, stringResource(R.string.reader_mode_empty)) }
                }
                return@MarkdownDocument
            }
            val headings = document.headings
            val scope = rememberCoroutineScope()
            val active = LocalScreenIsActive.current
            var positioned by rememberSaveable(route.postId) { mutableStateOf(false) }
            var contents by remember { mutableStateOf(false) }
            var previous by rememberSaveable { mutableIntStateOf(-1) }
            var previousOffset by rememberSaveable { mutableIntStateOf(0) }
            var lastBlock by rememberSaveable { mutableIntStateOf(-1) }
            var lastOffset by rememberSaveable { mutableIntStateOf(0) }
            var lastTop by rememberSaveable { mutableStateOf<Int?>(null) }
            var previousTop by rememberSaveable { mutableStateOf<Int?>(null) }
            var chapterBlock by rememberSaveable(route.postId) { mutableIntStateOf(route.block) }
            var previousChapter by rememberSaveable { mutableIntStateOf(-1) }
            var offerReturn by remember { mutableStateOf(false) }
            var jumping by remember { mutableStateOf(false) }
            val width = (screenContentWidth() - gutter * 2).coerceAtLeast(1.dp)
            val label = stringResource(R.string.reader_origin)

            fun captureBlock(chapter: Int? = null) {
                val item = state.layoutInfo.visibleItems.firstOrNull { it.index == state.anchorItemIndex } ?: return
                if (item.index < BodyStart) return
                lastBlock = item.index - BodyStart
                lastOffset = state.anchorItemScrollOffset
                lastTop = item.offset
                chapterBlock = chapter ?: lastBlock
            }

            LaunchedEffect(active, document) {
                if (!active || positioned) return@LaunchedEffect
                if (route.block in 0 until document.itemCount) {
                    val target = BodyStart + route.block
                    state.scrollToItem(target)
                    withFrameNanos { }
                    val item = state.layoutInfo.visibleItems.firstOrNull { it.index == target }
                    if (item != null) {
                        val center = item.offset + item.transformedHeight * route.fraction.coerceIn(0f, 1f)
                        state.scrollBy(center - state.layoutInfo.viewportSize.height / 2f)
                        withFrameNanos { }
                        captureBlock(route.block)
                    }
                }
                positioned = true
            }
            // Keep the reading position while scrolling back to the menu.
            LaunchedEffect(state, document) {
                var tracking = false
                snapshotFlow { state.isScrollInProgress }.collect { scrolling ->
                    if (scrolling) {
                        tracking = positioned && !jumping
                        if (tracking) offerReturn = false
                    } else if (tracking) {
                        tracking = false
                        if (!jumping && state.canScrollBackward && state.lastScrolledForward) captureBlock()
                    }
                }
            }
            fun restore() {
                if (jumping || previous < 0) return
                jumping = true
                offerReturn = false
                scope.launch {
                    try {
                        state.restoreReadingAnchor(previous, previousOffset, previousTop)
                        lastBlock = previous - BodyStart
                        lastOffset = previousOffset
                        lastTop = previousTop
                        chapterBlock = previousChapter
                        previous = -1
                    } finally { jumping = false }
                }
            }
            val menu = buildList {
                if (headings.isNotEmpty()) {
                    add(IconAction(Icons.AutoMirrored.Rounded.List, stringResource(R.string.reader_contents)) { contents = true })
                }
                if (previous >= 0) add(IconAction(Icons.Rounded.Restore, stringResource(R.string.return_to_reading_position, label)) { restore() })
            }
            Box(Modifier.fillMaxSize()) {
                OperationList(
                    menuKey = "reader-${post.id}", pageTitle = title, onBack = onBack,
                    listState = state, actions = menu, itemSpacing = 0.dp,
                    onPanelOpening = { offerReturn = false },
                ) { spec ->
                    item(key = "article-${post.id}") {
                        ScaledItem(transformationSpec = spec) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(detail.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                                Text(stringResource(R.string.reader_meta, post.author, post.time),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center)
                            }
                        }
                    }
                    items(document.itemCount, key = { "body-${post.id}-$it" }) { index ->
                        ScaledItem(transformationSpec = spec) {
                            document.Item(index, viewportWidth = width, verticalEdgePadding = 0.dp,
                                modifier = Modifier.padding(horizontal = gutter))
                        }
                    }
                }
                ComposeFloatingActionBar(
                    visible = false, actions = emptyList(), modifier = Modifier.align(Alignment.BottomCenter),
                    hiddenContentVisible = offerReturn && previous >= 0,
                    hiddenContent = { settled ->
                        LaunchedEffect(settled) {
                            if (settled) {
                                delay(ReadingReturnDurationMillis)
                                offerReturn = false
                            }
                        }
                        ReadingReturnChip(label) { if (settled) restore() }
                    },
                )
            }
            if (contents) {
                val current = (headings.lastOrNull { it.blockIndex <= chapterBlock } ?: headings.firstOrNull())?.blockIndex
                val base = headings.minOfOrNull { it.level } ?: 1
                val exit = rememberDialogExit({ contents = false })
                LongPressMenuPage(
                    title = stringResource(R.string.reader_contents),
                    icon = Icons.AutoMirrored.Rounded.List,
                    onDismissRequest = exit.cancel,
                    modifier = exit.modifier,
                ) { spec ->
                    items(headings.size, key = { "heading-${headings[it].blockIndex}" }) { index ->
                        val heading = headings[index]
                        val selected = heading.blockIndex == current
                        LongPressMenuButton(
                            transformationSpec = spec,
                            icon = if (selected) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.List,
                            label = heading.title,
                            secondaryText = if (selected) stringResource(R.string.reader_toc_active) else stringResource(R.string.reader_chapter, index + 1),
                            modifier = Modifier.padding(start = 6.dp * (heading.level - base).coerceAtMost(3)),
                            onClick = {
                                if (!jumping) exit.afterClose {
                                    previous = if (lastBlock < 0) 0 else lastBlock + BodyStart
                                    previousOffset = if (lastBlock < 0) 0 else lastOffset
                                    previousTop = if (lastBlock < 0) null else lastTop
                                    previousChapter = chapterBlock
                                    jumping = true
                                    scope.launch {
                                        try {
                                            if (state.scrollItemToTop(BodyStart + heading.blockIndex, insets)) {
                                                captureBlock(heading.blockIndex)
                                                offerReturn = true
                                            }
                                        } finally { jumping = false }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
