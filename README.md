<div align="center">
  <img src="docs/WalnxDo.svg" width="160" alt="Walnx do Icon">
  <h1>Walnx do</h1>
  <p>
   一个实验性的 WearOS 第三方 Linux do 客户端，已对接基本的Linux.do网页版功能,并针对WearOS设备优化了浏览与操作体验。
  </p>
  <p>
    <a href="https://github.com/Hanhanawa/Walnx-do/releases"><img src="https://img.shields.io/github/v/release/Hanhanawa/Walnx-do?display_name=tag&logo=github&style=for-the-badge" alt="最新发行版"></a>
    <a href="https://github.com/Hanhanawa/Walnx-do/actions/workflows/build-apk.yml"><img src="https://img.shields.io/github/actions/workflow/status/Hanhanawa/Walnx-do/build-apk.yml?branch=main&label=CI&logo=githubactions&logoColor=white&style=for-the-badge" alt="CI 状态"></a>
    <a href="LICENSE"><img src="https://img.shields.io/github/license/Hanhanawa/Walnx-do?logo=gnu&style=for-the-badge" alt="GPL-3.0-or-later"></a>
  </p>
  <p><strong>简体中文</strong> · <a href="docs/en/README.md">English</a></p>
</div>

## 安装

支持 Android 7.1（API 25）及以上的 Wear OS 手表和模拟器，目标架构为 `armeabi-v7a`、`arm64-v8a` 和 `x86`。

从 [GitHub Releases](https://github.com/Hanhanawa/Walnx-do/releases) 下载与手表架构匹配的 APK；没有发行版时，可以试用 [CI 构建](https://github.com/Hanhanawa/Walnx-do/actions/workflows/build-apk.yml) 或自行构建。

### 从源码构建

在仓库根目录执行：

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

构建发行版：

```sh
./gradlew :app:assembleRelease
```

## 贡献

欢迎提交功能建议、问题报告、翻译改进和 Pull Request。请先阅读[贡献指南](CONTRIBUTING.md)、[翻译说明](CONTRIBUTING.md#translations)和[项目规范](AGENTS.md)。

遇到问题请[提交 Issue](https://github.com/Hanhanawa/Walnx-do/issues)，并附上复现步骤、设备型号和 Android 版本。

## 许可证

- 源代码采用 [GPL-3.0-or-later](LICENSE) 许可；第三方代码和资源保留各自的版权声明与许可条款。
- [应用单色图标](docs/WalnxDo_Clean.svg)版权归 Hanhanawa 所有，保留所有权利，不适用上述源码许可。

## 致谢
- [CN Wear Overlay](https://github.com/Star-ZER0/cnwearoverlay)：为小米、OPPO 和华为手表补充 Wear Compose 表冠触觉震动。
- [Linux.do]()：一个真诚、友善、团结、专业的社区
