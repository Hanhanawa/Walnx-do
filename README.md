<img src="docs/WalnxDo_Full.svg" alt="Walnx do" width="80" height="80">

# Walnx do

> 一个真诚、友善、团结、专业的 [Linux.do](https://linux.do/) Wear OS 第三方客户端

[![Platform](https://img.shields.io/badge/Platform-Wear%20OS-4285F4?logo=wearos&logoColor=white)](#前置要求)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#技术栈)
[![UI](https://img.shields.io/badge/UI-Wear%20Compose%20Material%203-34A853)](AGENTS.md#ui-component-conventions)
[![License](https://img.shields.io/badge/License-GPL--3.0--or--later-blue.svg)](LICENSE)

Walnx do 是为 [Linux.do](https://linux.do/) 社区打造的 Wear OS 客户端，基于 Kotlin + Wear Compose Material 3 开发，针对圆屏与方屏手表重新设计阅读、回复和通知体验，让抬腕浏览社区变得更顺手。

> 当前版本尚未接入论坛后端，首页会显示「暂无话题」。首次启动时，选择屏幕形状后点「暂时跳过」，即可进入首页。网页登录只在网页内生效，客户端仍为游客状态。

## 下载

<a href="https://github.com/Hanhanawa/Walnx-do/releases"><img alt="GitHub Releases" src="https://img.shields.io/badge/GitHub-Releases-181717?style=for-the-badge&logo=github&logoColor=white" /></a>
<a href="CONTRIBUTING.md"><img alt="Build From Source" src="https://img.shields.io/badge/Build-From%20Source-0A7CFF?style=for-the-badge&logo=gradle&logoColor=white" /></a>

> 从 [GitHub Actions](https://github.com/Hanhanawa/Walnx-do/actions/workflows/build-apk.yml) 下载构建产物时，请选择与手表架构匹配的已签名 APK；`-unsigned.apk` 不能直接安装。自行构建见[快速开始](#快速开始)。

## 特性

### 游客可用

- **Wear OS 原生体验**：支持圆形和方形屏幕，适配表冠滚动、手势返回与减少动态效果
- **本地草稿**：在首页下拉并点「发帖」，无需选择分类即可编辑、预览和保存草稿。可从「我的 → 内容与阅读 → 我的草稿」继续编辑。草稿只保存在内存中，应用进程结束后即丢失
- **个性化**：主题配色、动态取色、屏幕形状、阅读密度、字号/行距/版心、内容过滤等设置
- **应用语言**：默认跟随系统。可在「我的 → 应用设置 → 通用 → 应用语言」切换到 English、简体中文或繁體中文，重启后保留选择

### 依赖论坛数据的界面

以下界面尚未同步 Linux.do 的内容。客户端不会向论坛发布话题和回复，也不会发送私信。

- **话题浏览**：首页信息流、分类/标签发现、搜索、话题详情与相关话题
- **阅读模式**：连续阅读、阅读进度、预计阅读时间、目录定位、Mermaid 图表查看器
- **发帖与回复**：编辑器支持引用、图片/附件、预览与格式工具，支持楼层精准回复与楼中楼视图
- **互动**：表情回应、回应名单、Boost 短回复、投票、已解决答案、收藏与书签
- **通知中心**：回复、提及、点赞、关注、系统通知等分类查看与跳转
- **私信与频道**：私信会话、公开/私有/群组频道、消息多选与操作菜单

### 技术特性

- **Wear Compose Material 3**：统一使用 Wear M3 组件与动效，不引入手机端布局
- **Markdown Compose 渲染**：原生 Compose 渲染 Markdown/HTML、代码高亮、表格、图片与 SVG
- **性能优化**：R8 代码压缩与资源裁切、APK ABI 过滤、懒加载列表与按屏幕尺寸自适应
- **性能配置**：在 Wear OS 上采集启动和首页导航路径，有话题时进入话题详情，首页为空时进入「我的 → 应用设置 → 通用」。Release 构建直接使用仓库中的 [Baseline Profile 与 Startup Profile](CONTRIBUTING.md#baseline-profiles)
- **构建与签名**：Gradle 构建、外部签名材料、三 ABI（armv7 / armv8 / x86）Debug 与 Release 产物
- **CI**：GitHub Actions 自动构建 Debug/Release 并检查 ABI、ZIP 对齐与签名

## 快速开始

### 前置要求

- **JDK**：推荐使用与 CI 一致的 Temurin 21（编译目标为 17）
- **Android SDK**：Platform 37.2 和 Build Tools 37.0.0，可通过 Android Studio 的 SDK Manager 安装
- **Wear OS 设备 / 模拟器**：Android 7.1+（API 25 及以上）

### 安装步骤

1. **克隆仓库**

   ```bash
   git clone https://github.com/Hanhanawa/Walnx-do.git
   cd Walnx-do
   ```

2. **构建 Debug APK**

   ```bash
   export JAVA_HOME=/path/to/jdk
   export ANDROID_HOME=/path/to/android-sdk
   ./gradlew :app:assembleDebug
   ```

   构建产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

3. **安装到手表 / 模拟器**

   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   adb shell am start -W -n com.hanhanawa.walnxdo/.MainActivity
   ```

4. **构建 Release APK**

   ```bash
   ./gradlew :app:assembleRelease
   ```

   Release 启用 R8 混淆与资源裁切。未配齐[工作区外的签名材料](CONTRIBUTING.md#release-builds-and-signing)时生成未签名包。构建单个 ABI 时指定 `-PwalnxAbi`：

   ```bash
   ./gradlew :app:assembleRelease -PwalnxAbi=arm64-v8a
   ```

   支持的 ABI：`armeabi-v7a`、`arm64-v8a`、`x86`。

## 开发

- [架构与界面规范](AGENTS.md#repository-package-layout)：模块分工、界面组件与导航约定。
- [论坛只读接入](docs/NETWORK_INTEGRATION.md)：会话核验、访问验证、话题和楼层分页。
- [贡献指南](CONTRIBUTING.md)：构建、模拟器验证、签名和 CI。
- [AI 协作说明](AGENTS.md)：修改边界与交付检查。

## 项目结构

```text
Walnx-do/
├── app/
│   └── src/main/
│       ├── generated/baselineProfiles/ # Release 使用的启动与运行时配置
│       ├── java/com/hanhanawa/walnxdo/
│       │   ├── MainActivity.kt
│       │   ├── data/                  # 论坛接口、网页、表情、应用语言与更新
│       │   ├── model/                 # 论坛与文档模型、发帖模板和话题查询
│       │   └── ui/
│       │       ├── component/         # 可复用 Wear Compose 组件
│       │       │   ├── markdown/      # Markdown/HTML Compose 渲染器
│       │       │   └── settings/      # 设置组件
│       │       ├── navigation/        # AppRoute 与 Navigation 3 注册
│       │       ├── screen/            # 首页、话题、消息、搜索、个人页等
│       │       ├── state/             # 本地状态与偏好
│       │       └── theme/             # Wear M3 主题与动态取色
│       └── res/                       # 字符串、图标与主题资源
├── baselineprofile/                   # Wear OS 性能配置采集器
├── docs/                              # 应用图标与论坛接入说明
├── .github/workflows/                 # GitHub Actions 构建矩阵
├── build.gradle.kts
├── gradle/libs.versions.toml
└── settings.gradle.kts
```

## 技术栈

- **语言**：Kotlin 2.5
- **UI**：Jetpack Compose + Wear Compose Material 3 1.7.2、Navigation 3
- **构建**：Android Gradle Plugin 9.5.3、Gradle 9.9.4、R8 代码压缩与资源裁切
- **Markdown/HTML**：commonmark + jsoup + 原生 Compose 渲染、代码高亮、SVG 渲染
- **图片**：帖子正文支持本地、内联和 SVG 图片，不下载远程图片。表情回应单独读取站点配置与原图，离线时使用内置图片或系统表情。
- **主题**：Material Color Utilities 动态取色
- **论坛网络层**：Retrofit + OkHttp，已定义只读接口，尚未启用请求
- **序列化**：kotlinx.serialization
- **签名**：lsplugin.apksign 1.5（签名材料位于工作区外）

## 关于 Linux.do

[Linux.do](https://linux.do/) 是一个真诚、友善、团结、专业的技术社区，汇聚了众多热爱技术、乐于分享的开发者。Walnx do 作为第三方客户端，致力于为社区成员提供更适合手表的浏览与轻互动体验。

**注意**：本项目为非官方客户端，与 Linux.do 官方无直接关联。

## 问题反馈

如果您在使用过程中遇到问题或有建议，欢迎：

- 在 [Linux.do](https://linux.do/) 论坛发帖讨论
- 提交 [Issue](https://github.com/Hanhanawa/Walnx-do/issues)
- 阅读[贡献指南](CONTRIBUTING.md)并提交 Pull Request

## 开源协议

Copyright © 2026 Hanhanawa and Walnx do contributors.

Walnx do 源代码采用 [GNU 通用公共许可证第 3 版或更高版本](LICENSE)（`GPL-3.0-or-later`）。部分 Wear Compose 组件和 Markdown 渲染器移植自上游开源项目，相关代码及第三方组件保留各自的版权声明和许可条款。

[应用图标](docs/WalnxDo_Full.svg)及其[单色版](docs/WalnxDo_Clean.svg)版权归 Hanhanawa 所有，保留所有权利，不在上述代码许可范围内。

## 致谢

感谢 [Linux.do](https://linux.do/) 社区的所有成员，是你们的真诚、友善、团结、专业让这个社区充满活力。

感谢所有[贡献者](https://github.com/Hanhanawa/Walnx-do/graphs/contributors)以及上游开源项目的作者与贡献者。

## 相关文档

- [贡献指南](CONTRIBUTING.md)
- [架构与界面规范](AGENTS.md#repository-package-layout)
- [开源协议](LICENSE)
