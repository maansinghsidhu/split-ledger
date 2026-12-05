# SplitLedger — Privacy Policy

**Last Updated:** 2026-12-02 · **Package IDs:** `com.splitledger` (Google Play) · `io.appfactory.splitledger` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. Local-First Ledger Storage
Your expense groups, member balances, settlement history, monthly category budgets, and custom currency overrides are stored **100% locally** in your device database. SplitLedger works immediately with zero mandatory sign-up or account creation.

## 2. On-Device Receipt Scanning (`Camera`, `Gallery`, `PDF`)
Receipt images and PDFs you capture or share into SplitLedger are processed **100% on your device** to extract line items, taxes, service charges, and tips. Receipt photos never leave your phone for OCR processing, and temporary shared-import or export cache files can be cleared anytime from **Settings**.

## 3. Zero Ads & Zero Trackers
SplitLedger contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries** in either edition.

## 4. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**. All ledgers, receipt attachments, and JSON/CSV backups stay exclusively in local device storage.

## 5. Optional Cloud Backup & Account Deletion (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email/Password in the Google Play build, SplitLedger stores an isolated JSON backup snapshot (protected in transit via TLS and encrypted at rest by Google Cloud Firestore) in your dedicated Firebase tenant (`split-ledger-ewli6`) and Firestore database (`split-ledger`) solely for your account. SplitLedger contains **zero advertising SDKs**, **zero analytics**, and strips Advertising ID (`AD_ID`) and AdServices permissions. You can log out with one tap or permanently delete your cloud account and backup anytime from **Settings** (while keeping your local offline ledger intact) or via our [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#split-ledger). See also the unified [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#split-ledger).

## 6. Data Portability & Informational Disclaimer
You retain full control over your records at all times:
- Export complete JSON backups or CSV/PDF expense reports directly from **Settings** or **Budgets & Vault**.
- Restore from portable JSON backups anytime.
- Offline exchange rates are bundled estimates you can override locally per trip; exported PDF and CSV packets are organizational records and not formal tax advice. Always review scanned receipt totals before settling payments.
