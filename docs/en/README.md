# Walnx do

<img align="right" src="../WalnxDo_Full.svg" width="18%" alt="Walnx do icon">

[简体中文](../../README.md) | **English**

An unofficial [Linux.do](https://linux.do/) client for Wear OS, built with Kotlin and Wear Compose Material 3.

[![Releases](https://img.shields.io/badge/GitHub-Releases-181717?logo=github)](https://github.com/Hanhanawa/Walnx-do/releases)
[![CI builds](https://img.shields.io/badge/CI-Builds-6f42c1?logo=githubactions&logoColor=white)](https://github.com/Hanhanawa/Walnx-do/actions)
[![Source license](https://img.shields.io/badge/License-GPL--3.0--or--later-orange?logo=gnu)](../../LICENSE)

**Guest mode only.** Home shows “No topics yet” because the [forum API](../NETWORK_INTEGRATION.md)
is not connected. Browser sign-in applies only to the website. You can write drafts in the app,
but you can’t publish topics, post replies or send private messages yet.

## Features

- Navigate round and square displays with crown scrolling and swipe-to-dismiss gestures. The app respects reduced motion.
- Write Markdown drafts on your watch and preview quotes, tables, highlighted code and local images.
- Adjust text size, line spacing and text width. Use dynamic colors or pick a theme color, with optional high contrast.
- Check for stable and beta updates on your watch. The app selects the APK for your device architecture.

## Compatibility and installation

Walnx do runs on Wear OS watches and emulators with Android 7.1 (API 25) or later.
Supported architectures: `armeabi-v7a`, `arm64-v8a` and `x86`.

Choose the APK for your watch from [GitHub Releases](https://github.com/Hanhanawa/Walnx-do/releases).
If no release is available, build from source or try a [CI build](../../CONTRIBUTING.md#ci-builds).

You cannot install unsigned APKs directly. If the filename ends in `-unsigned.apk`, use the
debug APK for the same architecture instead.

To build from source, follow the [setup instructions](../../CONTRIBUTING.md#building-the-app), connect
your watch over ADB and run these commands from the repository root:

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Write your first draft

On first launch, choose your screen shape and tap **Skip for now** on the sign-in screen.
Pull down on Home, tap **New topic** and enter some text. Tap **Preview** or **Save draft**.
You do not need to select a category.

To continue editing, open **Profile → Content and reading → My drafts**.

**Drafts are stored in memory and disappear when the app process ends.**

## Languages and contributions

The app follows the system language by default. Open
**Profile → App settings → General → App language** to choose English, 简体中文 or 繁體中文.

To improve a translation, see the [translation guide](../../CONTRIBUTING.md#translations).
[Report issues on GitHub](https://github.com/Hanhanawa/Walnx-do/issues). Before contributing code,
read the [contribution guide](../../CONTRIBUTING.md) and [project conventions](../../AGENTS.md).

## License

Copyright © 2026 Hanhanawa and Walnx do contributors.

- The source code is licensed under [GPL-3.0-or-later](../../LICENSE). Third-party code and assets retain their own copyright notices and licenses.
- The [app icon](../WalnxDo_Full.svg) and its [monochrome variant](../WalnxDo_Clean.svg) are copyright Hanhanawa, all rights reserved. The source code license does not cover these icons.

## Credits

- [BakaSU](https://github.com/Baka-SU/BakaSU): We adapted Wear OS components, the browser and the app updater from BakaSU Manager.
- [FluxDO](https://github.com/Lingyan000/fluxdo): We used its session management and topic loading as references for the forum client.
- [Noto Emoji](../../app/src/main/assets/licenses/noto-emoji.txt): Emoji images for offline use.
