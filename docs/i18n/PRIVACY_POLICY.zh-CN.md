# SplitLedger — 隐私政策

**最后更新:** 2026-12-02 · **软件包 ID:** `io.appfactory.splitledger`

> **语言:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 本地优先的账本存储
您的支出群组、成员余额、结算历史、月度分类预算以及自定义汇率覆盖均 **100% 存储在本地** 设备数据库中。SplitLedger 无需强制注册或创建账户即可立即使用。

## 2. 端侧收据扫描（`相机`、`相册`、`PDF`）
您在 SplitLedger 中拍摄或分享传入的收据图片与 PDF 均 **100% 在设备本地** 处理，用于提取明细项、税费、服务费与小费。收据照片绝不会离开您的手机进行 OCR 识别，临时分享导入或导出缓存文件随时可在 **设置** 中清除。

## 3. 零广告与零追踪
SplitLedger 的任何版本均 **不包含广告 SDK**、**不包含行为分析工具**，也 **不包含任何第三方追踪库**。

## 4. 开源离线模式（`foss` 风味）
开源 `foss` 构建版本（通过 F-Droid、IzzyOnDroid 和 GitHub Releases 分发）声明 **零 `INTERNET` 权限**。所有账本、收据附件及 JSON/CSV 备份仅保留在本地设备存储中。

## 5. 可选云端备份与账户删除（`play` 风味）
账户登录完全自愿且可选。如果您选择在 Google Play 版本中使用 Google 或邮箱/密码登录，SplitLedger 仅会为您的账户在专属的 Firebase 租户（`split-ledger-ewli6`）和 Firestore 数据库（`split-ledger`）中存储一份隔离的 JSON 备份快照。您随时可在 **设置** 中一键退出登录，或在保留本地离线账本的同时永久删除您的云端账户与备份。

## 6. 数据可携性与信息免责声明
您始终对自己的记录拥有完全控制权：
- 直接从 **设置** 或 **月度预算与保险箱** 导出完整的 JSON 备份或 CSV/PDF 支出报告。
- 随时从便携式 JSON 备份恢复数据。
- 离线汇率为内置估算值，您可按每次旅行在本地手动覆盖；导出的 PDF 与 CSV 数据包仅作整理记录之用，不构成正式税务建议。在结算付款前，请务必核对扫描识别的收据总额。
