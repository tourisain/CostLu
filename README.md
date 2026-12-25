# CostLu

![CostLu 首页设计预览](docs/preview-home.png)

> 上图为按实际布局参数生成的设计预览，最终效果以 APK 运行画面为准。

CostLu 是一款用 Kotlin 从零编写的本地证件与收据收藏工具。它把“收好一件东西”做成极简、安静的动作：石灰白纸面、黑色墨字、Playfair Display 艺术字母，以及无描边、无液态效果的纯色按钮。

- 应用名：**CostLu**
- 包名：`com.tourisain.costlu`
- 最低系统：Android 8.0（API 26）
- 目标系统：Android 15（API 35）
- 当前版本：**1.0.3**（versionCode 4）

## 设计

- 全身石灰白（lime-white）纸面与黑墨，没有第二种强调色
- 顶栏删除了应用图标和任何中文副标题，只剩最左侧的 **CostLu** 艺术字
- 软件名与最右侧设置圆钮在同一水平中线上对齐
- 首页只保留：品牌字、收藏索引、收藏列表、一个黑色加号
- 没有底部导航、统计卡、搜索框、页脚或装饰性大图
- 所有按钮为纯色平面按钮，无描边、无外框、无液态折射
- 图标为石灰白纸面 + 居中的黑色 Playfair 艺术字母 **CL**
- 字体：品牌与金额使用 Playfair Display，中文使用系统衬线字体，标签使用轻量无衬线

## 功能

- 证件与收据两类收藏，各带常用类别
- 名称、类别、签发 / 开具方、编号、日期
- 证件支持有效期；收据支持金额（人民币）
- 备注与相册影像；支持正反两面，图片压缩后存进应用私有目录
- 收藏列表按日期倒序排列，点击进入详情，详情右上角编辑
- 编辑页可删除单条收藏，删除前二次确认
- 设置里只有三项：导出备份、导入备份、关于 CostLu
- 设置行不显示副标题，也不显示底部隐私说明
- 备份为 ZIP（`costlu.json` + 影像），可完整迁移到另一台设备
- 无账户、无网络权限、无广告；资料只在本机

## 数据与备份

- 数据文件：应用私有目录 `files/costlu.json`
- 影像目录：应用私有目录 `files/photos/`
- 备份：设置 → 导出备份，选择一个目标位置，生成 `CostLu-backup-YYYYMMDD.zip`
- 恢复：设置 → 导入备份，确认后会替换当前全部收藏
- 应用关闭系统自动备份（`allowBackup=false`），避免资料在不知情的情况下离开本机

## 安装

发行版 APK 在 `dist/`：

```text
dist/CostLu-1.0.3.apk
dist/CostLu-1.0.3.apk.sha256
dist/CostLu-1.0.3-verify.txt
```

SHA-256：

```text
eae4f9d66d5b1de5c7424f4801f1ab5fe5adc2ee8ddbacaedda14fd1b4eb01f4  CostLu-1.0.3.apk
```

直接传到手机点击安装，或：

```bash
adb install -r dist/CostLu-1.0.3.apk
```

如果手机上装过用其他签名密钥构建的 CostLu，需要先卸载旧版；同一签名密钥的后续版本可直接覆盖安装。

## 构建与自动版本

本机是 arm64，Google 的 x86_64 aapt2 无法运行，因此项目使用 Ubuntu 原生 arm64 aapt2 + Java d8/apksigner 构建，产物是正常的、已签名的发行 APK。

```bash
bash scripts/release.sh --initial   # 首次构建：保持当前版本，签名并校验
bash scripts/release.sh             # 之后每次发版：versionCode +1，补丁号 +1
bash scripts/release.sh --minor     # 次版本更新，例如 1.0.3 -> 1.1.0
bash scripts/release.sh --major     # 主版本更新，例如 1.4.2 -> 2.0.0
bash scripts/release.sh --rebuild   # 同版本重构建（需要 --force 才覆盖已有 APK）
```

版本规则符合 Android 要求：

- `versionCode` 是单调递增整数，每次正常发版自动 +1
- `versionName` 是可读的语义化版本 `major.minor.patch`
- 两者在 aapt2 link 时写入 AndroidManifest
- 当前版本记录在 `version.properties`，构建成功后自动回写
- 构建流程自动执行签名校验、zipalign 校验、包名 / 版本 / targetSdk 校验，并生成 SHA-256 与校验报告

## 签名

- 密钥库：`keystore/costlu-release.jks`
- 别名：`costlu`
- 密码：`keystore/keystore.properties`（权限 600）
- 签名算法：RSA 4096，SHA-384，有效期 10000 天

**务必备份 `keystore/`。** 丢失密钥后，未来版本无法覆盖安装已安装的 CostLu，只能卸载重装。

## 许可

- Playfair Display：SIL Open Font License 1.1，许可见 `app/src/main/assets/fonts/OFL.txt`
- 应用本身由 tourisain 编写，联系方式：`tourisain@163.com`

## 开源许可

本项目**源代码**采用 [PolyForm Noncommercial License 1.0.0](LICENSE)（该许可属于「源码可用」许可，并非 OSI 定义的开源许可）：

- 可以自由学习、研究、修改、二次开发和再分发；
- **仅限非商业用途**；任何商业使用都必须事先取得作者的书面许可；
- 再分发或发布修改版本时，须保留本许可证及原有的版权与署名声明。

如需商业授权，请联系作者：tourisain <tourisain@163.com>。

Copyright © 2026 tourisain

注意：

- 本仓库不包含发布签名密钥（`*.jks`、`keystore.properties`、`local.properties`）与构建产物，自行构建请使用自己的签名配置。
- 第三方组件、字体、素材仍遵循其原有许可证，详见正文中的第三方声明 / 许可与署名或仓库内的许可文件。
- 特别注意：`third_party/p7zip/` 以及由它构建的 `app/src/main/jniLibs/libp7zip.so` 等属于第三方代码，遵循 GNU LGPL 2.1 / GPL 2.0 及 unRAR 许可限制，**不受本项目的非商业许可覆盖**；再分发时须同时遵守其原有许可并提供对应源码。

