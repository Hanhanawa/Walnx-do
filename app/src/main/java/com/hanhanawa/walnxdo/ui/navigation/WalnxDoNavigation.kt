package com.hanhanawa.walnxdo.ui.navigation

import kotlinx.coroutines.flow.first
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.hanhanawa.walnxdo.ui.component.ReportDialog
import com.hanhanawa.walnxdo.ui.state.message
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.ui.state.LocalForumSections
import com.hanhanawa.walnxdo.ui.component.ErrorDialog
import com.hanhanawa.walnxdo.ui.component.LoadingIndicator
import com.hanhanawa.walnxdo.ui.component.CenteredLoading
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import com.hanhanawa.walnxdo.data.TopicLink
import com.hanhanawa.walnxdo.data.parseTopicUrl
import com.hanhanawa.walnxdo.data.parseUserProfileUrl
import com.hanhanawa.walnxdo.data.readClipboardTopic
import com.hanhanawa.walnxdo.ui.component.FullScreenDialog
import androidx.compose.ui.Alignment
import androidx.compose.runtime.SideEffect
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.compose.animation.Crossfade
import android.Manifest
import android.content.ActivityNotFoundException
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalWithComputedDefaultOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.data.browser.CloudflareCookieStore
import com.hanhanawa.walnxdo.data.login.LoginSite
import com.hanhanawa.walnxdo.data.update.AppUpdate
import com.hanhanawa.walnxdo.data.update.UpdateDownloadService
import com.hanhanawa.walnxdo.data.update.installUpdateIntent
import com.hanhanawa.walnxdo.ui.component.AppUpdateDialog
import com.hanhanawa.walnxdo.ui.component.Background
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.screen.settings.UpdateDownloadScreen
import com.hanhanawa.walnxdo.ui.component.OperationsHintOverlay
import com.hanhanawa.walnxdo.ui.component.OperationsHintRegistry
import com.hanhanawa.walnxdo.ui.component.OperationsHost
import com.hanhanawa.walnxdo.ui.component.PostReactionHost
import com.hanhanawa.walnxdo.ui.component.TimeText
import com.hanhanawa.walnxdo.ui.component.WelcomeEntrance
import com.hanhanawa.walnxdo.ui.component.animatedHintAmount
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberCustomDialog
import com.hanhanawa.walnxdo.ui.component.rememberOperationsSceneStrategy
import com.hanhanawa.walnxdo.ui.screen.browser.BrowserPage
import com.hanhanawa.walnxdo.ui.screen.login.LoginScreen
import com.hanhanawa.walnxdo.ui.screen.login.OnboardingScreen
import com.hanhanawa.walnxdo.ui.screen.main.CommunityMenuScreen
import com.hanhanawa.walnxdo.ui.screen.main.HomeCategoryScreen
import com.hanhanawa.walnxdo.ui.screen.main.HomeFilterScreen
import com.hanhanawa.walnxdo.ui.screen.main.HomeScreen
import com.hanhanawa.walnxdo.ui.screen.main.OperationsPanel
import com.hanhanawa.walnxdo.ui.screen.main.ReadingMenuScreen
import com.hanhanawa.walnxdo.ui.screen.notifications.NotificationCategoryScreen
import com.hanhanawa.walnxdo.ui.screen.notifications.NotificationCenterScreen
import com.hanhanawa.walnxdo.ui.screen.profile.ReadLaterScreen
import com.hanhanawa.walnxdo.ui.screen.search.SearchResultsScreen
import com.hanhanawa.walnxdo.ui.screen.search.SearchScreen
import com.hanhanawa.walnxdo.ui.screen.settings.AppUpdateScreen
import com.hanhanawa.walnxdo.ui.screen.settings.UpdateChangelogScreen
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.AppUpdates
import com.hanhanawa.walnxdo.ui.state.ForumViewModel
import com.hanhanawa.walnxdo.ui.state.LoadTrigger
import com.hanhanawa.walnxdo.data.NotificationAccess
import com.hanhanawa.walnxdo.data.cancelForumNotification
import com.hanhanawa.walnxdo.data.forumNotificationAccess
import com.hanhanawa.walnxdo.data.postForumNotification
import com.hanhanawa.walnxdo.ui.state.SystemNotificationLevel
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.PrefValues
import com.hanhanawa.walnxdo.ui.theme.ThemeSettings
import com.hanhanawa.walnxdo.ui.state.SearchHistoryState

@Composable
internal fun WalnxDoNavigation(
    forum: ForumViewModel,
    themeSettings: ThemeSettings,
    onThemeSettingsChanged: (ThemeSettings) -> Unit,
    welcomeEntrance: WelcomeEntrance? = null,
    notificationOwner: Long? = null,
    onNotificationHandled: () -> Unit = {},
) {
    val duration = if (LocalReduceMotion.current) 0 else 300
    Crossfade(
        targetState = AppPreferences.onboardingCompleted,
        animationSpec = tween(duration),
        label = "onboarding-to-home",
    ) { completed ->
        if (completed) {
            MainNavigation(themeSettings, onThemeSettingsChanged, forum, notificationOwner, onNotificationHandled)
            return@Crossfade
        }
        AppScaffold(
            timeText = { TimeText() },
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                OnboardingScreen(
                    welcomeEntrance = welcomeEntrance,
                    onFinish = AppPreferences::markOnboardingCompleted,
                    onSignIn = forum::signIn,
                    onPassword = forum::signInWithPassword,
                    onAuthorize = forum::authorize,
                )
            }
        }
    }
}

internal val LocalWebLinks = compositionLocalWithComputedDefaultOf { LocalUriHandler.currentValue }

@Composable
private fun MainNavigation(
    themeSettings: ThemeSettings,
    onThemeSettingsChanged: (ThemeSettings) -> Unit,
    forum: ForumViewModel,
    notificationOwner: Long?,
    onNotificationHandled: () -> Unit,
) {
    LaunchedEffect(forum) { forum.start() }
    val context = rememberAppContext()
    val updates = viewModel { AppUpdates(context.applicationContext) }
    if (forum.initializing) return CenteredLoading()
    val backStack = rememberNavBackStack(AppRoute.Home)
    val currentTheme = rememberUpdatedState(themeSettings)
    val navigator = remember(backStack, forum.sections) { Navigator(backStack) }
    val system = LocalUriHandler.current
    fun openBrowser(url: String, verification: Boolean = false) {
        if (navigator.top !is AppRoute.Browser) navigator.open(AppRoute.Browser(url, verification))
    }
    fun openForumLink(uri: String): Boolean {
        parseTopicUrl(uri)?.let { link ->
            navigator.open(AppRoute.Topic(link.topicId, floor = link.floor))
            return true
        }
        parseUserProfileUrl(uri)?.let { username ->
            navigator.open(AppRoute.UserProfile(username))
            return true
        }
        return false
    }
    val openVerification = { openBrowser(LoginSite.CHALLENGE, verification = true) }
    val links = remember(navigator, system) {
        object : UriHandler {
            override fun openUri(uri: String) {
                if (openForumLink(uri)) return
                if (!uri.startsWith("https:", ignoreCase = true)) return system.openUri(uri)
                openBrowser(uri)
            }
        }
    }
    val searchHistory = remember(forum.sections) { SearchHistoryState() }
    val actions = forum.actions
    val mainPanelPull = remember { mutableFloatStateOf(0f) }
    val hintRegistry = remember { OperationsHintRegistry() }
    // Null follows settings. An explicit All selection overrides the default category.
    val defaultCategory = AppPreferences.defaultCategory
    var categoryOverride by rememberSaveable(forum.sections, defaultCategory) { mutableStateOf<String?>(null) }
    var pendingCategory by rememberSaveable(forum.sections) { mutableStateOf<String?>(null) }
    val requestedCategory = (categoryOverride ?: defaultCategory).toLongOrNull()
    val selectedCategory = LocalForumStore.categories.firstOrNull { it.id == requestedCategory }
    val pop = navigator::back
    // Operations marks an overlay in the back stack, not a NavDisplay destination.
    val stack = navigator.entries
    val displayBackStack = stack.filterNot { it == AppRoute.Operations }
    val topContentRoute = displayBackStack.lastOrNull()
    // Wait for the filter page or operations panel to close before fetching.
    if (stack.lastOrNull() == AppRoute.Home) {
        val categoryId = if (forum.site.loading || forum.site.failure != null) requestedCategory else selectedCategory?.id
        val sort = AppPreferences.homeFeedSort
        val tag = AppPreferences.homeFeedTag
        LaunchedEffect(forum.sections, categoryId, sort, tag) {
            forum.filterFeed(categoryId, sort, tag)
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val listing = topContentRoute is AppRoute.Messages
    val chatWindow = (topContentRoute as? AppRoute.Chat)?.window
    val liveSections = forum.sections
    val hostView = LocalView.current
    val systemHaptics = LocalHapticFeedback.current
    val haptics = remember(systemHaptics) {
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                if (hapticFeedbackType != HapticFeedbackType.LongPress || AppPreferences.longPressHaptics) {
                    systemHaptics.performHapticFeedback(hapticFeedbackType)
                }
            }
        }
    }
    var clipboardTopic by remember(liveSections) { mutableStateOf<TopicLink?>(null) }
    val alertLevel = AppPreferences.systemNotificationLevel.takeIf {
        AppPreferences.systemNotificationsEnabled && it != SystemNotificationLevel.Silent
    }
    var firstDestination by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(liveSections, topContentRoute) {
        val first = firstDestination
        firstDestination = false
        val owner = liveSections.accountId
        val last = AppPreferences.readingPosition(owner) ?: return@LaunchedEffect
        if (!last.reopen || topContentRoute != AppRoute.Home) return@LaunchedEffect
        // Consume once. Returning Home deliberately must not reopen the topic next launch.
        AppPreferences.saveReadingPosition(owner, last.copy(reopen = false))
        if (first && notificationOwner == null && stack.size == 1 && forum.feed.failure == null) {
            navigator.open(AppRoute.Topic(last.topicId))
        }
    }
    LaunchedEffect(liveSections, alertLevel) { context.cancelForumNotification() }
    LaunchedEffect(notificationOwner, liveSections, forum.restorePending) {
        val owner = notificationOwner ?: return@LaunchedEffect
        if (forum.restorePending) return@LaunchedEffect
        onNotificationHandled()
        if (owner == liveSections.accountId && alertLevel != null && navigator.top != AppRoute.NotificationCenter) {
            if (navigator.top == AppRoute.Operations) pop()
            navigator.open(AppRoute.NotificationCenter)
        }
    }
    LaunchedEffect(lifecycle, liveSections, listing, chatWindow, alertLevel, context) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val level = alertLevel?.takeIf { context.forumNotificationAccess() == NotificationAccess.Allowed }
            liveSections.live(listing, chatWindow, level) { owner ->
                if (liveSections === forum.sections && AppPreferences.systemNotificationsEnabled &&
                    AppPreferences.systemNotificationLevel == level
                ) context.postForumNotification(owner)
            }
        }
    }
    val topicRoute = topContentRoute as? AppRoute.Topic
    val visibleLoad = topicRoute?.let { forum.topicLoad(it.id) }
    LaunchedEffect(topicRoute, visibleLoad) {
        if (topicRoute == null || visibleLoad?.failure != ForumFailure.VerificationRequired || visibleLoad.verificationOpened) {
            return@LaunchedEffect
        }
        if (!visibleLoad.canOpenVerification) return@LaunchedEffect
        visibleLoad.verificationOpened = true
        openVerification()
    }
    val download by UpdateDownloadService.task.collectAsStateWithLifecycle()
    fun openDownload() {
        if (navigator.top != AppRoute.UpdateDownload) navigator.open(AppRoute.UpdateDownload)
    }
    fun startDownload(update: AppUpdate) {
        UpdateDownloadService.start(context, update)
        openDownload()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(context, R.string.update_permission_denied, Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        updates.selected?.let(::startDownload)
    }
    fun requestDownload(update: AppUpdate) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return startDownload(update)
        updates.selected = update
        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    // Keep Home only for a direct jump from the feed to a topic.
    var feedTopic by remember { mutableStateOf<AppRoute.Topic?>(null) }
    val canKeepFeed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && !LocalReduceMotion.current
    val keepFeed = canKeepFeed && displayBackStack.size == 2 && displayBackStack.first() == AppRoute.Home &&
        feedTopic != null && topContentRoute === feedTopic
    if (!keepFeed && feedTopic != null) SideEffect { feedTopic = null }
    val feedDecorators = remember {
        listOf(SceneDecoratorStrategy<NavKey> { scene ->
            val home = scene.previousEntries.singleOrNull()
            if (home != null && scene.entries.size == 1) FeedTopicScene(scene, home) else scene
        })
    }
    val operationsOnTop = stack.lastOrNull() == AppRoute.Operations
    val homeOperationsOpen = stack.indexOf(AppRoute.Home).let { index ->
        index >= 0 && stack.getOrNull(index + 1) == AppRoute.Operations
    }
    val homeOperationsActive = homeOperationsOpen && operationsOnTop
    val activeHintKey: Any? = topContentRoute
    val activeHint = activeHintKey?.let { hintRegistry[it] }
    val hintAmount = animatedHintAmount(!operationsOnTop && activeHint?.state?.visible == true)
    AppScaffold(
        timeText = {
            Box(Modifier.offset { IntOffset(0, (7.dp * hintAmount.value).roundToPx()) }) {
                TimeText()
            }
        },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        PostReactionHost {
        val legacyBack = remember { LegacyBack() }
        CompositionLocalProvider(
            LocalBack provides legacyBack,
            LocalWebLinks provides links,
            LocalHapticFeedback provides haptics,
            LocalForumActions provides actions,
            LocalForumSections provides forum.sections,
        ) {
        ReportDialog()
        FullScreenDialog(visible = actions.sending, onDismissRequest = actions::cancel) {
            LoadingIndicator(Modifier.align(Alignment.Center))
        }
        actions.notice?.let { message ->
            if (message == R.string.forum_enqueued || message == R.string.topic_post_reported_feedback) {
                LaunchedEffect(actions, message) {
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    actions.dismiss()
                }
                return@let
            }
            ErrorDialog(
                title = stringResource(R.string.app_name),
                message = stringResource(message),
                onDismiss = actions::dismiss,
            )
        }
        var skipVersion by rememberSaveable { mutableStateOf(false) }
        fun selectUpdate(update: AppUpdate) {
            updates.selected = update
            skipVersion = updates.isSkipped(update)
        }
        val updateDialog = rememberCustomDialog { dismiss ->
            val update = updates.selected
            if (update != null && (topContentRoute == AppRoute.Home || topContentRoute == AppRoute.AppUpdate)) {
                AppUpdateDialog(
                    update, alternative = updates.available.firstOrNull { it.code != update.code },
                    onSelect = ::selectUpdate, skipVersion = skipVersion, onSkipChange = { skipVersion = it },
                    onChangelog = { navigator.open(AppRoute.UpdateChangelog) },
                    onDismiss = dismiss,
                    onConfirm = {
                        dismiss()
                        updates.setSkipped(update, skipVersion)
                        if (!skipVersion) requestDownload(update)
                    },
                )
            }
        }
        fun showUpdate(update: AppUpdate) {
            selectUpdate(update)
            updateDialog.show()
        }
        val installDialog = rememberCustomDialog { dismiss ->
            val task = download ?: return@rememberCustomDialog
            val file = task.file ?: return@rememberCustomDialog
            ConfirmDialog(
                visible = true,
                title = stringResource(R.string.update_install_title),
                message = stringResource(R.string.app_version, task.update.name, task.update.code),
                onDismiss = dismiss,
                onConfirm = {
                    dismiss()
                    try {
                        context.startActivity(context.installUpdateIntent(file))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, R.string.update_installer_unavailable, Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
        LaunchedEffect(updates.result, operationsOnTop) {
            if (navigator.top != AppRoute.Home || updateDialog.isShown || installDialog.isShown) return@LaunchedEffect
            val update = updates.automaticPrompt() ?: return@LaunchedEffect
            if (download?.active == true || download?.update?.code == update.code) return@LaunchedEffect
            showUpdate(update)
        }
        NavDisplay(
            modifier = Modifier.legacyBackGesture(legacyBack),
            backStack = displayBackStack,
            onBack = pop,
            sceneDecoratorStrategies = if (keepFeed) feedDecorators else emptyList(),
            sceneStrategies = listOf(
                rememberOperationsSceneStrategy(
                    isUserSwipeEnabled = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA ||
                        (legacyBack.allowSwipe && !operationsOnTop)),
                ),
            ),
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
            entryProvider = withPageTransitions(LocalReduceMotion.current, entryProvider<NavKey> {
                entry<AppRoute.Home> {
                    Background {
                        OperationsHost(
                            menuKey = "home-operations",
                            menuOpen = homeOperationsOpen,
                            menuActive = homeOperationsActive,
                            pullState = mainPanelPull,
                            hintRegistry = hintRegistry,
                            hintKey = AppRoute.Home,
                            hintActive = topContentRoute == AppRoute.Home,
                            menuContent = { onClosing ->
                                OperationsPanel(
                                    onBack = {
                                        pendingCategory?.let { categoryOverride = it }
                                        pendingCategory = null
                                        if (navigator.top == AppRoute.Operations) pop()
                                    },
                                    onClosing = onClosing,
                                    onOpenSearch = {
                                        clipboardTopic = if (AppPreferences.clipboardLink && hostView.hasWindowFocus() &&
                                            lifecycle.currentState == Lifecycle.State.RESUMED
                                        ) context.readClipboardTopic() else null
                                        navigator.open(AppRoute.Search)
                                    },
                                    onOpenCreateTopic = { navigator.open(AppRoute.CreateTopic()) },
                                    onOpenFilter = { navigator.open(AppRoute.HomeFilter) },
                                    onRefresh = forum::refresh,
                                    selectedCategory = selectedCategory?.name,
                                    onOpenCategories = { navigator.open(AppRoute.HomeCategories) },
                                    closeRequested = pendingCategory != null,
                                    isRefreshing = forum.feed.refreshing || forum.feed.retrying,
                                )
                            },
                        ) {
                            HomeScreen(
                                onOpenTopic = { id ->
                                    val topic = AppRoute.Topic(id)
                                    if (navigator.top == AppRoute.Home) {
                                        if (canKeepFeed) feedTopic = topic
                                        navigator.open(topic)
                                    }
                                },
                                onOpenSettings = { navigator.open(AppRoute.Settings) },
                                onOpenPanel = { if (!homeOperationsOpen) navigator.open(AppRoute.Operations) },
                                hasOperationsPanel = true,
                                feed = forum.feed,
                                onRetry = forum::retryFeed,
                                onDismissFailure = forum::dismissFeedFailure,
                                onLoadMore = forum::loadNextPage,
                                selectedCategory = selectedCategory,
                                onOpenUserProfile = { navigator.open(AppRoute.UserProfile(it)) },
                                onOpenReading = { navigator.open(AppRoute.ReadingMenu) },
                                onOpenCommunity = { navigator.open(AppRoute.CommunityMenu) },
                                 onOpenNotificationCenter = { navigator.open(AppRoute.NotificationCenter) },
                                 onOpenBadges = { navigator.open(AppRoute.UserList(it, "badges")) },
                                 onOpenTrust = { navigator.open(AppRoute.Utility("trust")) },
                                 onLogout = forum::logOut,
                                onVerifyFeed = openVerification.takeIf { stack.last() == AppRoute.Home },
                                onOpenLogin = { navigator.open(AppRoute.Login) },
                            )
                        }
                    }
                }
                entry<AppRoute.ReadingMenu> {
                    Background {
                        ReadingMenuScreen(
                            onOpenPersonalList = { navigator.open(AppRoute.PersonalList(it)) },
                            onOpenReadLater = { navigator.open(AppRoute.ReadLater) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.CommunityMenu> {
                    Background {
                        CommunityMenuScreen(
                            onOpenPersonalList = { navigator.open(AppRoute.PersonalList(it)) },
                            onOpenMessages = { navigator.open(AppRoute.Messages(it)) },
                            onOpenUtility = { navigator.open(AppRoute.Utility(it)) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.HomeCategories> {
                    Background {
                        HomeCategoryScreen(
                            site = forum.site,
                            onRetry = { forum.loadSite(trigger = LoadTrigger.Retry) },
                            selectedCategory = selectedCategory?.id?.toString(),
                            onBack = pop,
                            onChoose = { value ->
                                if (pendingCategory == null) {
                                    pendingCategory = value.ifEmpty { PrefValues.DefaultCategoryAll }
                                    pop()
                                }
                            },
                        )
                    }
                }
                entry<AppRoute.HomeFilter> {
                    Background {
                        HomeFilterScreen(
                            onBack = pop,
                            onJumpTopic = { navigator.open(AppRoute.Topic(it)) },
                        )
                    }
                }
                entry<AppRoute.ReadLater> {
                    Background {
                        ReadLaterScreen(
                            request = forum.sections.unread,
                            onBack = pop,
                            onOpenTopic = { navigator.open(AppRoute.Topic(it)) },
                        )
                    }
                }
                entry<AppRoute.Search> {
                    Background {
                        val link = clipboardTopic
                        if (link != null && AppPreferences.clipboardLink && topContentRoute == AppRoute.Search) {
                            ConfirmDialog(
                                visible = true,
                                title = stringResource(R.string.clipboard_topic_open),
                                message = link.url,
                                icon = Icons.Rounded.ContentPaste,
                                onDismiss = { clipboardTopic = null },
                                onConfirm = {
                                    clipboardTopic = null
                                    if (navigator.top == AppRoute.Search && AppPreferences.clipboardLink) {
                                        navigator.open(AppRoute.Topic(link.topicId, floor = link.floor))
                                    }
                                },
                            )
                        }
                        SearchScreen(
                            history = searchHistory,
                            onBack = pop,
                            onOpenResults = { query -> navigator.open(AppRoute.SearchResults(query)) },
                        )
                    }
                }
                entry<AppRoute.SearchResults> { route ->
                    Background {
                        val request = forum.sections.search(route.query.trim())
                        LaunchedEffect(request) { request.open() }
                        SearchResultsScreen(
                            query = route.query,
                            request = request,
                            onBack = pop,
                            onEdit = pop,
                            onOpenTopicPost = navigator::openTopicPost,
                            onOpenTopic = { navigator.open(AppRoute.Topic(it)) },
                            onOpenUser = { navigator.open(AppRoute.UserProfile(it)) },
                        )
                    }
                }
                entry<AppRoute.NotificationCenter> {
                    Background {
                        val request = forum.sections.notifications
                        LaunchedEffect(request) { request?.open() }
                        NotificationCenterScreen(
                            request = request,
                            onBack = pop,
                            onOpenCategory = { navigator.open(AppRoute.NotificationCategory(it)) },
                        )
                    }
                }
                entry<AppRoute.NotificationCategory> { route ->
                    Background {
                        val request = forum.sections.notifications
                        LaunchedEffect(request) { request?.open() }
                        NotificationCategoryScreen(
                            categoryKey = route.category,
                            request = request,
                            onOpenUser = { navigator.open(AppRoute.UserProfile(it)) },
                            onOpenReview = { navigator.open(AppRoute.Utility("pending")) },
                            onOpenChannel = { channelId ->
                                navigator.open(channelId?.let { AppRoute.Chat(it) } ?: AppRoute.Messages("chat"))
                            },
                            onOpenTopic = { id, post, floor -> navigator.open(AppRoute.Topic(id, postId = post, floor = floor)) },
                            onBack = pop,
                        )
                    }
                }
                settingsEntries(navigator, currentTheme, onThemeSettingsChanged)
                entry<AppRoute.AppUpdate> {
                    Background {
                        AppUpdateScreen(
                            updates.result, updates.automatic, updates.betaEnabled,
                            onCheck = updates::checkNow, onAutomaticChange = updates::changeAutomatic,
                            onBetaChange = updates::changeBeta, download = download, onSelect = ::showUpdate,
                            onOpenDownload = ::openDownload, onInstall = installDialog::show, onBack = pop,
                        )
                    }
                }
                entry<AppRoute.UpdateChangelog> {
                    Background { UpdateChangelogScreen(updates.selected?.changelog, onBack = pop) }
                }
                entry<AppRoute.UpdateDownload> {
                    val task = download
                    LaunchedEffect(task?.file) {
                        if (navigator.top != AppRoute.UpdateDownload) return@LaunchedEffect
                        if (task == null) return@LaunchedEffect pop()
                        if (task.file != null) {
                            pop()
                            installDialog.show()
                        }
                    }
                    if (task != null) Background {
                        UpdateDownloadScreen(task, onBack = pop, onRetry = { requestDownload(task.update) })
                    }
                }
                entry<AppRoute.Login> {
                    Background {
                        LoginScreen(
                            onBack = pop,
                            onSignIn = forum::signIn,
                            onPassword = forum::signInWithPassword,
                            onAuthorize = forum::authorize,
                            onSignedIn = pop,
                        )
                    }
                }
                entry<AppRoute.Browser> { route ->
                    Background {
                        BrowserPage(route.url, route.verification) {
                            if (navigator.top == route) {
                                val previous = navigator.entries.dropLast(1).lastOrNull() as? AppRoute.Topic
                                pop()
                                if (route.verification && CloudflareCookieStore.hasClearance()) {
                                    forum.retryAfterVerification(previous?.id, previous?.postId, previous?.floor)
                                }
                            }
                        }
                    }
                }
                topicEntries(navigator, forum, topContentRoute)
                profileAndMessageEntries(navigator, forum, hintRegistry, topContentRoute)
            }),
        )
        }
        OperationsHintOverlay(
            { hintAmount.value },
            {
                if (activeHintKey == AppRoute.Home) {
                    mainPanelPull.floatValue
                } else {
                    activeHint?.pull?.floatValue ?: 0f
                }
            },
            activeHint?.state?.title,
        )
        }
    }
}
