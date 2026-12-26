# AGENTS.md

## Purpose

This file defines repository-wide instructions for coding agents working on Walnx do, a Wear OS
client for Linux.do.

Task-specific maintainer instructions take precedence over this file. For focused requests, make
the smallest coherent change that satisfies the request. For broader changes, read the nearest
implementation and its callers before deciding where the change belongs.

---

## Repository package layout

Walnx do has one Wear OS application (`:app`) and one profile generator (`:baselineprofile`).
The generator targets `:app` through `com.android.test`. Keep test dependencies out of the
application. The application code is rooted at `app/src/main/java/com/hanhanawa/walnxdo`.
Use `com.hanhanawa.walnxdo.R` for application resources.

* `MainActivity.kt` provides the launcher activity, startup state, display overrides and app theme.
* `data/` contains the forum client, browsers, reaction image loader, app language and updates.
* `model/` contains forum and document models, composer defaults and topic lookups.
* `ui/component/` contains reusable Compose components, including the Markdown renderer and
  settings widgets.
* `ui/navigation/` declares the routes and owns the Navigation 3 back stacks.
* `ui/screen/` contains feature screens. Keep private composables used by one screen with that
  screen.
* `ui/state/` contains startup initialization, preferences and local forum and cache state.
* `ui/theme/` contains `WalnxDoTheme`, palette styles and color settings.

### Build layout

Keep SDK and JVM versions in `gradle/libs.versions.toml` and shared Android configuration in
the root build script. Signing, ABI selection, R8, Wear instrumentation and APK naming belong
to `:app`. Leave reports, APKs and intermediates under their respective `build/` directories.

The two text profiles in `app/src/main/generated/baselineProfiles/` are release inputs.
Regenerate them together using the [Wear profile generator](CONTRIBUTING.md#baseline-profiles).
Keep both generator paths: read a topic when the feed has content or visit General settings
from Profile when it is empty. Do not edit profiles by hand or require a connected watch for
an ordinary release build.
`app/lint-baseline.xml` records lint findings and has no role in profile generation.

### Data and application state

The native app starts as a guest with empty forum collections. Until the forum API is connected,
edits, replies and private messages stay local. Do not seed sample content or substitute a
different topic when a lookup fails. Keep in-memory topic drafts available to guests even when
there are no categories.

Use `LocalForumStore` for state shared by several screens. For example, a bookmark changed on
a post must refer to the same topic and post IDs when opened from the profile. `LocalDataStore`
models cache sizes for the storage settings page; clearing a category changes the local model.

`AppPreferences` restores onboarding completion and the app language at startup. Its `loggedIn` property reflects
`LocalForumStore.currentUser`. Browser sign-in affects only the web session. Do not infer an
app account from a page loaded in the browser.

`StartupHost` in `ui/component/LoadingScreen.kt` lays out the welcome page or Home before fading
out the entire loading screen. Skip this transition for reduced motion and when restoring an
initialized page.

Keep the read-only Retrofit client and response models in `data/forum/`. The client is not
connected to startup or the UI. Keep its credentials separate from the browser session.
A verification challenge is not a sign-out.

`LoginSite` defines which pages the login browser may open.
`LoginBrowser` owns the WebView and `LoginWebPage` displays it. Keep this flow separate from
rendering forum content. Load site reaction images through `data/reactions/` and preserve the
bundled emoji fallback.

Do not add network requests, credential storage, preference file access or FCM registration to
screens or reusable components. Pass state and callbacks to components. Leave phone handoff as
a placeholder unless the task explicitly calls for it.

### Navigation

Declare each destination as a serializable `AppRoute` in `ui/navigation/AppRoute.kt` and register
it in `WalnxDoNavigation.kt`. Pass navigation callbacks to screens. Do not give a reusable
component a back stack.

`AppRoute.Operations` marks an open panel on the back stack. Keep it out of the stack passed to
`NavDisplay`. The Home entry uses `OperationsHost` to display `OperationsPanel` over the feed.

* Preserve search, topic creation, filtering, category selection and refresh. Keep the existing
  close animation and action order.
* Open `HomeCategoryScreen` over the panel. Apply the pending choice when the panel closes,
  filter the existing feed in place and use the selected category as the page title. Do not push
  another feed onto the back stack.
* Keep system notification settings in `NotificationsScreen`. Forum notifications and their
  categories belong to `NotificationCenterScreen` and `NotificationCategoryScreen`. Opening a
  forum notification must not take the user to system settings.

---

## UI component conventions

### Canonical component location

Place reusable UI components under `com.hanhanawa.walnxdo.ui.component`. Do not create parallel
component packages under individual features. Preserve the copyright and license notices when
adapting a component from another project.

### Screens and lists

Use `ScreenList` for scrollable pages. It owns the scaffold, transforming list, title and time
display, rotary focus, scroll indicator and footer. Pass the supplied transformation spec to the
list items. Do not wrap the list in another vertical scroll container or transform an item twice.

* Use `pageTitle` for the page title. Use `SectionHeader` only when it identifies a group of
  visible items.
* Use `isLoading` for the initial load and `isRefreshing` to keep existing content and its scroll
  position visible during refresh. Use `EmptyState` for an empty result and `LoadFailureContent`
  or `LoadFailureScreen` for a failed load.
* The footer uses `onConfirm`, `backToTop` or `onBack`, in that order. Supply `confirmLabel` and
  `confirmEnabled` for a named action. Let `ScreenList` place it at the edge of a round screen or
  at the end of a square list.
* Use `Chip`, `InfoCard`, `ActionButton` and `ProfileMenuCard` for standard rows. Use
  `topicFeedItems` for a topic feed and `PostCard` for an individual post. Do not draw an
  additional card around these components.
* Follow Wear Material 3 sizing. Reuse `ButtonDefaults.shape`, `ButtonDefaults.ContentPadding` and
  `minimumVerticalContentPadding` when implementing a new list item.

### Display and gestures

Read `LocalConfiguration.current.isScreenRound` and `LocalDensity.current` so the user's screen
shape and scale overrides apply to the page. Use `WalnxDoTheme` and Wear Material 3 colors and
typography. Respect `LocalReduceMotion` when adding transitions.

Use `AutoMarqueeText` for labels that may overflow, including topic titles, author information,
badges and image descriptions. Do not shrink the type or add a second marquee implementation.

Use `WearHorizontalPager` for every horizontal pager. Do not call `HorizontalPager` directly from
screens. Keep page identity and scroll position across page changes. Use `ModuleSwipeActions`
for row actions and keep the Home pull-down gesture in `OperationsHost`.

### Dialogs

Use `NoticeDialog` for a message and `ConfirmDialog` for an action that requires confirmation.
Use `rememberCustomDialog` for a custom dialog handle and Wear Material 3 `AlertDialog` for small
pickers. Preserve the existing exit animation. Run the action only on confirmation, never on
dismissal, Back or a swipe to dismiss.

### Settings UI

Use the settings components under `com.hanhanawa.walnxdo.ui.component.settings`.

Follow `ui/screen/settings/SettingsScreen.kt` for category pages. Call `lazySegmentedColumn`
directly in the `ScreenList` scope and separate groups with `groupGap`. Do not add headings to the
category list or hand-build row shapes and dividers.

* Use `SettingsJumpPageWidget` for a page entry. Show the current value in `description` when
  it helps distinguish the available choices.
* Use `SettingsSwitchWidget` for a switch and `SettingsTextFieldWidget` for text input.
* Use `ChoicePage` for a single selection. It renders `RadioButton` rows through `choiceRows`.
  Pass a stable value and a localized label for each choice. Do not save the label as a
  preference key.
* Use `SliderCard` for a continuous value. Keep forum profile preferences under
  `ui/screen/profile/` and application settings under `ui/screen/settings/`.

### Markdown and reading UI

Use `WearHtmlContent` for post bodies, editor previews and revisions. The reader uses
`rememberReadingDocument` and `MarkdownDocument` from the same rendering path. Extend
`ui/component/markdown/` for changes to block layout, inline text, quotes, code highlighting,
tables and images. Do not introduce another parser or use a WebView to display a post.

Preserve heading anchors and the reading position when a post changes size. Keep local and
inline images, SVG rendering and the alternative text fallback. Do not download remote images
from post bodies. Site reaction images are loaded separately.

---

## Text and Android resources

The default strings in `app/src/main/res/values/strings.xml` are Simplified Chinese.
`app/src/main/res/resources.properties` declares `zh-CN` as the default locale. The app language
picker defaults to System default (`system`) and offers English (`en`), 简体中文 (`zh_CN`) and
繁體中文 (`zh_TW`). Keep `AppPreferences.languageTag` in sync with the app locale. Android 13+
uses `LocaleManager`; older devices apply the saved language through the Compose context.
Handle locale changes in place without recreating the activity.

Add labels, titles, descriptions, accessibility text, errors and actions to the string resources.
Preserve format arguments and update `values-en` and `values-zh-rTW` together. Keep UI labels
out of forum models.

Resolve strings in Compose with `stringResource`, for example:

```kotlin
val title = stringResource(R.string.settings_app_title)
```

Use `@StringRes` for string resource IDs and `Context.getString` outside Compose. Pass resolved
labels to reusable components rather than hardcoding text in their default arguments.

---

## Coding rules

* Extend the nearest existing implementation. Keep changes to unrelated screens, formatting and
  imports out of the patch.
* Use `Build.VERSION_CODES` for SDK checks and direct class references for application components.
* Keep fixed per-entry values on the enum that owns them. Prefer guard clauses to deeply nested
  branches. Inline trivial single-use helpers and avoid objects that only group helper functions.
* Read state-backed offsets inside `Modifier.offset { ... }` so a placement change does not
  recompose the surrounding UI. Prefer coroutine overloads that accept `Duration`.
* Check the local Gradle cache before changing `gradle/libs.versions.toml`. New dependencies must
  resolve with `--offline`.
* Fix lint findings at their source. Keep `abortOnError = true`, `checkReleaseBuilds = false` and
  `baseline = file("lint-baseline.xml")` in `app/build.gradle.kts`. Do not suppress checks or
  add findings to the baseline to make a build pass.
* Treat external reference repositories as read-only. Keep signing files outside the checkout.
  Do not edit generated outputs, caches or unrelated working tree changes.
* Leave changes in the working tree unless explicitly asked to commit. Committing does not
  authorize a push, force-push or branch deletion.

---

## Recommended workflow

Check the working tree before editing. For documentation-only changes, check links, examples
and commands against their definitions in the checkout.

For implementation changes:

1. Run `./gradlew :app:assembleDebug --offline` from the repository root. For Gradle scripts and
   profile generator sources, run `./gradlew spotlessCheck --offline`. Run
   `./gradlew :app:lintDebug --offline` for code, resource or lint changes. For packaging or
   signing changes, also check the [release build](CONTRIBUTING.md#release-builds-and-signing).
2. Install the debug APK on `emulator-5554`, cold-start the app and inspect the crash log. Follow
   [Testing on a watch](CONTRIBUTING.md#testing-on-a-watch) for the commands. If the first launch
   shows a black screen or an ANR, force-stop and launch once more. Report both results.
3. Exercise the changed flow and capture each changed screen under `artifacts/`. Check round and
   square layouts when changing shared list, footer or display behavior.

## Completion checklist

* Check the final diff against the requested behavior and the existing callers.
* For UI changes, verify the relevant actions, dismissal and Back behavior on the watch.
* Report the files changed, commands run, results and screenshot paths. Identify checks that were
  not run and explain why.
