# AGENTS.md

## Purpose

Walnx do is a Wear OS client for Linux.do. Task-specific maintainer instructions take precedence.
Check the working tree, read the affected code and its callers, and extend the nearest working example.
Preserve unrelated changes. Treat reference repositories as read-only and retain upstream notices.

## Repository package layout

[:app](app/src/main/java/com/hanhanawa/walnxdo/) is the only application. Use `com.hanhanawa.walnxdo.R`.

* `MainActivity.kt` hosts startup, locale and display overrides. `ui/theme/` defines `WalnxDoTheme`.
* `data/` owns platform access, forum requests, browsers, authentication, images and APK updates.
* `model/` defines forum and document models. Keep shared state and ViewModels in `ui/state/`.
* `ui/navigation/` owns Navigation 3 routes and stacks. Keep screens and private composables in
  `ui/screen/` and reusable components in `ui/component/`, including `settings/` and `markdown/`.

Keep versions in `gradle/libs.versions.toml`, shared Android configuration in `build.gradle.kts` and
signing, ABIs, R8 and APK naming in `app/build.gradle.kts`. Keep signing files outside the checkout.
`:baselineprofile` targets `:app`; benchmark and runner dependencies belong in the generator.

## UI component conventions

### Screens and gestures

* Use Wear Material 3 colors, typography, shapes and button padding. Read `LocalConfiguration.current.isScreenRound`
  and `LocalDensity.current` for display overrides. Respect `LocalReduceMotion`.
* Use `ScreenList` with one `pageTitle`. It owns scrolling, rotary focus, time and the footer.
  Pass its transformation spec to each row once. Use `ScaledItem` for custom content without a
  transformation. Do not nest vertical scrollers. Hide headers for empty groups.
* Use `isLoading` on first load. Keep content and scroll position during `isRefreshing`.
  Use `EmptyState` for successful empty results and `LoadFailureScreen` or `LoadFailureContent` for errors.
* Footer priority is `onConfirm`, `backToTop`, then `onBack`. Supply `confirmLabel` and `confirmEnabled`
  for named actions. Let `ScreenList` choose the round or square button.
* Reuse `Chip`, `InfoCard`, `ActionButton`, `ProfileMenuCard`, `topicFeedItems` and `PostCard`.
  Use `AutoMarqueeText` for long labels rather than shrinking text.
* Use `WearHorizontalPager` for every pager. Preserve page identity and scroll position.
  Pass `listState.isScrollInProgress` to `ModuleSwipeActions`. Read changing offsets in `Modifier.offset { … }`.

### Dialogs and settings

* Use `NoticeDialog` for messages, `ConfirmDialog` for confirmation and Wear `AlertDialog` for small
  pickers. Use `rememberCustomDialog` for custom handles. Preserve exit animations. Set `destructive = true`
  for destructive actions and perform them only in `onConfirm`, never on dismissal.
* Keep app settings in `ui/screen/settings/` and forum preferences in `ui/screen/profile/`. Follow
  [SettingsScreen](app/src/main/java/com/hanhanawa/walnxdo/ui/screen/settings/SettingsScreen.kt):
  call `lazySegmentedColumn` directly in `ScreenList`, with stable keys and `groupGap` between groups.
* Use `SettingsJumpPageWidget`, `SettingsSwitchWidget`, `SettingsTextFieldWidget`, `ChoicePage` with
  `choiceRows`, and `SliderCard`. Never persist translated labels. Disable inner transformations
  when a swipe row already transforms its content.

### Markdown and images

Use `WearHtmlContent` for forum HTML, previews and revisions. Reading mode uses `rememberReadingDocument`
and `MarkdownDocument`. Extend the shared Compose Markdown renderer, not a WebView or a second parser.
Preserve anchors, reading position, local and inline images, SVG and alternative text.
Only load remote images when **Show images** is enabled. Use the independent HTTPS client for Linux.do
and verified official CDN hosts only. Never send API keys or cookies. Avatars also require **Show avatars**.

## Text and Android resources

* Put all user-visible text, including errors and accessibility labels, in Android resources.
  Update [简体中文](app/src/main/res/values/strings.xml), [English](app/src/main/res/values-en/strings.xml)
  and [繁體中文](app/src/main/res/values-zh-rTW/strings.xml) together. Match format arguments and plurals.
* Annotate string IDs with `@StringRes`. Use `stringResource` in Compose and `Context.getString` elsewhere.
* Keep `AppPreferences.languageTag` in sync with the app locale: `system` (default), `en`, `zh_CN`, `zh_TW`.
  Use `LocaleManager` on Android 13+ and the saved locale in the Compose context on older devices.
  Apply language changes without recreating `MainActivity`.

## Architecture discipline

* Add serializable destinations to `AppRoute` and register them in `WalnxDoNavigation`. Pass callbacks
  to screens. Keep `Operations` out of `NavDisplay`: `OperationsHost` overlays Home. Preserve the order
  search, new topic, filter, category, refresh. Apply the pending category in place as the panel closes.
  Forum notifications and system notification settings have separate destinations.
* `StartupHost` lays out the first page before fading out. Skip the fade for reduced motion or an
  initialized page. Keep site emoji fallback, APK checks and forum refresh independent.
* Follow [forum integration](docs/NETWORK_INTEGRATION.md). Keep Retrofit, OkHttp, parsing and credentials
  in `data/`. `ForumViewModel` owns the session, feed and topics; `ForumSections` handles paged data and
  foreground updates; `ForumActions` submits writes. Screens observe `LocalForumStore` and dispatch actions.
* Start as a guest. Hide unavailable writes. Keep topic, post, bookmark and draft IDs distinct.
  Never seed fake content or substitute a different topic. Show only server drafts in My drafts.
  Keep unsaved edits in the editor when sync fails or a draft conflicts.
  Cancel old requests and clear account data when switching users.
* Allow HTTPS identity providers to return to Linux.do. Verify the authorization response and account
  before switching sessions. Keep browser cookies separate from native credentials. A browser
  challenge is not a logout. Never send native forum credentials to other hosts.
* Validate external data at the boundary. Keep synchronous parsing synchronous. Handle errors where
  the caller can act. Keep preference I/O, network access and FCM registration out of composables.
  Do not implement phone handoff unless requested.

## Coding rules

* Put fixed values in enum constructors. Use `Build.VERSION_CODES` and direct class references.
  Put the `companion object` first. Prefer `Duration` overloads such as `delay(500.milliseconds)`.
* Use early returns and at most three levels of nesting. Inline trivial single-use helpers and
  constants. Keep related declarations together. Use top-level functions instead of helper-only objects.
* Write concise English comments. Explain non-obvious behavior; label UI blocks with the feature name only.
* Check the Gradle cache before changing dependencies. New dependencies must resolve offline.
  Do not add tests without approval. Fix lint at the source; never suppress findings or expand the baseline.
  Keep `abortOnError = true`, `checkReleaseBuilds = false` and `baseline = file("lint-baseline.xml")`.

## Recommended workflow

Run from the repository root for implementation changes. Test writes against local responses only.

```sh
./gradlew spotlessCheck --offline
./gradlew :app:assembleDebug :app:lintDebug --offline
./gradlew :app:assembleRelease --offline
```

* For formatting failures, run `./gradlew spotlessApply --offline`, review the diff and recheck.
  Use `--no-daemon --no-configuration-cache` after changing formatter rules or `.editorconfig`.
* For generator changes, also run `./gradlew :baselineprofile:assembleNonMinifiedRelease --offline`.
  Preserve Home → topic → Home and the empty-feed fallback via Profile → App settings → General.
  Regenerate both profiles together; never hand-edit generated rules. Release builds use checked-in profiles.

## Completion checklist

* Review the diff and callers. Verify affected actions, Back and dismissal on a watch. Save screenshots
  under `artifacts/`. For shared layout changes check both shapes, long labels, rotary input and footers.
* Verify translations, links and commands. Only edit the [Chinese README](README.md),
  [English README](docs/en/README.md) or [contribution guide](CONTRIBUTING.md) when requested.
  Keep both README versions and their language links aligned.
* Report changed files, checks, screenshots and any unverified behavior. Commit only on request,
  using [`part: change`](CONTRIBUTING.md#code) and `git commit -s`. Do not push without authorization.
