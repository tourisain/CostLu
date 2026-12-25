# CostLu

> 本地证件与收据收藏：把每一张重要的纸安静收好。

![CostLu banner](docs/banner.png)

[![License](https://img.shields.io/badge/license-CC%20BY--NC--SA%204.0-111111)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/tourisain/CostLu?color=111111)](https://github.com/tourisain/CostLu/releases/latest)
![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84)
![Language](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)

[下载 APK](https://github.com/tourisain/CostLu/releases/latest) · [更新日志](CHANGELOG.md) · [问题反馈](https://github.com/tourisain/CostLu/issues) · [参与贡献](CONTRIBUTING.md)

## 简介

CostLu 是一款用 Kotlin 从零编写的本地证件与收据收藏工具，界面围绕「收好一件东西」这一动作设计：石灰白纸面、墨黑文字、Playfair Display 艺术字母，以及无描边、无液态效果的纯色按钮。它不依赖 Jetpack Compose，全部界面由 Android `View` / `Canvas` 绘制。

- 应用名：**CostLu**
- 包名：`com.tourisain.costlu`
- 当前版本：**1.0.3**（versionCode 4）
- 最低系统：Android 8.0（API 26） · 目标系统：Android 15（API 35）

## 特性

- 证件与收据两类收藏，各带常用类别。
- 记录名称、类别、签发 / 开具方、编号、日期；证件支持有效期，收据支持人民币金额。
- 备注与相册影像；支持正反两面，图片压缩后存入应用私有目录。
- 收藏列表按日期倒序，点击进入详情，详情右上角编辑；编辑页可删除单条记录，删除前二次确认。
- 设置页只保留导出备份、导入备份与「关于 CostLu」。
- 备份为 ZIP（`costlu.json` + 影像），可在另一台设备完整恢复；恢复前会二次确认并替换当前全部收藏。
- 无账户、无网络权限、无广告；资料只保存在本机。

## 预览

![CostLu 首页设计预览](docs/preview-home.png)

> 图为按实际布局参数生成的设计预览，最终效果以 APK 运行画面为准。

## 下载安装

最新版 APK 通过 [GitHub Releases](https://github.com/tourisain/CostLu/releases/latest) 发布：

- `CostLu-1.0.3.apk`（[下载](https://github.com/tourisain/CostLu/releases/download/v1.0.3/CostLu-1.0.3.apk)）
- SHA-256：

```text
12b939991934c9a2ca2bcd521dd0cd11d53eaaa07d76dfa47e5fe5d3af4a9320  CostLu-1.0.3.apk
```

```bash
adb install -r CostLu-1.0.3.apk
```

如果手机上安装过使用其他签名密钥构建的 CostLu，需要先卸载旧版；同一密钥的后续版本可直接覆盖安装。

## 数据与备份

- 数据文件：应用私有目录 `files/costlu.json`
- 影像目录：应用私有目录 `files/photos/`
- 导出：设置 → 导出备份，选择目标位置，生成 `CostLu-backup-YYYYMMDD.zip`
- 恢复：设置 → 导入备份，确认后替换当前全部收藏
- 已关闭系统自动备份（`allowBackup=false`），资料不会在不知情的情况下离开本机

## 构建

本项目不使用 Gradle，而是通过 `scripts/release.sh` 直接调用 Kotlin 编译器与 Android SDK 工具链。环境要求：

- JDK 17+、Kotlin 编译器与 `kotlin-stdlib.jar`
- R8 / D8、`aapt2`、`zipalign`、`apksigner`、`zip`、`unzip`、`python3`
- API 35 与 API 34 扩展 `android.jar`

脚本默认读取 `/root/timefan-tools/` 下的工具路径，可用环境变量（`KOTLINC_BIN`、`KOTLIN_STDLIB`、`ANDROID_JAR`、`LINK_JAR`、`R8_JAR`）覆盖。

```bash
bash scripts/release.sh --initial   # 首次构建：保持当前版本
bash scripts/release.sh             # 之后每次发版：versionCode +1，补丁号 +1
bash scripts/release.sh --minor     # 次版本更新
bash scripts/release.sh --major     # 主版本更新
bash scripts/release.sh --rebuild   # 同版本重构建
```

构建流程会执行签名校验、zipalign 校验、包名 / 版本 / targetSdk 校验，并输出 SHA-256 与校验报告到 `dist/`。**发布签名密钥不在仓库中**，请使用自己的密钥库；首次构建脚本会在 `keystore/` 生成密钥与密码文件，请自行备份。

## 项目结构

```text
app/src/main/
  java/com/tourisain/costlu/
    MainActivity.kt
    Haptics.kt
    data/
      Record.kt              收藏记录模型
      RecordStore.kt         JSON 存储与备份
    ui/
      BackdropView.kt        纸面背景
      Palette.kt             石灰白 / 墨黑配色
      Ui.kt                  字体与绘制工具
      Controls.kt            按钮与控件
      HomeScreen.kt          首页列表
      DetailScreen.kt        详情页
      EditorScreen.kt        新增 / 编辑
      Overlays.kt            设置与关于
  assets/fonts/              Playfair Display 与 OFL 许可
  res/                       图标与主题资源
docs/                        横幅、预览图与设计资源脚本
scripts/release.sh           版本 + 构建 + 签名 + 校验
version.properties           当前发行版本
```

## 技术栈

- Kotlin，纯 Android `View` / `Canvas`，无 Jetpack Compose 依赖
- Playfair Display 字体（OFL 1.1）与系统中文衬线 / 无衬线字体
- 本地 JSON 存储与 ZIP 备份（`java.util.zip`）

## 权限与隐私

- 仅申请 `VIBRATE` 权限，用于触感反馈。
- **无网络权限**、无账户、无广告、无统计。
- 所有收藏与影像只在本机应用私有目录；导出备份需要用户手动选择目标位置。

## 第三方与致谢

- Playfair Display：SIL Open Font License 1.1。
- Android SDK / 系统 API：Apache License 2.0。

完整声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 许可证

本项目**源代码**采用 [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International（CC BY-NC-SA 4.0）](LICENSE)：

- **署名**：再分发或修改时须保留作者署名（tourisain）与许可链接，并说明是否做过修改；
- **非商业**：不得将本项目用于商业目的；商业使用必须事先取得作者的书面许可；
- **相同方式共享**：基于本项目创作的派生作品须以相同的 CC BY-NC-SA 4.0 许可发布。

该许可证不是 OSI 认可的软件开源许可证。

商业授权请联系作者：tourisain <tourisain@163.com>。

Copyright © 2026 tourisain

本仓库不包含发布签名密钥（`*.jks`、`keystore.properties`、`local.properties`）与构建产物；APK 仅通过 Releases 提供。第三方组件、字体与素材仍遵循各自原有的许可证。
## 参与贡献

欢迎通过 [Issues](https://github.com/tourisain/CostLu/issues) 反馈问题或提出建议，也欢迎提交 Pull Request。请先阅读 [CONTRIBUTING.md](CONTRIBUTING.md) 与 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)；安全问题请按 [SECURITY.md](SECURITY.md) 私下报告。

## 联系

- 作者：tourisain
- 邮箱：tourisain@163.com
