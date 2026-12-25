package com.hanhanawa.walnxdo.ui.navigation

import com.hanhanawa.walnxdo.ui.screen.topic.TopicReaderScreen
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.compose.animation.Crossfade
import android.Manifest
import android.content.ActivityNotFoundException
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.compositionLocalWithComputedDefaultOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.update.AppUpdate
import com.hanhanawa.walnxdo.data.update.UpdateDownloadService
import com.hanhanawa.walnxdo.data.update.installUpdateIntent
import com.hanhanawa.walnxdo.model.Conversation
import com.hanhanawa.walnxdo.model.LocalProfileData
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.directThread
import com.hanhanawa.walnxdo.model.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.AppUpdateDialog
import com.hanhanawa.walnxdo.ui.component.Background
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.ModuleDownloadScreen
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
import com.hanhanawa.walnxdo.ui.screen.about.AboutScreen
import com.hanhanawa.walnxdo.ui.screen.about.LicenseDetailPage
import com.hanhanawa.walnxdo.ui.screen.about.LicensePage
import com.hanhanawa.walnxdo.ui.screen.browser.BrowserPage
import com.hanhanawa.walnxdo.ui.screen.login.LoginScreen
import com.hanhanawa.walnxdo.ui.screen.login.OnboardingScreen
import com.hanhanawa.walnxdo.ui.screen.main.CommunityMenuScreen
import com.hanhanawa.walnxdo.ui.screen.main.HomeCategoryScreen
import com.hanhanawa.walnxdo.ui.screen.main.HomeFilterScreen
import com.hanhanawa.walnxdo.ui.screen.main.HomeScreen
import com.hanhanawa.walnxdo.ui.screen.main.OperationsPanel
import com.hanhanawa.walnxdo.ui.screen.main.ReadingMenuScreen
import com.hanhanawa.walnxdo.ui.screen.messages.ChatScreen
import com.hanhanawa.walnxdo.ui.screen.messages.MessagesScreen
import com.hanhanawa.walnxdo.ui.screen.notifications.NotificationCategoryScreen
import com.hanhanawa.walnxdo.ui.screen.notifications.NotificationCenterScreen
import com.hanhanawa.walnxdo.ui.screen.notifications.NotificationsScreen
import com.hanhanawa.walnxdo.ui.screen.profile.PersonalContentScreen
import com.hanhanawa.walnxdo.ui.screen.profile.ProfilePreferenceScreen
import com.hanhanawa.walnxdo.ui.screen.profile.ReadLaterScreen
import com.hanhanawa.walnxdo.ui.screen.profile.UserListScreen
import com.hanhanawa.walnxdo.ui.screen.profile.UserProfileScreen
import com.hanhanawa.walnxdo.ui.screen.profile.UtilityPageScreen
import com.hanhanawa.walnxdo.ui.screen.search.SearchResultsScreen
import com.hanhanawa.walnxdo.ui.screen.search.SearchScreen
import com.hanhanawa.walnxdo.ui.screen.settings.AccountSecurityScreen
import com.hanhanawa.walnxdo.ui.screen.settings.AppUpdateScreen
import com.hanhanawa.walnxdo.ui.screen.settings.UpdateChangelogScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ContentFilterScreen
import com.hanhanawa.walnxdo.ui.screen.settings.DataStorageScreen
import com.hanhanawa.walnxdo.ui.screen.settings.DisplayTouchScreen
import com.hanhanawa.walnxdo.ui.screen.settings.GeneralSettingsScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ReadingSettingsScreen
import com.hanhanawa.walnxdo.ui.screen.settings.SettingsScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ThemeColorSpecScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ThemeCustomColorScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ThemePaletteScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ThemeSettingsScreen
import com.hanhanawa.walnxdo.ui.screen.topic.CodeViewerScreen
import com.hanhanawa.walnxdo.ui.screen.topic.CreateTopicScreen
import com.hanhanawa.walnxdo.ui.screen.topic.EditPostContent
import com.hanhanawa.walnxdo.ui.screen.topic.EditPostScreen
import com.hanhanawa.walnxdo.ui.screen.topic.EditTopicScreen
import com.hanhanawa.walnxdo.ui.screen.topic.MermaidViewerScreen
import com.hanhanawa.walnxdo.ui.screen.topic.PostActionsScreen
import com.hanhanawa.walnxdo.ui.screen.topic.ReplyEditorScreen
import com.hanhanawa.walnxdo.ui.screen.topic.TableViewerScreen
import com.hanhanawa.walnxdo.ui.screen.topic.TopicScreen
import com.hanhanawa.walnxdo.ui.screen.topic.TopicTimelineScreen
import com.hanhanawa.walnxdo.ui.screen.topic.TopicToolsScreen
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.AppUpdates
import com.hanhanawa.walnxdo.ui.state.DraftTarget
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.PrefValues
import com.hanhanawa.walnxdo.ui.theme.ThemeSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WalnxDoNavigation(
    themeSettings: ThemeSettings,
    onThemeSettingsChanged: (ThemeSettings) -> Unit,
    welcomeEntrance: WelcomeEntrance? = null,
) {
    val duration = if (LocalReduceMotion.current) 0 else 300
    Crossfade(
        targetState = AppPreferences.onboardingCompleted,
        animationSpec = tween(duration),
        label = "onboarding-to-home",
    ) { completed ->
        if (completed) {
            MainNavigation(themeSettings, onThemeSettingsChanged)
            return@Crossfade
        }
        AppScaffold(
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
) {
    val context = rememberAppContext()
    val backStack = rememberNavBackStack(AppRoute.Home)
    val system = LocalUriHandler.current
    val links = remember(backStack, system) {
        object : UriHandler {
            override fun openUri(uri: String) {
                if (!uri.startsWith("https:", ignoreCase = true)) return system.openUri(uri)
                if (backStack.last() !is AppRoute.Browser) backStack.add(AppRoute.Browser(uri))
            }
        }
    }
    val searchHistory = remember { mutableStateListOf<String>() }
    val localReplies = remember { mutableStateMapOf<Long, List<TopicPost>>() }
    var timelineJump by remember { mutableStateOf<Pair<AppRoute.Topic, Long>?>(null) }
    val localConversations = LocalForumStore.conversations
    val startChat: (String) -> Unit = { username ->
        val existing = localConversations.directThread(username)
        val threadId = existing?.id ?: run {
            val newId = LocalForumStore.nextConversationId(localConversations)
            localConversations.add(
                Conversation(
                    id = newId,
                    title = username,
                    peerUsername = username,
                    avatar = username.take(1).uppercase(),
                    lastMessage = "",
                    time = "",
                    messages = emptyList(),
                ),
            )
            newId
        }
        backStack.add(AppRoute.Chat(threadId))
    }
    val openDraft: (String) -> Unit = { key ->
        val draft = LocalForumStore.drafts.first { it.key == key }
        backStack.add(
            when (val target = draft.target) {
                DraftTarget.Topic -> AppRoute.CreateTopic(key)
                DraftTarget.Revision -> AppRoute.EditPendingRevision(key)
                is DraftTarget.Reply -> AppRoute.ReplyEditor(target.topicId, draftKey = key)
            },
        )
    }
    val mainPanelPull = remember { mutableFloatStateOf(0f) }
    val hintRegistry = remember { OperationsHintRegistry() }
    // Null follows settings. An explicit All selection overrides the default category.
    var categoryOverride by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCategory by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = (categoryOverride ?: AppPreferences.defaultCategory).takeUnless { it == PrefValues.DefaultCategoryAll }
    val openTopicPost: (Long, Long) -> Unit = { topicId, postId ->
        backStack.add(AppRoute.Topic(topicId, postId = postId))
    }
    var homeRefreshing by remember { mutableStateOf(false) }
    val refreshScope = rememberCoroutineScope()
    val popRaw: () -> Unit = { if (backStack.size > 1) backStack.removeLastOrNull() }
    val pop: () -> Unit = {
        if (backStack.size > 1) popRaw()
    }
    // Operations marks an overlay in the back stack, not a NavDisplay destination.
    val stack = backStack.toList()
    val displayBackStack = stack.filterNot { it == AppRoute.Operations }
    val topContentRoute = displayBackStack.lastOrNull()
    val updates = viewModel { AppUpdates(context.applicationContext) }
    val download by UpdateDownloadService.task.collectAsStateWithLifecycle()
    fun openDownload() {
        if (backStack.last() != AppRoute.UpdateDownload) backStack.add(AppRoute.UpdateDownload)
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
        CompositionLocalProvider(LocalBack provides legacyBack, LocalWebLinks provides links) {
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
                    onChangelog = { backStack.add(AppRoute.UpdateChangelog) },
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
            if (backStack.last() != AppRoute.Home || updateDialog.isShown || installDialog.isShown) return@LaunchedEffect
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
                                        pop()
                                    },
                                    onClosing = onClosing,
                                    onOpenSearch = { backStack.add(AppRoute.Search) },
                                    onOpenCreateTopic = { backStack.add(AppRoute.CreateTopic()) },
                                    onOpenFilter = { backStack.add(AppRoute.HomeFilter) },
                                    onRefresh = {
                                        if (!homeRefreshing) {
                                            homeRefreshing = true
                                            updates.refresh()
                                            refreshScope.launch {
                                                delay(700)
                                                homeRefreshing = false
                                            }
                                        }
                                    },
                                    selectedCategory = selectedCategory,
                                    onOpenCategories = { backStack.add(AppRoute.HomeCategories) },
                                    closeRequested = pendingCategory != null,
                                    isRefreshing = homeRefreshing,
                                )
                            },
                        ) {
                            HomeScreen(
                                onOpenTopic = { id ->
                                    val topic = AppRoute.Topic(id)
                                    if (canKeepFeed && backStack.lastOrNull() == AppRoute.Home) feedTopic = topic
                                    backStack.add(topic)
                                },
                                onOpenSettings = { backStack.add(AppRoute.Settings) },
                                onOpenPanel = { if (!homeOperationsOpen) backStack.add(AppRoute.Operations) },
                                hasOperationsPanel = true,
                                isRefreshing = homeRefreshing,
                                selectedCategory = selectedCategory,
                                onOpenUserProfile = { backStack.add(AppRoute.UserProfile(it)) },
                                onOpenReading = { backStack.add(AppRoute.ReadingMenu) },
                                onOpenCommunity = { backStack.add(AppRoute.CommunityMenu) },
                                 onOpenNotificationCenter = { backStack.add(AppRoute.NotificationCenter) },
                                 onOpenBadges = { backStack.add(AppRoute.UserList(it, "badges")) },
                                 onOpenTrust = { backStack.add(AppRoute.Utility("trust")) },
                                 onLogout = LocalForumStore::logOut,
                                 onOpenLogin = { backStack.add(AppRoute.Login) },
                            )
                        }
                    }
                }
                entry<AppRoute.ReadingMenu> {
                    Background {
                        ReadingMenuScreen(
                            onOpenPersonalList = { backStack.add(AppRoute.PersonalList(it)) },
                            onOpenReadLater = { backStack.add(AppRoute.ReadLater) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.CommunityMenu> {
                    Background {
                        CommunityMenuScreen(
                            onOpenPersonalList = { backStack.add(AppRoute.PersonalList(it)) },
                            onOpenMessages = { backStack.add(AppRoute.Messages(it)) },
                            onOpenUtility = { backStack.add(AppRoute.Utility(it)) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.HomeCategories> {
                    Background {
                        HomeCategoryScreen(
                            selectedCategory = selectedCategory,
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
                            onJumpTopic = { backStack.add(AppRoute.Topic(it)) },
                        )
                    }
                }
                entry<AppRoute.ReadLater> {
                    Background {
                        ReadLaterScreen(
                            onBack = pop,
                            onOpenTopic = { backStack.add(AppRoute.Topic(it)) },
                        )
                    }
                }
                entry<AppRoute.Search> {
                    Background {
                        SearchScreen(
                            history = searchHistory,
                            onRemoveHistory = { searchHistory.remove(it) },
                            onRecordHistory = { value ->
                                searchHistory.remove(value)
                                searchHistory.add(0, value)
                                while (searchHistory.size > 8) {
                                    searchHistory.removeAt(searchHistory.lastIndex)
                                }
                            },
                            onBack = pop,
                            onOpenResults = { query -> backStack.add(AppRoute.SearchResults(query)) },
                        )
                    }
                }
                entry<AppRoute.SearchResults> { route ->
                    Background {
                        SearchResultsScreen(
                            query = route.query,
                            localReplies = localReplies,
                            onBack = pop,
                            onEdit = pop,
                            onOpenTopicPost = openTopicPost,
                            onOpenTopic = { backStack.add(AppRoute.Topic(it)) },
                            onOpenUser = { backStack.add(AppRoute.UserProfile(it)) },
                        )
                    }
                }
                entry<AppRoute.NotificationCenter> {
                    Background {
                        NotificationCenterScreen(
                            onBack = pop,
                            onOpenCategory = { backStack.add(AppRoute.NotificationCategory(it)) },
                        )
                    }
                }
                entry<AppRoute.NotificationCategory> { route ->
                    Background {
                        NotificationCategoryScreen(
                            categoryKey = route.category,
                            onOpenUser = { backStack.add(AppRoute.UserProfile(it)) },
                            onOpenReview = { backStack.add(AppRoute.Utility("pending")) },
                            onOpenChat = startChat,
                            onOpenChannel = { channelId ->
                                val channel = localConversations.firstOrNull { it.isGroup && it.id == channelId }
                                backStack.add(channel?.let { AppRoute.Chat(it.id) } ?: AppRoute.Messages("chat"))
                            },
                            onOpenTopic = { topicId, postId -> backStack.add(AppRoute.Topic(topicId, postId = postId)) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.Notifications> {
                    Background {
                        NotificationsScreen(
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.Settings> {
                    Background {
                        SettingsScreen(
                            onOpenGeneralSettings = { backStack.add(AppRoute.GeneralSettings) },
                            onOpenReadingSettings = { backStack.add(AppRoute.ReadingSettings) },
                            onOpenContentFilter = { backStack.add(AppRoute.ContentFilter) },
                            onOpenThemeSettings = { backStack.add(AppRoute.ThemeSettings) },
                            onOpenDisplayTouch = { backStack.add(AppRoute.DisplayTouch) },
                            onOpenNotifications = { backStack.add(AppRoute.Notifications) },
                            onOpenDataStorage = { backStack.add(AppRoute.DataStorage) },
                            onOpenAbout = { backStack.add(AppRoute.About) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.ContentFilter> {
                    Background { ContentFilterScreen(onBack = pop) }
                }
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
                        if (backStack.last() != AppRoute.UpdateDownload) return@LaunchedEffect
                        if (task == null) return@LaunchedEffect pop()
                        if (task.file != null) {
                            pop()
                            installDialog.show()
                        }
                    }
                    if (task != null) Background {
                        ModuleDownloadScreen(task, onRetry = { requestDownload(task.update) })
                    }
                }
                entry<AppRoute.ProfilePreference> { route ->
                    Background {
                        ProfilePreferenceScreen(
                            sectionKey = route.key,
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.ThemeSettings> {
                    Background {
                        ThemeSettingsScreen(
                            settings = themeSettings,
                            onSettingsChanged = onThemeSettingsChanged,
                            onOpenPalette = { backStack.add(AppRoute.ThemePalette) },
                            onOpenColorSpec = { backStack.add(AppRoute.ThemeColorSpec) },
                            onOpenCustomColor = { backStack.add(AppRoute.ThemeCustomColor) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.ThemePalette> {
                    Background {
                        ThemePaletteScreen(
                            settings = themeSettings,
                            onSettingsChanged = onThemeSettingsChanged,
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.ThemeColorSpec> {
                    Background {
                        ThemeColorSpecScreen(
                            settings = themeSettings,
                            onSettingsChanged = onThemeSettingsChanged,
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.ThemeCustomColor> {
                    Background {
                        ThemeCustomColorScreen(
                            settings = themeSettings,
                            onSettingsChanged = onThemeSettingsChanged,
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.DisplayTouch> {
                    Background {
                        DisplayTouchScreen(onBack = pop)
                    }
                }
                entry<AppRoute.GeneralSettings> {
                    Background {
                        GeneralSettingsScreen(onBack = pop)
                    }
                }
                entry<AppRoute.DataStorage> {
                    Background {
                        DataStorageScreen(onBack = pop)
                    }
                }
                entry<AppRoute.AccountSecurity> {
                    Background {
                        AccountSecurityScreen(
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.Login> {
                    Background {
                        LoginScreen(onBack = pop)
                    }
                }
                entry<AppRoute.Browser> { route ->
                    Background {
                        BrowserPage(route.url, onBack = { if (backStack.last() == route) pop() })
                    }
                }
                entry<AppRoute.About> {
                    Background {
                        AboutScreen(
                            onOpenAppUpdate = { backStack.add(AppRoute.AppUpdate) },
                            onBack = pop,
                            onOpenLicenses = { backStack.add(AppRoute.AboutLicenses) },
                        )
                    }
                }
                entry<AppRoute.AboutLicenses> {
                    Background {
                        LicensePage(
                            onBack = pop,
                            onOpenLibrary = { index -> backStack.add(AppRoute.AboutLicenseDetail(index)) },
                        )
                    }
                }
                entry<AppRoute.AboutLicenseDetail> { route ->
                    Background {
                        LicenseDetailPage(index = route.index, onBack = pop)
                    }
                }
                entry<AppRoute.ReadingSettings> {
                    Background { ReadingSettingsScreen(onBack = pop) }
                }
                entry<AppRoute.TopicReader> { route ->
                    Background {
                        TopicReaderScreen(
                            route = route,
                            extraReplies = localReplies[route.topicId].orEmpty(),
                            onBack = pop,
                            onOpenMermaid = { backStack.add(AppRoute.MermaidViewer(route.topicId)) },
                        )
                    }
                }
                entry<AppRoute.Topic> { route ->
                    Background {
                        TopicScreen(
                            topicId = route.id,
                            filterMode = route.filterMode,
                            initialSearch = route.search,
                            initialPostId = route.postId,
                            initialHeadingIndex = route.headingIndex,
                            onOpenReader = { id, block, fraction ->
                                backStack.add(AppRoute.TopicReader(route.id, id, block, fraction))
                            },
                            onOpenTopicPost = openTopicPost,
                            onBack = pop,
                            onOpenTopic = { backStack.add(AppRoute.Topic(it)) },
                            onOpenReplyEditor = { replyTo, targetPostId ->
                                backStack.add(
                                    AppRoute.ReplyEditor(
                                        topicId = route.id,
                                        replyTo = replyTo,
                                        targetPostId = targetPostId,
                                    ),
                                )
                            },
                            onOpenReplyWithAction = { replyTo, action, targetPostId ->
                                backStack.add(
                                    AppRoute.ReplyEditor(
                                        topicId = route.id,
                                        replyTo = replyTo,
                                        initialAction = action,
                                        targetPostId = targetPostId,
                                    ),
                                )
                            },
                            onOpenReplyWithQuote = { replyTo, quote, targetPostId ->
                                backStack.add(
                                    AppRoute.ReplyEditor(
                                        topicId = route.id,
                                        replyTo = replyTo,
                                        initialAction = "quote",
                                        targetPostId = targetPostId,
                                        initialQuote = quote,
                                    ),
                                )
                            },
                            extraReplies = localReplies[route.id].orEmpty(),
                            onOpenPostActions = { postId -> backStack.add(AppRoute.PostActions(route.id, postId)) },
                            onOpenTimeline = { postId, filter, search ->
                                backStack.add(AppRoute.TopicTimeline(route.id, postId, filter, search))
                            },
                            timelinePostId = timelineJump?.takeIf { it.first == route && topContentRoute == route }?.second,
                            onTimelinePostConsumed = { timelineJump = null },
                            onOpenTools = { postId, filter, search ->
                                backStack.add(AppRoute.TopicTools(route.id, postId, filter, search))
                            },
                            onOpenMermaidViewer = { backStack.add(AppRoute.MermaidViewer(route.id)) },
                            onOpenUser = { username -> backStack.add(AppRoute.UserProfile(username)) },
                        )
                    }
                }
                entry<AppRoute.ReplyEditor> { route ->
                    Background {
                        val view = rememberTopicPostView(route.topicId, localReplies[route.topicId].orEmpty())
                            ?: return@Background LoadFailurePage(reasonRes = R.string.failure_topic_not_found, onBack = pop)
                        if (view.detail.closed) {
                            LoadFailurePage(reasonRes = R.string.failure_topic_closed, onBack = pop)
                            return@Background
                        }
                        val targetPost = route.targetPostId?.let { id -> view.detail.posts.firstOrNull { it.id == id } }
                        if (route.targetPostId != null && targetPost == null) {
                            LoadFailurePage(reasonRes = R.string.failure_post_not_found, onBack = pop)
                            return@Background
                        }
                        ReplyEditorScreen(
                            topicId = route.topicId,
                            replyTo = route.replyTo,
                            initialAction = route.initialAction,
                            targetPost = targetPost,
                            initialQuote = route.initialQuote,
                            draftBody = LocalForumStore.drafts.firstOrNull { it.key == route.draftKey }?.body,
                            onBack = pop,
                            onPublished = { content, replyTo, parentId ->
                                val author = LocalForumStore.currentUsername ?: return@ReplyEditorScreen
                                val previous = localReplies[route.topicId].orEmpty()
                                localReplies[route.topicId] = previous + TopicPost(
                                    id = route.topicId * 1000 + 500 + previous.size,
                                    author = author,
                                    floor = view.nextFloor,
                                    time = context.getString(R.string.time_just_now),
                                    replyTo = replyTo,
                                    parentId = parentId,
                                    markdown = content,
                                )
                            },
                        )
                    }
                }
                entry<AppRoute.CreateTopic> { route ->
                    Background {
                        CreateTopicScreen(
                            draftKey = route.draftKey,
                            onSubmit = LocalProfileData::submitTopic,
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.EditPendingRevision> { route ->
                    Background {
                        val draft = remember(route) { LocalForumStore.drafts.firstOrNull { it.key == route.draftKey } }
                        if (draft == null) {
                            LoadFailurePage(reasonRes = R.string.failure_post_not_found, onBack = pop)
                            return@Background
                        }
                        EditPostContent(
                            label = draft.title,
                            initialBody = draft.body,
                            save = { LocalForumStore.saveDraft(draft.copy(body = it)) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.EditTopic> { route ->
                    Background {
                        EditTopicScreen(topicId = route.topicId, onBack = pop)
                    }
                }
                entry<AppRoute.EditPost> { route ->
                    Background {
                        EditPostScreen(topicId = route.topicId, postId = route.postId, onBack = pop)
                    }
                }
                entry<AppRoute.TopicTools> { route ->
                    Background {
                        TopicToolsScreen(
                            topicId = route.topicId,
                            extraReplies = localReplies[route.topicId].orEmpty(),
                            onOpenTimeline = {
                                // Replace only the tools page so Back restores the original reading position.
                                if (backStack.lastOrNull() == route) {
                                    backStack[backStack.lastIndex] = AppRoute.TopicTimeline(
                                        route.topicId, route.currentPostId, route.filterMode, route.search,
                                    )
                                }
                            },
                            onOpenMatch = { postId ->
                                if (backStack.lastOrNull() == route) {
                                    pop()
                                    val topic = backStack.lastOrNull() as? AppRoute.Topic
                                    if (topic != null && topic.id == route.topicId) timelineJump = topic to postId
                                }
                            },
                            onOpenCodeViewer = { backStack.add(AppRoute.CodeViewer(route.topicId)) },
                            onOpenTableViewer = { backStack.add(AppRoute.TableViewer(route.topicId)) },
                             onBack = pop,
                        )
                    }
                }
                entry<AppRoute.TopicTimeline> { route ->
                    Background {
                        TopicTimelineScreen(
                            topicId = route.topicId,
                            extraReplies = localReplies[route.topicId].orEmpty(),
                            currentPostId = route.currentPostId,
                            filterMode = route.filterMode,
                            search = route.search,
                            onBack = pop,
                            onSelectPost = { postId ->
                                if (backStack.lastOrNull() == route) {
                                    pop()
                                    val topic = backStack.lastOrNull() as? AppRoute.Topic
                                    if (topic != null && topic.id == route.topicId) timelineJump = topic to postId
                                }
                            },
                        )
                    }
                }
                entry<AppRoute.MermaidViewer> { route ->
                    Background {
                        MermaidViewerScreen(topicId = route.topicId, extraReplies = localReplies[route.topicId].orEmpty(), onBack = pop)
                    }
                }
                entry<AppRoute.PostActions> { route ->
                    Background {
                        PostActionsScreen(
                            topicId = route.topicId,
                            extraReplies = localReplies[route.topicId].orEmpty(),
                            postId = route.postId,
                            onEditTopic = { backStack.add(AppRoute.EditTopic(route.topicId)) },
                            onEditPost = { backStack.add(AppRoute.EditPost(route.topicId, route.postId)) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.CodeViewer> { route ->
                    Background { CodeViewerScreen(topicId = route.topicId, extraReplies = localReplies[route.topicId].orEmpty(), onBack = pop) }
                }
                entry<AppRoute.TableViewer> { route ->
                    Background { TableViewerScreen(topicId = route.topicId, extraReplies = localReplies[route.topicId].orEmpty(), onBack = pop) }
                }
                entry<AppRoute.UserProfile> { route ->
                    Background {
                        UserProfileScreen(
                            localReplies = localReplies,
                            username = route.username,
                            onOpenTopic = { backStack.add(AppRoute.Topic(it)) },
                            onOpenTopicPost = openTopicPost,
                            onOpenUserList = { username, kind -> backStack.add(AppRoute.UserList(username, kind)) },
                            onOpenUser = { backStack.add(AppRoute.UserProfile(it)) },
                            onSearchCategory = { backStack.add(AppRoute.SearchResults(it)) },
                            onOpenMessages = { startChat(route.username) },
                            onOpenPreference = { key ->
                                if (key == "security") {
                                    backStack.add(AppRoute.AccountSecurity)
                                } else {
                                    backStack.add(AppRoute.ProfilePreference(key))
                                }
                            },
                            onBack = pop,
                            hintRegistry = hintRegistry,
                            hintKey = route,
                            hintActive = topContentRoute == route,
                        )
                    }
                }
                entry<AppRoute.UserList> { route ->
                    Background {
                        UserListScreen(
                            username = route.username,
                            kind = route.kind,
                            onOpenUser = { backStack.add(AppRoute.UserProfile(it)) },
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.PersonalList> { route ->
                    Background {
                        PersonalContentScreen(
                            kind = route.kind,
                            onOpenTopic = { backStack.add(AppRoute.Topic(it)) },
                            onOpenTopicPost = openTopicPost,
                            onOpenDraft = openDraft,
                            localReplies = localReplies,
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.Utility> { route ->
                    Background {
                        UtilityPageScreen(
                            kind = route.kind,
                            onEditPending = openDraft,
                            onBack = pop,
                        )
                    }
                }
                entry<AppRoute.Messages> { route ->
                    Background {
                        MessagesScreen(
                            mode = route.mode,
                            conversations = localConversations,
                            onOpenThread = { backStack.add(AppRoute.Chat(it)) },
                            onStartChat = startChat,
                            onBack = pop,
                            hintRegistry = hintRegistry,
                            hintKey = route,
                            hintActive = topContentRoute == route,
                        )
                    }
                }
                entry<AppRoute.Chat> { route ->
                    Background {
                        ChatScreen(
                            threadId = route.threadId,
                            conversations = localConversations,
                            onBack = pop,
                            onOpenUser = { username -> backStack.add(AppRoute.UserProfile(username)) },
                        )
                    }
                }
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

@Composable
internal fun SubNavigation(
    content: @Composable (page: String, open: (String) -> Unit, back: () -> Unit) -> Unit,
) {
    val stack = rememberNavBackStack(AppRoute.SubPage("root"))
    val open: (String) -> Unit = { name ->
        val route = AppRoute.SubPage(name)
        if (stack.last() != route) stack.add(route)
    }
    val back: () -> Unit = { if (stack.size > 1) stack.removeLastOrNull() }
    SubNavigation(stack, back, content = { name -> content(name, open, back) })
}

@Composable
internal fun SubNavigation(
    stack: List<NavKey>,
    onBack: () -> Unit,
    swipeEnabled: Boolean = true,
    content: @Composable (String) -> Unit,
) {
    val legacyBack = remember { LegacyBack() }
    LegacyBackOwner(stack.size > 1 || legacyBack.intercepted)
    CompositionLocalProvider(LocalBack provides legacyBack) {
        NavDisplay(
            modifier = Modifier.legacyBackGesture(legacyBack),
            backStack = stack,
            onBack = onBack,
            sceneStrategies = listOf(
                rememberOperationsSceneStrategy(
                    isUserSwipeEnabled = swipeEnabled &&
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA || legacyBack.allowSwipe),
                ),
            ),
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
            entryProvider = withPageTransitions(LocalReduceMotion.current, entryProvider<NavKey> {
                entry<AppRoute.SubPage> { route ->
                    Background { content(route.name) }
                }
            }),
        )
    }
}

// On API 35 and earlier, the innermost Wear scene owns the swipe.
private val LocalBack = compositionLocalOf<LegacyBack?> { null }

private class LegacyBack {
    val owners = mutableStateMapOf<Any, (() -> Unit)?>()
    val intercepted get() = owners.isNotEmpty()
    val allowSwipe get() = !AppPreferences.disableSwipeBack && !intercepted
}

private fun Modifier.legacyBackGesture(owner: LegacyBack): Modifier {
    val full = fillMaxSize()
    val action = owner.owners.values.singleOrNull() ?: return full
    if (AppPreferences.disableSwipeBack) return full
    return full.pointerInput(action) {
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onDragEnd = {
                if (distance >= size.width * 0.35f) action()
            },
            onHorizontalDrag = { change, dx ->
                change.consume()
                distance += dx
            },
        )
    }
}

@Composable
internal fun LegacyBackOwner(enabled: Boolean, action: (() -> Unit)? = null) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA || !enabled || !LocalScreenIsActive.current) return
    val owner = LocalBack.current ?: return
    val current by rememberUpdatedState(action)
    DisposableEffect(owner, action != null) {
        val key = Any()
        owner.owners[key] = action?.let { { current?.invoke() } }
        onDispose { owner.owners.remove(key) }
    }
}

@Composable
internal fun PageBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled && LocalScreenIsActive.current, onBack)
    LegacyBackOwner(enabled, onBack)
}

// Move the existing Home entry by content key. Wear still handles predictive back.
private data class FeedTopicScene(
    val topic: Scene<NavKey>,
    val home: NavEntry<NavKey>,
) : Scene<NavKey> by topic {
    override val entries = listOf(home) + topic.entries
    override val metadata = topic.metadata + NavDisplay.transitionSpec {
        EnterTransition.None togetherWith ExitTransition.None
    }

    override val content: @Composable () -> Unit = {
        val transition = LocalNavAnimatedContentScope.current.transition
        val progress by transition.animateFloat(
            transitionSpec = { tween(easing = LinearEasing) },
            label = "feed-to-topic",
        ) { if (it == EnterExitState.PreEnter) 0f else 1f }
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalScreenIsActive provides false) {
                Box(
                    Modifier.fillMaxSize().clearAndSetSemantics {}.layout { measurable, constraints ->
                        val feed = measurable.measure(constraints)
                        layout(feed.width, feed.height) {
                            val amount = progress
                            // Do not place Home while the topic covers it.
                            if (amount < 1f) feed.placeWithLayer(0, 0) {
                                translationX = -size.width * amount / 4f
                                scaleX = 1f - 0.1f * amount
                                scaleY = scaleX
                                alpha = 1f - 0.5f * amount
                            }
                        }
                    },
                ) { home.Content() }
            }
            Box(Modifier.fillMaxSize().graphicsLayer {
                translationX = size.width * (1f - progress)
                scaleX = 0.9f + 0.1f * progress
                scaleY = scaleX
            }) { topic.content() }
        }
    }
}

private val pageTransitions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
    val pop = (
        scaleIn(tween(easing = LinearEasing), initialScale = 0.9f) +
            slideInHorizontally(tween(easing = LinearEasing)) { -it / 4 } +
            fadeIn(tween(easing = LinearEasing), initialAlpha = 0.5f)
        ) togetherWith (
        slideOutHorizontally(tween(easing = LinearEasing)) { it } +
            scaleOut(tween(easing = LinearEasing), targetScale = 0.9f)
        )
    NavDisplay.transitionSpec {
        (
            slideInHorizontally(tween(easing = LinearEasing)) { it } +
                scaleIn(tween(easing = LinearEasing), initialScale = 0.9f)
            ) togetherWith (
            scaleOut(tween(easing = LinearEasing), targetScale = 0.9f) +
                slideOutHorizontally(tween(easing = LinearEasing)) { -it / 4 } +
                fadeOut(tween(easing = LinearEasing), targetAlpha = 0.5f)
            )
    } + NavDisplay.popTransitionSpec { pop } + NavDisplay.predictivePopTransitionSpec { pop }
} else {
    NavDisplay.transitionSpec {
        (
            slideInHorizontally(spring(0.8f, 300f)) { it / 2 } +
                scaleIn(spring(1f, 500f), initialScale = 0.8f) +
                fadeIn(spring(1f, 1500f))
            ) togetherWith (
            scaleOut(spring(1f, 150f), targetScale = 0.85f) +
                slideOutHorizontally(spring(0.8f, 200f)) { -it / 2 } +
                fadeOut(spring(1f, 1400f))
            )
    }
}

private fun withPageTransitions(
    reduceMotion: Boolean,
    provider: (NavKey) -> NavEntry<NavKey>,
): (NavKey) -> NavEntry<NavKey> {
    if (reduceMotion) return provider
    return { key ->
        val entry = provider(key)
        NavEntry(key, entry.contentKey, pageTransitions + entry.metadata) { entry.Content() }
    }
}
