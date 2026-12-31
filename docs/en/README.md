<div align="center">
  <img src="../WalnxDo.svg" width="160" alt="Walnx do icon">
  <h1>Walnx do</h1>
  <p>
    An experimental third-party Linux.do client for Wear OS, with basic Linux.do web features and browsing and interaction optimized for Wear OS devices.
  </p>
  <p>
    <a href="https://github.com/Hanhanawa/Walnx-do/releases"><img src="https://img.shields.io/github/v/release/Hanhanawa/Walnx-do?display_name=tag&logo=github&style=for-the-badge" alt="Latest release"></a>
    <a href="https://github.com/Hanhanawa/Walnx-do/actions/workflows/build-apk.yml"><img src="https://img.shields.io/github/actions/workflow/status/Hanhanawa/Walnx-do/build-apk.yml?branch=main&label=CI&logo=githubactions&logoColor=white&style=for-the-badge" alt="CI status"></a>
    <a href="../../LICENSE"><img src="https://img.shields.io/github/license/Hanhanawa/Walnx-do?logo=gnu&style=for-the-badge" alt="GPL-3.0-or-later"></a>
  </p>
  <p><a href="../../README.md">简体中文</a> · <strong>English</strong></p>
</div>

## Installation

Walnx do supports Wear OS watches and emulators running Android 7.1 (API 25) or later. Supported architectures are `armeabi-v7a`, `arm64-v8a` and `x86`.

Download the APK for your watch from [GitHub Releases](https://github.com/Hanhanawa/Walnx-do/releases). If there is no release yet, try a [CI build](https://github.com/Hanhanawa/Walnx-do/actions/workflows/build-apk.yml) or build from source.

### Build from source

Run these commands from the repository root:

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To build a release APK:

```sh
./gradlew :app:assembleRelease
```

## Contributing

Feature ideas, bug reports, translation fixes and pull requests are welcome. Please read the [contribution guide](../../CONTRIBUTING.md), [translation notes](../../CONTRIBUTING.md#translations) and [project conventions](../../AGENTS.md) first.

For a problem, [open an issue](https://github.com/Hanhanawa/Walnx-do/issues) with reproduction steps, the device model and the Android version.

## License

- The source code is licensed under [GPL-3.0-or-later](../../LICENSE). Third-party code and assets retain their own copyright notices and license terms.
- The monochrome app icon (../WalnxDo.svg) is copyright Hanhanawa, all rights reserved. The source code license does not cover this icon.

## Credits

- [CN Wear Overlay](https://github.com/Star-ZER0/cnwearoverlay): Crown haptic feedback for Xiaomi, OPPO and Huawei watches.
- [Linux.do](https://linux.do/): A sincere, friendly, united and professional community.
