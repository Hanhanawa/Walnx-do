# Walnx do

<img align="right" src="docs/WalnxDo_Full.svg" width="18%" alt="Walnx do 图标">

**简体中文** | [English](docs/en/README.md)

[Linux.do](https://linux.do/) 的非官方 Wear OS 客户端，使用 Kotlin 和 Wear Compose Material 3 开发。

[![发行版](https://img.shields.io/badge/GitHub-Releases-181717?logo=github)](https://github.com/Hanhanawa/Walnx-do/releases)
[![CI 构建](https://img.shields.io/badge/CI-Builds-6f42c1?logo=githubactions&logoColor=white)](https://github.com/Hanhanawa/Walnx-do/actions)
[![源码许可](https://img.shields.io/badge/License-GPL--3.0--or--later-orange?logo=gnu)](LICENSE)

## 特性

- 基于 Compose for Wear OS 构建，遵循Material 3 Expressive设计规范
- 在手表上编写 Markdown 草稿，预览引用、表格、代码高亮,并使用Compose重渲染Markdown
- 调整字号、行距和版心宽度，使用动态颜色或自定义主题色，也可开启高对比度模式。
- 完整的 OPPO / Xiaomi /Huawei Watch的表冠滚动体验
- 针对已内嵌Webview的WearOS设备，提供了简易高效的浏览操作支持

## 兼容性与安装

支持 Android 7.1（API 25）及以上的 Wear OS 手表和模拟器，目标架构为 `armeabi-v7a`、`arm64-v8a` 和 `x86`。

在 [GitHub Releases](https://github.com/Hanhanawa/Walnx-do/releases) 中选择与手表架构匹配的 APK。若暂无发行版，可自行构建或试用 [CI 构建](CONTRIBUTING.md#ci-builds)。

自行构建时，按[构建指南](CONTRIBUTING.md#building-the-app)配置环境，通过 ADB 连接手表，在仓库根目录执行：

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```



## 语言与贡献

应用默认跟随系统。前往「我的 → 应用设置 → 通用 → 应用语言」，可切换到 English、简体中文或繁體中文。

改进译文请参考[翻译指南](CONTRIBUTING.md#translations)。遇到问题可[提交 Issue](https://github.com/Hanhanawa/Walnx-do/issues)，提交代码前请阅读[贡献指南](CONTRIBUTING.md)和[项目规范](AGENTS.md)。

## 许可证

- 源代码采用 [GPL-3.0-or-later](LICENSE) 许可。第三方代码和资源保留各自的版权声明和许可条款。
- [应用图标](docs/WalnxDo_Full.svg)及其[单色版](docs/WalnxDo_Clean.svg)版权归 Hanhanawa 所有，保留所有权利，不适用上述源码许可。

## 致谢

- [CN Wear Overlay](https://github.com/Star-ZER0/cnwearoverlay)：为小米 / OPPO / 华为手表补充 Wear Compose 表冠触觉震动
- [FluxDO](https://github.com/Lingyan000/fluxdo)：论坛接口设计参考了其会话管理和话题加载方式。
