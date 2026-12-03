# SplitLedger

![SplitLedger Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="split-ledger screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="split-ledger screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="split-ledger screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="split-ledger screenshot 4" /> |
<!-- SCREENSHOTS:END -->

> **Snap receipts, tap items to split, track budgets — 100% offline with zero ads or accounts.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![Website](https://img.shields.io/badge/Website-SplitLedger-0052FF?logo=googlechrome&logoColor=white)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/split-ledger.html)
[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](https://github.com/maansinghsidhu/split-ledger/releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](LICENSE)

**Website:** [SplitLedger Product Page](https://maansinghsidhu.github.io/northfield-software-ltd/apps/split-ledger.html) · **Downloads:** [GitHub Releases](https://github.com/maansinghsidhu/split-ledger/releases) · **Package ID:** `io.appfactory.splitledger` · **Version:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## Swiss Utility Visual Identity

SplitLedger pairs a **Swiss Utility & Receipt-Tape Precision** design system ([`docs/DESIGN_IDENTITY.md`](docs/DESIGN_IDENTITY.md)) with high-contrast tabular legibility:

| Light Mode — Thermal Receipt Ivory | Dark Mode — Graphite Ledger Tape | Tap-to-Claim Receipt Canvas |
| :--- | :--- | :--- |
| Warm unbleached receipt paper (`#FAF9F5`) with crisp ledger white cards (`#FFFFFF`), `1dp` hairline rules (`#DDD9CE`), and carbon ink (`#121417`). | Deep carbon graphite (`#121417`) canvas with slate ledger surfaces (`#1A1D22`) and warm ivory ink (`#F5F4EE`). | Custom Compose `Canvas` serrated `8dp` receipt tape edges, normalized OCR bounding boxes, Electric Cobalt (`#0052FF` / `#6B9EFF`) claim rings, and directional semantic badges (`+` / `→` / `✓` / `!`). |

- **Typography Pairing**: **IBM Plex Sans** for headers and ledger labels + **JetBrains Mono** (`tnum` tabular figures) for every price, tax/tip line, exchange rate, and balance delta.
- **Material You Dynamic Palette**: Defaults to SplitLedger's Swiss Utility palette, with an opt-in **Material You Dynamic Palette** toggle in Settings for Android 12+ wallpaper-derived colors.
- **Tactile Micro-Interactions**: Crisp `TextHandleMove` haptics when claiming line items and `LongPress` mechanical stamp feedback when settling balances or exporting PNG split cards.

---

## Native Android Superpowers

- **Android Share Sheet Target (`ACTION_SEND`)**: Share any receipt image (`image/*`) or PDF receipt (`application/pdf`) directly from your camera roll, chat app, or file manager into SplitLedger's splitter.
- **Resizable Jetpack Glance Home Screen Widget (`SplitLedgerWidget`)**: Displays your active group net balance, unsettled transfer count, and monthly budget pace with 1-tap **Scan Receipt** and **+ Expense** launch actions.
- **Static App Shortcuts (`shortcuts.xml`)**: Long-press the launcher icon to jump directly to **Scan Receipt**, **Add Expense**, or **Settle Up**.

---

## Free vs. Pro Vision Features

SplitLedger ships with a zero-billing two-tier architecture (`AppTier.FREE` / `AppTier.PRO` via `EntitlementRepository`, with `BuildConfig.BILLING_ENABLED = false`). Switch between **Free** and **Pro Preview** anytime in **Settings** to test every workflow locally.

| Capability | Free (Unlimited) | Pro Vision (On-Device) |
| :--- | :---: | :---: |
| Unlimited offline group & personal expenses (zero daily caps, zero ads) | Yes | Yes |
| Minimum-transfer debt simplification with 1-tap **Settle** stamp | Yes | Yes |
| Equal, Unequal, Percentage & Shares split modes | Yes | Yes |
| Proportional tax, service charge & tip allocation (Largest Remainder rounding) | Yes | Yes |
| Manual receipt photo attachments + 4 realistic demo receipts | Yes | Yes |
| Monthly category budget bars (`Dining`, `Groceries`, `Transit`, `Travel`, `Home`, `Tax Deductible`) | Yes | Yes |
| Export PNG split cards, Markdown tables, CSV spreadsheets & local JSON backups | Yes | Yes |
| 1-tap on-device itemized receipt OCR (`ML Kit v2` in `play` / row segmentation in `foss`) | — | Yes |
| Interactive **Tap-to-Claim** visual receipt overlay with live proportional tax & tip | — | Yes |
| On-device merchant normalization & automatic tax-deductible categorization | — | Yes |
| Batch multi-receipt travel & tax scanner queue | — | Yes |
| 32-currency offline exchange rate table with editable local overrides | — | Yes |
| Consolidated multi-page printable Tax & Travel PDF + CSV bundle | — | Yes |

---

## Privacy Matrix (`foss` vs `play`)

SplitLedger isolates distribution dependencies cleanly across two Gradle product flavors on the `distribution` dimension in [`app/build.gradle.kts`](app/build.gradle.kts):

| Dimension | `foss` Flavor (F-Droid / IzzyOnDroid / GitHub) | `play` Flavor (Google Play) |
| :--- | :--- | :--- |
| **`INTERNET` Permission** | **None** — zero `INTERNET` permission in manifest; offline by enforcement | Declared strictly in `app/src/play/AndroidManifest.xml` for optional sync |
| **Account & Sign-In** | **Offline FOSS Mode** (`FossLocalAccountRepository`) — local display name only | Optional **Credential Manager + Google ID + Firebase Auth** in Settings (falls back to Local Preview when unprovisioned) |
| **Cloud Sync** | Local JSON backup & restore only (`FossCloudLedgerSyncRepository`) | Optional on-demand **Cloud Firestore** snapshot sync (`PlayCloudLedgerSyncRepository`) — zero background telemetry |
| **On-Device OCR Engine** | **FOSS Local Row OCR** (`FossReceiptOcrEngine` — pure Kotlin grayscale thresholding & row projection) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — bundled on-device inference) |
| **Ads & Analytics** | **Zero ads, zero analytics, zero crash trackers** | **Zero ads, zero analytics, zero crash trackers** |
| **Reproducible Build Flags** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | Play App Signing compatible AAB |

---

## Build From Source

Requires **JDK 17** and **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

To build the reproducible open-source release APK:

```bash
./gradlew assembleFossRelease
```

---

## GitHub Discovery Topics

Recommended repository topics for organic discovery:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
