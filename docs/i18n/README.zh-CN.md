# SplitLedger（分账账本）

> **随手拍收据、点选菜品分摊、轻松管预算 — 100% 离线运行，零广告免账号。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**软件包 ID:** `io.appfactory.splitledger` · **版本:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **技术栈:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## 瑞士实用主义视觉识别

SplitLedger 将 **Swiss Utility & Receipt-Tape Precision（瑞士实用主义与收据纸带精度）** 设计系统（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）与高对比度表格清晰度融为一体：

| 浅色模式 — 热敏收据象牙白 | 深色模式 — 石墨账本纸带 | 点选认领收据画布 |
| :--- | :--- | :--- |
| 温润的未漂白收据纸底色（`#FAF9F5`），搭配利落的白色账本卡片（`#FFFFFF`）、`1dp` 细分隔线（`#DDD9CE`）和碳黑墨水文字（`#121417`）。 | 深邃的碳石墨画布（`#121417`），搭配板岩灰账本表面（`#1A1D22`）与暖象牙白文字（`#F5F4EE`）。 | 自定义 Compose `Canvas` 绘制 `8dp` 锯齿收据边缘、归一化 OCR 边界框、电光钴蓝（`#0052FF` / `#6B9EFF`）认领框环及方向语义徽标（`+` / `→` / `✓` / `!`）。 |

- **字体搭配**：标题与账本标签采用 **IBM Plex Sans**，所有价格、税费/小费行、汇率及余额变动均采用等宽数字（`tnum`）的 **JetBrains Mono**。
- **Material You 动态调色板**：默认呈现 SplitLedger 专属的瑞士实用配色，也可在设置中按需开启 **Material You 动态取色**，随 Android 12+ 系统壁纸自动变色。
- **触觉微交互**：认领明细行时触发轻巧的 `TextHandleMove` 触觉反馈，结清余额或导出 PNG 分账卡片时提供 `LongPress` 机械盖章手感。

---

## 原生 Android 超级能力

- **Android 系统分享目标 (`ACTION_SEND`)**：直接从手机相册、聊天应用或文件管理器将收据图片（`image/*`）或 PDF 收据（`application/pdf`）分享至 SplitLedger 分账器。
- **可调整大小的 Jetpack Glance 主屏幕微件 (`SplitLedgerWidget`)**：实时展示当前群组净余额、未结清转账笔数和月度预算进度，并提供一键 **扫描收据** 与 **+ 记一笔** 快捷启动。
- **静态应用快捷方式 (`shortcuts.xml`)**：长按桌面应用图标即可直达 **扫描收据**、**记一笔** 或 **立即结清**。

---

## 免费版 vs. Pro Vision 功能

SplitLedger 采用零内购的双层级架构（通过 `EntitlementRepository` 管理 `AppTier.FREE` / `AppTier.PRO`，`BuildConfig.BILLING_ENABLED = false`）。随时可在 **设置** 中切换 **免费版** 与 **Pro 预览**，在本地完整体验所有工作流。

| 功能特性 | 免费版（无限使用） | Pro Vision（端侧处理） |
| :--- | :---: | :---: |
| 无限离线群组与个人支出（无每日上限、无广告） | 支持 | 支持 |
| 最少转账次数债务简化与一键 **结清** 盖章 | 支持 | 支持 |
| 均摊、按金额、按百分比与按份数分摊模式 | 支持 | 支持 |
| 税费、服务费与小费按比例分配（最大余额法舍入） | 支持 | 支持 |
| 手动附加收据照片 + 4 张高拟真演示收据 | 支持 | 支持 |
| 月度分类预算条（`餐饮`、`生鲜`、`交通`、`旅行`、`居家`、`可抵税`） | 支持 | 支持 |
| 导出 PNG 分账卡片、Markdown 表格、CSV 表格与本地 JSON 备份 | 支持 | 支持 |
| 一键端侧逐行收据 OCR（`play` 版使用 ML Kit v2 / `foss` 版使用开源行切分） | — | 支持 |
| 交互式 **点选认领** 收据叠加层（实时按比例计算税费与小费） | — | 支持 |
| 端侧商户名称规范化与自动可抵税分类标记 | — | 支持 |
| 多张旅行与税务收据批量扫描队列 | — | 支持 |
| 支持本地自定义覆盖的 32 种货币离线汇率表 | — | 支持 |
| 多页可打印税务与旅行 PDF + CSV 合并汇总导出包 | — | 支持 |

---

## 隐私矩阵（`foss` vs `play`）

SplitLedger 在 [`app/build.gradle.kts`](../../app/build.gradle.kts) 中通过 `distribution` 产品风味维度将不同分发渠道的依赖彻底隔离：

| 维度 | `foss` 风味 (F-Droid / IzzyOnDroid / GitHub) | `play` 风味 (Google Play) |
| :--- | :--- | :--- |
| **`INTERNET` 权限** | **无** — 清单文件中不含 `INTERNET` 权限，强制完全离线 | 仅在 `app/src/play/AndroidManifest.xml` 中声明，用于可选同步 |
| **账户与登录** | **离线 FOSS 模式** (`FossLocalAccountRepository`) — 仅使用本地显示名称 | 设置页可选 **Credential Manager + Google ID + Firebase Auth**（未配置时自动回退至本地预览） |
| **云端同步** | 仅支持本地 JSON 备份与恢复 (`FossCloudLedgerSyncRepository`) | 可选按需 **Cloud Firestore** 快照同步 (`PlayCloudLedgerSyncRepository`) — 零后台遥测 |
| **端侧 OCR 引擎** | **FOSS 本地行 OCR** (`FossReceiptOcrEngine` — 纯 Kotlin 灰度二值化与行投影) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — 内置离线推理) |
| **广告与分析** | **零广告、零分析、零崩溃追踪** | **零广告、零分析、零崩溃追踪** |
| **可复现构建标记** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | 兼容 Play App Signing 的 AAB |

---

## 从源码构建

需要 **JDK 17** 与 **Android SDK 35**（`compileSdk = 35`, `minSdk = 26`）。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

如需构建可复现的开源正式版 APK：

```bash
./gradlew assembleFossRelease
```

---

## GitHub 探索主题标签

推荐用于自然发现的仓库主题标签：

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## 开源协议

本项目基于 [Apache License, Version 2.0](../../LICENSE) 协议开源。
