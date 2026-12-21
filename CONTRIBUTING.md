## Translations

The app follows the system language by default. Open Profile → App settings → General →
App language to choose System default, English, 简体中文 or 繁體中文.

If you find a missing translation or inappropriate wording, please
[open an issue](https://github.com/Hanhanawa/Walnx-do/issues) or submit a pull request.
Include the page, the original text and your suggested wording.

Edit [Simplified Chinese](app/src/main/res/values/strings.xml),
[English](app/src/main/res/values-en/strings.xml) and
[Traditional Chinese](app/src/main/res/values-zh-rTW/strings.xml) together. Keep formatting
arguments intact. Use `stringResource` in Compose.

## Reporting bugs

Please search the [existing issues](https://github.com/Hanhanawa/Walnx-do/issues) first. Try the
[latest CI build](https://github.com/Hanhanawa/Walnx-do/actions/workflows/build-apk.yml) for your
watch. Choose the debug APK if the release APK is unsigned.

When you [report a bug](https://github.com/Hanhanawa/Walnx-do/issues/new), please include:

* The build or commit, watch model or emulator, Wear OS version and Android API level.
* The exact steps to reproduce the issue, what you expected and what happened instead.
* The screen shape, resolution and a screenshot for a layout issue.
* The relevant logcat output for a crash. Remove account details, private messages, cookies and
  tokens before attaching logs or screenshots.

The app starts as a guest. An empty feed (`暂无话题`) is expected until the forum API is connected.
Signing in through the browser affects only the web session, not the native app. The app does not
publish topics, replies or private messages to Linux.do. Guests can save and reopen topic drafts
in memory until the app process ends.

## Suggesting features

[Open an issue](https://github.com/Hanhanawa/Walnx-do/issues/new) describing what you want to do
on the watch and why. For a new screen or a change to the data layer, please discuss the scope
before starting work.

## Code

Fork this repository, create a branch from `main`, make your changes and open a pull request.

* Keep each pull request focused on one problem. Explain the problem and how you fixed it.
* Follow the [project conventions](AGENTS.md#repository-package-layout). Format the changed code
  with Android Studio and optimize imports before committing.
* Make sure the project builds. List the commands you ran, their results and the devices and
  Android versions you tested. Attach screenshots for UI changes. Mention anything you could
  not verify.
* Use `part: change` for the commit title and sign off each commit with `git commit -s`.
  For example: `topic: keep the reading position when a post expands`.
* Do not commit build outputs, local configuration, caches or signing material.

### Building the app

Use the Gradle wrapper from the repository root. CI uses Temurin 21, Android SDK Platform 37.2
and Build Tools 37.0.0. Java and Kotlin target JVM 17. The app requires API 25 or later and
targets API 37.

```sh
export JAVA_HOME=/opt/android-studio/jbr
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew :app:assembleDebug --offline
./gradlew :app:lintDebug --offline
```

Adjust the paths for your installation. On a fresh checkout without cached dependencies, run
the tasks once without `--offline`. Run lint for changes to code, resources or the lint baseline.

For Gradle Kotlin scripts and the profile generator, run `./gradlew spotlessCheck --offline`.
Use `./gradlew spotlessApply --offline` to format those files and review the diff.

### Testing on a watch

Use `adb devices` to find the serial number if you are not using `emulator-5554`.

```sh
export ANDROID_SERIAL=emulator-5554
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am force-stop com.hanhanawa.walnxdo
adb shell am start -W -n com.hanhanawa.walnxdo/.MainActivity
```

Open the affected page and reproduce the original issue. Check the changed interaction and
navigate back. Give each screenshot a descriptive name.

```sh
mkdir -p artifacts
adb exec-out screencap -p > artifacts/home-empty.png
adb logcat -d -b crash
```

For startup changes, check both the first launch and a cold start after choosing `暂时跳过`
during onboarding. The entire loading screen should fade out over the welcome page on first
launch and over Home on subsequent launches. Reduced motion skips the transition.

If the first launch after installation shows a black screen or an ANR, force-stop the app and
launch it once more. Include both launch results in the pull request.

### Baseline Profiles

Normal builds use the saved profiles and do not need a connected device. After changing startup,
guest navigation or topic reading, refresh the profiles on a Wear OS emulator running API 33
or later. Select the watch with `ANDROID_SERIAL` and omit `-PwalnxAbi` so the APK supports
the emulator.

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew :app:generateBaselineProfile --offline
```

If Gradle has not cached the Android test runner tools yet, omit `--offline` on the first run.
Building the APK alone does not download the device test tools.

The generator installs a separate debug-signed target, `com.hanhanawa.walnxdo.profile`. It skips
sign-in during onboarding and waits for Home. Only `startup()` contributes to the Startup Profile.
The `navigateFromFeed()` test takes one of two paths for the Baseline Profile:

* With topics, it scrolls the feed, opens a topic, scrolls through it and returns to Home.
* With an empty feed, it swipes to Profile (`我的`), opens App settings (`应用设置`) and General
  (`通用`), then goes back twice to Profile.

Review both `baseline-prof.txt` and `startup-prof.txt` under
`app/src/main/generated/baselineProfiles/` and include them together in the pull request.
Both should contain rules for `Lcom/hanhanawa/walnxdo/`. Do not copy files from `build/`
or update `app/lint-baseline.xml` for a performance change.

### Release builds and signing

Run `./gradlew :app:assembleRelease --offline` for a universal release APK. Release builds use R8
and resource shrinking. Save `app/build/outputs/mapping/release/mapping.txt` with the matching
APK before rebuilding or switching ABIs.

Keep the keystore and signing properties **outside the checkout**, including temporary copies.
Use `$HOME/.config/walnxdo/sign.properties` or set `WALNXDO_SIGN_PROPERTIES` to another external
file. Restrict both files to the owner (`chmod 600`).

Set `KEYSTORE_FILE` to the absolute path of the keystore, without `~`. Set `KEYSTORE_PASSWORD`,
`KEY_ALIAS` and `KEY_PASSWORD` in the same file. Preserve spaces in the alias. For each value,
Gradle takes the first nonblank entry from an explicit `-P` argument, the environment or the
signing file, in that order. Do not put passwords in shell history or project `gradle.properties`.

Missing values produce an `-unsigned.apk`. Sign it before installing. Invalid signing material
fails the build. Debug builds always use the Android debug key.

### Building for a single ABI

To reproduce the armv8 build and inspect its native libraries, run:

```sh
./gradlew --offline -PwalnxAbi=arm64-v8a :app:assembleDebug :app:assembleRelease
dir=app/build/outputs/apk/release
apk=$(jq -r '.elements[0].outputFile' "$dir/output-metadata.json")
unzip -Z1 "$dir/$apk" | grep '^lib/'
```

All native libraries in this example should be under `lib/arm64-v8a/`. The app module handles
`-PwalnxAbi` directly. Existing commands may still pass `--init-script .github/gradle/abi.gradle`.

Look under `app/build/outputs/apk/<buildType>/` for
`WalnxDo_<versionName>_<versionCode>-<ABI>-<buildType>[-unsigned].apk`. Without `-PwalnxAbi`,
release uses `universal` and debug keeps the name `app-debug.apk`.

### CI builds

[Build Walnx do APKs](.github/workflows/build-apk.yml) runs on pull requests, manual dispatches
and pushes to `main` that touch the app, generator or build configuration. Before building the
APK matrix, CI checks formatting, lint and the saved profile rules, and compiles the generator.
It does not run device tests.

The matrix sets `versionCode` to the workflow run number plus one. All ABIs from a run share
the same code. Local builds default to 1; pass `-PwalnxVersionCode=<code>` to reproduce a CI
build. Publish the signed APKs with their original filenames in GitHub Releases. The watch
uses those filenames for stable updates and reads the APK name inside each single-ABI
artifact from the latest successful push to `main` for beta updates.

| Android ABI | Debug artifact | Release artifact |
| --- | --- | --- |
| `armeabi-v7a` | `WalnxDo-armv7-debug` | `WalnxDo-armv7-release` |
| `arm64-v8a` | `WalnxDo-armv8-debug` | `WalnxDo-armv8-release` |
| `x86` | `WalnxDo-x86-debug` | `WalnxDo-x86-release` |

CI signs releases only for pushes or manual runs on `main` with all four secrets available:
`KEYSTORE` (Base64-encoded keystore), `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. The
runner restores the keystore under `RUNNER_TEMP` and removes it when the build step exits.
Pull requests produce unsigned releases.

CI checks the ABI, ZIP alignment and signature status before uploading. For release builds it
also checks the merged profile rules, packaged profiles, R8 mapping and excluded metadata.
Each APK artifact contains one APK. Download the matching R8 mapping separately, for example
`WalnxDo-armv8-release-mapping` for `WalnxDo-armv8-release`. Gradle signs the APK;
`apksigner` verifies it.

## Cherry-picking from upstream

Keep the original author, copyright, license notices and sign-offs. Replace upstream issue and
pull request numbers with full URLs so they refer to the original project. Explain any local
changes, add the original commit URL and append your own sign-off. For example:

```text
wear: keep the selected page when the list changes

Adapt the page keys to the Walnx do home feed.

[cherry-picked from upstream commit https://github.com/Baka-SU/BakaSU/commit/<commit-id>]
Signed-off-by: Original Author <author@example.org>
Signed-off-by: Contributor <contributor@example.org>
```

## Reverting changes

Keep the subject and commit reference generated by `git revert`. Explain why the change needs
to be reverted and list any additional changes, including conflict resolutions. Sign off the
revert with `git revert -s <commit>`.

## License

Please make sure you can contribute your changes under the [GNU General Public License](LICENSE),
version 3 or later (`GPL-3.0-or-later`). Keep third-party notices with the files they cover,
including the [Noto Emoji license](app/src/main/assets/licenses/noto-emoji.txt).

The [application icon](docs/WalnxDo_Full.svg) and its [monochrome variant](docs/WalnxDo_Clean.svg)
are copyright Hanhanawa, all rights reserved. They are not covered by the source code license.
