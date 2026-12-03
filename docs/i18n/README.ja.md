# SplitLedger（スプリットレジャー）

> **レシートを撮影し、品目をタップして割り勘し、予算を管理 — 広告ゼロ・アカウント登録不要・100%オフライン。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**パッケージ ID:** `io.appfactory.splitledger` · **バージョン:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **技術スタック:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## スイス・ユーティリティ ビジュアルアイデンティティ

SplitLedger は **Swiss Utility & Receipt-Tape Precision** デザインシステム（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）と高い表組み視認性を融合しています。

| ライトモード — 感熱レシートアイボリー | ダークモード — グラファイト台帳テープ | タップして選択 レシートキャンバス |
| :--- | :--- | :--- |
| 無漂白レシート紙の温かみ（`#FAF9F5`）に鮮明な白台帳カード（`#FFFFFF`）、`1dp` 罫線（`#DDD9CE`）、カーボンインク（`#121417`）。 | 深いカーボングラファイト背景（`#121417`）にスレート台帳サーフェス（`#1A1D22`）とアイボリー文字（`#F5F4EE`）。 | カスタム Compose `Canvas` による `8dp` ギザギザのレシート端、正規化された OCR バウンディングボックス、エレクトリックコバルト（`#0052FF` / `#6B9EFF`）の選択リング、方向記号バッジ（`+` / `→` / `✓` / `!`）。 |

- **タイポグラフィペアリング**: 見出しと台帳ラベルには **IBM Plex Sans**、すべての金額・税/チップ行・為替レート・残高差分には等幅数字（`tnum`）の **JetBrains Mono** を採用。
- **Material You ダイナミックカラー**: 標準では SplitLedger 独自の Swiss Utility パレットを使用し、設定から Android 12+ の壁紙連動カラーを任意でオンにできます。
- **触覚マイクロインタラクション**: 品目を選択する際の軽やかな `TextHandleMove` ハプティクスと、残高精算や PNG 割り勘カード出力時の `LongPress` スタンプ感触を搭載。

---

## Android ネイティブ機能

- **Android 共有シートターゲット (`ACTION_SEND`)**: カメラロール、チャットアプリ、ファイルマネージャからレシート画像（`image/*`）や PDF レシート（`application/pdf`）を直接 SplitLedger へ共有可能。
- **リサイズ可能な Jetpack Glance ホーム画面ウィジェット (`SplitLedgerWidget`)**: 現在のグループの純残高、未精算送金件数、月間予算ペースを表示し、ワンタップで **レシートスキャン** や **+ 支出追加** を起動できます。
- **静的アプリショートカット (`shortcuts.xml`)**: ランチャーアイコンを長押しして、**レシートスキャン**、**支出を追加**、**精算する** へ直接ジャンプできます。

---

## 無料機能 vs. Pro Vision 機能

SplitLedger は課金処理を無効化した2段階アーキテクチャ（`EntitlementRepository` による `AppTier.FREE` / `AppTier.PRO`、`BuildConfig.BILLING_ENABLED = false`）を採用しています。**設定** からいつでも **無料プラン** と **Pro プレビュー** を切り替えて全機能をローカルで検証できます。

| 機能 | 無料プラン（無制限） | Pro Vision（端末内処理） |
| :--- | :---: | :---: |
| 無制限のオフライン・グループ＆個人支出管理（1日上限なし・広告ゼロ） | 対応 | 対応 |
| 最小送金回数への精算簡略化とワンタップ**精算**スタンプ | 対応 | 対応 |
| 均等割り・金額指定・割合（%）・比率（シェア）分割モード | 対応 | 対応 |
| 税・サービス料・チップの比例配分（最大剰余方式による丸め処理） | 対応 | 対応 |
| 手動レシート写真添付 ＋ 4種類のリアルなデモレシート | 対応 | 対応 |
| 月間カテゴリ予算バー（外食・食料品・交通・旅行・住まい・経費控除） | 対応 | 対応 |
| PNG 割り勘カード・Markdown 表・CSV スプレッドシート・ローカル JSON バックアップ出力 | 対応 | 対応 |
| ワンタップ端末内品目別レシート OCR（`play` 版は ML Kit v2 / `foss` 版は行分割解析） | — | 対応 |
| 税・チップをリアルタイム比例配分するインタラクティブ **タップして選択** オーバーレイ | — | 対応 |
| 端末内での店舗名正規化＆経費控除対象の自動分類 | — | 対応 |
| 複数レシートの一括旅行・経費スキャナーキュー | — | 対応 |
| ローカルカスタム上書き対応の 32 通貨オフライン為替レート表 | — | 対応 |
| 複数ページ印刷対応の 経費・旅行 PDF ＋ CSV まとめバンドル出力 | — | 対応 |

---

## プライバシーマトリクス（`foss` vs `play`）

SplitLedger は [`app/build.gradle.kts`](../../app/build.gradle.kts) の `distribution` フレーバー次元により、配布形態ごとの依存関係を明確に分離しています。

| 項目 | `foss` フレーバー (F-Droid / IzzyOnDroid / GitHub) | `play` フレーバー (Google Play) |
| :--- | :--- | :--- |
| **`INTERNET` 権限** | **なし** — マニフェストに `INTERNET` 権限を含まず構造的にオフライン | 任意の同期機能のため `app/src/play/AndroidManifest.xml` のみに宣言 |
| **アカウントとログイン** | **オフライン FOSS モード** (`FossLocalAccountRepository`) — ローカル表示名のみ | 設定内の任意の **Credential Manager + Google ID + Firebase Auth**（未設定時はローカルプレビューへ自動フォールバック） |
| **クラウド同期** | ローカル JSON バックアップ・復元のみ (`FossCloudLedgerSyncRepository`) | 任意のオンデマンド **Cloud Firestore** スナップショット同期 (`PlayCloudLedgerSyncRepository`) — バックグラウンド計測なし |
| **端末内 OCR エンジン** | **FOSS ローカル行 OCR** (`FossReceiptOcrEngine` — 純 Kotlin によるグレースケール二値化＆行投影) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — バンドル済み端末内推論) |
| **広告とアナリティクス** | **広告ゼロ、解析ゼロ、クラッシュ追跡ゼロ** | **広告ゼロ、解析ゼロ、クラッシュ追跡ゼロ** |
| **再現可能ビルド設定** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | Play App Signing 互換 AAB |

---

## ソースからのビルド

**JDK 17** と **Android SDK 35**（`compileSdk = 35`, `minSdk = 26`）が必要です。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

再現可能なオープンソース版リリース APK をビルドするには次を実行します。

```bash
./gradlew assembleFossRelease
```

---

## GitHub 検索トピック

オーガニック発見向けに推奨されるリポジトリトピック:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## ライセンス

[Apache License, Version 2.0](../../LICENSE) の下でライセンスされています。
