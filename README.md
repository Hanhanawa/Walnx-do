# Walnx do

<img align="right" src="docs/WalnxDo_Full.svg" width="18%" alt="Walnx do 图标">

**简体中文** | [English](docs/en/README.md)

[Linux.do](https://linux.do/) 的非官方 Wear OS 客户端，使用 Kotlin 和 Wear Compose Material 3 开发。

[![发行版](https://img.shields.io/badge/GitHub-Releases-181717?logo=github)](https://github.com/Hanhanawa/Walnx-do/releases)
[![CI 构建](https://img.shields.io/badge/CI-Builds-6f42c1?logo=githubactions&logoColor=white)](https://github.com/Hanhanawa/Walnx-do/actions)
[![源码许可](https://img.shields.io/badge/License-GPL--3.0--or--later-orange?logo=gnu)](LICENSE)

**目前仅支持游客模式。** [论坛接口](docs/NETWORK_INTEGRATION.md)尚未启用，首页会显示「暂无话题」。网页登录只在网页内生效，客户端暂时无法发帖、回复或发送私信。

## 特性

- 适配圆屏和方屏，支持表冠滚动、滑动返回和减少动态效果。
- 在手表上编写 Markdown 草稿，预览引用、表格、代码高亮和本地图片。
- 调整字号、行距和版心宽度，使用动态颜色或自定义主题色，也可开启高对比度模式。
- 在手表上检查稳定版和测试版更新，按设备架构选择安装包。

## 兼容性与安装

支持 Android 7.1（API 25）及以上的 Wear OS 手表和模拟器，目标架构为 `armeabi-v7a`、`arm64-v8a` 和 `x86`。

在 [GitHub Releases](https://github.com/Hanhanawa/Walnx-do/releases) 中选择与手表架构匹配的 APK。若暂无发行版，可自行构建或试用 [CI 构建](CONTRIBUTING.md#ci-builds)。

文件名以 `-unsigned.apk` 结尾的安装包未签名，不能直接安装。请改用同架构的 Debug 包。

自行构建时，按[构建指南](CONTRIBUTING.md#building-the-app)配置环境，通过 ADB 连接手表，在仓库根目录执行：

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 试写一篇草稿

首次启动时，选择屏幕形状，在登录页点「暂时跳过」。从首页下拉，点「发帖」，输入正文后点「预览」或「保存草稿」，无需选择分类。

从「我的 → 内容与阅读 → 我的草稿」继续编辑。

**草稿只保存在内存中，应用进程结束后会丢失。**

## 语言与贡献

应用默认跟随系统。前往「我的 → 应用设置 → 通用 → 应用语言」，可切换到 English、简体中文或繁體中文。

改进译文请参考[翻译指南](CONTRIBUTING.md#translations)。遇到问题可[提交 Issue](https://github.com/Hanhanawa/Walnx-do/issues)，提交代码前请阅读[贡献指南](CONTRIBUTING.md)和[项目规范](AGENTS.md)。

## 许可证

Copyright © 2026 Hanhanawa and Walnx do contributors.

- 源代码采用 [GPL-3.0-or-later](LICENSE) 许可。第三方代码和资源保留各自的版权声明和许可条款。
- [应用图标](docs/WalnxDo_Full.svg)及其[单色版](docs/WalnxDo_Clean.svg)版权归 Hanhanawa 所有，保留所有权利，不适用上述源码许可。

## 致谢

- [BakaSU](https://github.com/Baka-SU/BakaSU)：部分 Wear OS 组件、网页浏览和应用更新功能改编自 BakaSU Manager。
- [FluxDO](https://github.com/Lingyan000/fluxdo)：论坛接口设计参考了其会话管理和话题加载方式。
- [Noto Emoji](app/src/main/assets/licenses/noto-emoji.txt)：提供离线使用的表情图片。
