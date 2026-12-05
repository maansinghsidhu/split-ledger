# SplitLedger — Deep QA Button, Feature, Screenshot & 13-Language Visual Audit Report

- **App / Package**: SplitLedger (`io.appfactory.splitledger` FOSS / `com.splitledger` Play)
- **Repository / Branch / PR**: `maansinghsidhu/split-ledger` (`feat/deep-qa-button-i18n-audit`, PR #3)
- **Final Pre-Merge Verification CI Run**: [GitHub Actions Run #47564517487](https://github.com/maansinghsidhu/split-ledger/actions/runs/47564517487) (`completed` / `success`)
  - **Stage 1 (`spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest`)**: `completed` / `success` ([job](https://github.com/maansinghsidhu/split-ledger/actions/runs/47564517487/job/145813125747))
  - **Stage 2 (Dual-Flavor R8 Release APKs, FOSS Purity, 16 KB Page-Size Alignment, API 33 KVM Maestro E2E + 13-Locale Sweep + Logcat 0-Crash Gate)**: `completed` / `success` ([job](https://github.com/maansinghsidhu/split-ledger/actions/runs/47564517487/job/145814038407))
- **i18n Validator (`python ../../scripts/validate_i18n.py split-ledger`)**: `[PASS]` across all 13 locales (`en`, `es`, `pt-BR`, `fr`, `de`, `it`, `ja`, `ko`, `zh-CN`, `hi`, `id`, `tr`, `ar`)

---

## 1. Real Bugs, UX Defects & i18n Issues Found and Fixed

1. **Frozen `SettingsUiState` on Secondary `NavHost` Routes (`AppRoot.kt`)**:
   - **Root Cause**: `registerSecondaryRoutes(...)` captured a single `settingsState` value from the initial `NavHost` composition lambda. Tapping `Activate Pro Vision Preview` inside `SubscriptionScreen` updated `EntitlementRepository.tier`, yet `SubscriptionScreen` (and `AuthScreen`) never recomposed with the updated `currentTier`, `statusMessage`/`statusText`, or `authState`.
   - **Fix**: Removed the stale `settingsState` parameter from `registerSecondaryRoutes(...)` and collected `settingsVm.uiState.collectAsStateWithLifecycle()` reactively inside both `composable(AUTH_ROUTE)` and `composable(SUBSCRIPTION_ROUTE)`. Verified in `19_subscription_pro_activated.png`: tapping `Activate Pro Vision Preview` immediately flipped the top badge to `PRO VISION`, changed the CTA to `Return to Free Tier`, and displayed `Switched to SplitLedger Pro preview`.
2. **Optimistic Tier State Update (`LocalPreviewEntitlementRepository.kt`)**:
   - **Fix**: Moved `applyTier(tier)` before the suspending DataStore disk write in `setPreviewTier(tier)` so Free <-> Pro preview switches update UI state immediately without waiting on disk I/O.
3. **100% Runtime Localization & Missing Resource Keys (`LocalizedText.kt`, `CurrencyCatalog.kt`, `values*/strings.xml`)**:
   - Added `LocalizedText` / `resolveLocalizedText` / `authProviderLabelRes` and wired `statusText` across `LedgerViewModel`, `SplitScanViewModel`, `BudgetsVaultViewModel`, and `SettingsViewModel` so snackbars, offline account mode labels, and error states localize at runtime across all 13 languages.
   - Added `CurrencyCatalog.localizedName(...)` via `java.util.Currency.getInstance(...).getDisplayName(locale)` so all 32 currency names translate per locale.
   - Added 96 missing keys across all 13 `strings.xml` files (`ledger_err_diner_name`, `auth_mode_*`, `auth_provider_*`, `msg_*`) and corrected German/Italian/French/Indonesian wording (`sub_col_free`, `currency_active_badge`, `sub_cta_upgrade`).
4. **Silent No-Op & Missing Validation Fixes (`SplitScanViewModel.kt`, `LedgerScreen.kt`)**:
   - `SplitScanViewModel.exportMarkdownSummary(...)` now emits localized `R.string.msg_split_md_empty` instead of silently returning when `subtotal <= 0L`.
   - `AddMemberDialog` in `LedgerScreen.kt` now shows an inline localized validation error (`R.string.ledger_err_diner_name`) when submitting a blank diner name, and uses `Locale.getDefault()` for date formatting.
5. **Multi-Locale Visual Wrapping & Truncation Fixes (`AppRoot.kt`, `LedgerScreen.kt`, `SplitScanScreen.kt`, `SubscriptionScreen.kt`, `SettingsSecondaryCards.kt`)**:
   - Changed `SplitLedgerBottomBar` labels to `MaterialTheme.typography.labelSmall`, resolving ellipsis clipping on long German (`Einstellungen`) and Brazilian Portuguese (`Configurações`) tab labels.
   - Switched group/action chips in `LedgerScreen.kt` and the 4 Demo Receipt Bench chips in `SplitScanScreen.kt` from horizontally-scrolling `Row`s to `FlowRow`, keeping `New Group`, `Diner`, and all 4 demo chips visible without horizontal clipping.
   - Added `TextAlign.Center` and tighter horizontal padding in `LedgerScreen.kt` action buttons, widened `Free`/`Pro` columns (`60.dp`/`42.dp` centered) in `SubscriptionScreen.kt`, and allowed `maxLines = 2` on legal links in `SettingsSecondaryCards.kt`.
6. **13-Locale Sweep Entry Point & CI Artifact Harness (`MainActivity.kt`, `.github/scripts/run-maestro-ci.sh`, `.maestro/`)**:
   - Added `MODE_SETTINGS` (`"settings"`) launch extra in `MainActivity.kt` so automated verification captures both Home (`*_01_home.png`) and Settings (`*_02_settings.png`) cleanly across all 13 locales.
   - Isolated `.maestro/seed/04-prepare-populated-i18n-state.yaml` from the main E2E suite, collected `01..35` PNGs into `maestro-artifacts/buttons/`, generated `buttons_contact_sheet.png` (35 images) and `i18n_contact_sheet.png` (26 images), and enforced 0-crash logcat verification.

---

## 2. Verified Button & E2E Flow Matrix (KVM API 33 Emulator — 3/3 Maestro Suites Passed)

All 3 Maestro suites in `maestro-report.xml` reported `status="SUCCESS"` (`tests="3" failures="0"`):
- `01-launch-ledger-and-split` (`129.323s`, `SUCCESS`)
- `02-scan-demo-and-budgets` (`90.917s`, `SUCCESS`)
- `03-settings-subscription-and-offline` (`203.803s`, `SUCCESS`)

Contact sheet verified: `maestro-artifacts/buttons_contact_sheet.png` (35 images).

| # | Screenshot Filename | Control / Action Verified | Observed Real Functional Outcome |
|---|---|---|---|
| 01 | `01_ledger_empty_home.png` | Cold app launch (`clearState: true`) | Renders `Weekend Crew (USD)`, `FREE TIER`, `Your Position $0.00`, empty receipt tape card |
| 02 | `02_ledger_banner_dismissed.png` | Tap close (`X`) on offline backup banner | Banner dismissed & persisted in DataStore (`Load Sample Tokyo Trip Ledger` CTA visible) |
| 03 | `03_ledger_new_group.png` | Tap `New Group`, enter `"Paris Trip"`, tap `Create` | Created `"Paris Trip (USD)"` chip, switched active header to `Paris Trip`, snackbar `Created ledger "Paris Trip" (USD)` |
| 04 | `04_ledger_diner_added.png` | Tap `Diner`, enter `"Chloe"`, tap `Add` | Added `"Chloe"` to Paris Trip, snackbar `Added Chloe to Paris Trip` |
| 05 | `05_add_expense_sheet.png` | Tap `Add Expense`, fill `"Croissant Cafe"` & `"42.00"`, tap `Apply Defaults (8% tax · 18% tip)` | Computed `$50.40` total across 4 diners (`$12.60` each equal split) inside `AddExpenseBottomSheet` |
| 06 | `06_ledger_expense_saved.png` | Tap `Save Expense` | Saved `Croissant Cafe ($50.40)` to Room, `YOUR NET POSITION +$37.80`, 3 settlements (`$12.60` each) |
| 07 | `07_ledger_png_share.png` | Tap `PNG Card` on `Croissant Cafe` | Generated receipt bitmap & opened Android system Sharesheet |
| 08 | `08_ledger_delete_undo_bar.png` | Dismiss share sheet, tap Delete icon on `Croissant Cafe` | Removed card, reset position to `$0.00`, displayed `Removed "Croissant Cafe"` + `Undo` snackbar |
| 09 | `09_ledger_expense_restored.png` | Tap `Undo` on snackbar | Restored `Croissant Cafe ($50.40)` & `+$37.80` net position, snackbar `Restored "Croissant Cafe"` |
| 10 | `10_ledger_personal_scope.png` | Tap `Personal Only` chip | Switched header to `Personal Ledger`, `PERSONAL SPEND (USD) $0.00` |
| 11 | `11_ledger_sample_loaded.png` | Tap `Load Sample Tokyo Trip Ledger` | Seeded `Tokyo Autumn Trip (USD)` (`+$69.88` net, `$223.01` total, 3 settlements, `Yokocho Ramen House $125.64`) |
| 12 | `12_ledger_settled_transfer.png` | Tap `Settle` on `Ken -> You ($55.75)` | Recorded transfer, updated net balance to `+$14.13`, reduced settlements to `(2)`, snackbar `Marked settlement complete` |
| 13 | `13_ledger_csv_share.png` | Tap `CSV` in settlements header | Generated `splitledger-expenses.csv` & opened Android system Sharesheet |
| 14 | `14_ledger_search_match.png` | Enter `"Ramen"` in search field | Filtered visible list cleanly to `Yokocho Ramen House ($125.64)` |
| 15 | `15_ledger_search_cleared.png` | Tap `Back` & clear search query | Restored full ledger view & cleared search box |
| 16 | `16_scan_free_home.png` | Tap `Scan` bottom navigation tab | Rendered `Scan & Tap-to-Claim` (`FREE TIER`), Demo Receipt Bench (`FlowRow`), & Pro Vision upsell card |
| 17 | `17_subscription_from_scan.png` | Tap `Explore Pro Vision Plans` | Navigated to `SplitLedger Pro` (`Current Plan: SplitLedger Free`) |
| 18 | `18_subscription_plans.png` | Cycle `Monthly` -> `Lifetime` -> `Yearly` plan cards | Highlighted selected `Yearly (SAVE 44%)` plan & displayed full Free vs Pro matrix + `Activate Pro Vision Preview` |
| 19 | `19_subscription_pro_activated.png` | Tap `Activate Pro Vision Preview` & `Restore Purchases` | Top badge updated to `PRO VISION`, CTA flipped to `Return to Free Tier`, snackbar `Switched to SplitLedger Pro preview` |
| 20 | `20_scan_pro_visual_overlay.png` | Navigate back & tap `Bistro Ramen & Izakaya` | Loaded Pro `TAP-TO-CLAIM RECEIPT OVERLAY` with interactive diner selector & rendered receipt bitmap |
| 21 | `21_scan_pro_item_claimed.png` | Tap `Active diner Maya` & `Claim receipt item 1` | Claimed `2x Tonkotsu Ramen ($34.00)`, updated Maya's breakdown to `Items $34.00 + Tax/Tip $30.64 = $64.64` |
| 22 | `22_scan_line_list.png` | Switch to `Line List (6)` chip | Rendered itemized editable line list (`Maya` badge on `2x Tonkotsu Ramen $34.00`) |
| 23 | `23_scan_all_claimed_ready.png` | Add `"Matcha"` / `"5.00"`, tap `20% Tip`, tap `Split Unclaimed` | Added `Matcha ($5.00)`, raised tip to `$20.00`, split all unclaimed items with zero remaining warnings |
| 24 | `24_scan_saved_to_ledger.png` | Tap `Save to Weekend Crew` | Saved `"Ramen House"` (`7 items`, `$133.54`) into `Weekend Crew`, `YOUR NET POSITION +$106.36` |
| 25 | `25_scan_draft_cleared.png` | Return to `Scan`, load `Trader Joe's #104`, tap `Clear Scan Draft` | Reset draft totals to `$0.00`, cleared merchant input, snackbar `Cleared current receipt scan draft.` |
| 26 | `26_budgets_pro_home.png` | Toggle Pro Preview in Settings -> open `Budgets` tab | Rendered `Monthly Budgets & Vault` (`PRO VISION`), 5 category bars, Tax Folder, and 32-Currency Converter |
| 27 | `27_budgets_limit_edited.png` | Tap `Dining & Coffee`, enter `"500.00"`, tap `Save` | Updated limit to `$0.00 / $500.00`, snackbar `Updated Dining & Coffee budget` |
| 28 | `28_budgets_batch_demo.png` | Tap `Batch Demo` in Pro Batch Travel & Tax Folder | Scanned 2 tax-deductible receipts (`$229.62`: `Staples` `$129.62`, `CAFE Odeon Zurich` `CHF 88.00`), updated Business & Tax bar |
| 29 | `29_budgets_converter_swapped.png` | Open `From EUR`, search `"JPY"`, select `JPY · ¥`, tap `Swap currencies` | Swapped converter to `From USD` -> `To JPY`, live-converted `100.00 USD` to `¥15,200` |
| 30 | `30_budgets_custom_rate.png` | Tap `EUR • Euro`, enter `"0.95"`, tap `Save Rate` (then verified `Reset`) | Updated rate row to `0.9500 / USD` with `Eurozone • Custom rate`, snackbar `Saved offline EUR rate (0.95 / USD)` |
| 31 | `31_settings_profile_synced.png` | `Settings` -> `Configure Local Profile` -> `Save Profile` -> `Sync Now` -> `Log Out` confirm | Saved `Local FOSS User`, recorded `Last snapshot: ...`, logged out offline safely |
| 32 | `32_settings_dark_theme.png` | Tap `Dark` appearance chip (then switched back to `System`) | Switched full Material 3 Swiss dark theme cleanly with crisp contrast on cards & bottom bar |
| 33 | `33_settings_language_dialog.png` | Tap `Language` (`Change`) | Displayed `Choose Language` dialog with `System Default` + all 13 target locales rendered in native scripts |
| 34 | `34_settings_privacy_sheet.png` | Confirm `Clear Temporary Export Cache` -> tap `Privacy Policy` | Opened `Privacy Policy` modal bottom sheet with local-first & FOSS disclosures |
| 35 | `35_settings_licenses_dialog.png` | Dismiss Privacy/Terms sheets -> tap `Open-Source Licenses` | Opened Apache 2.0 dependency attribution dialog (`Done`) |

---

## 3. Visual Verification Across All 13 Locales (`i18n_contact_sheet.png` — 26 Screenshots)

Every locale was applied on API 33 KVM emulator using `cmd locale set-app-locales io.appfactory.splitledger`, seeded with the populated `Tokyo Autumn Trip` ledger, captured across Home (`*_01_home.png`) and Settings (`*_02_settings.png`), and visually inspected with `read_file`:

| Locale | Home & Settings Screenshots | Visual / RTL / Typography / Overflow Verdict |
|---|---|---|
| `en` | `en_01_home.png`, `en_02_settings.png` | PASS — Baseline layout, full chip rows & bottom bar labels clean, zero overlap |
| `es` | `es_01_home.png`, `es_02_settings.png` | PASS — All UI labels translated (`Libro`, `Escanear`, `Presupuestos`, `Ajustes`), chips wrap cleanly, zero clipping |
| `pt-BR` | `pt-BR_01_home.png`, `pt-BR_02_settings.png` | PASS — `Configurações` bottom nav item & `Orçamentos` render cleanly with zero ellipsis truncation; buttons & chips fit cleanly |
| `fr` | `fr_01_home.png`, `fr_02_settings.png` | PASS — `Grand livre`, `Paramètres`, `Scanner et partager`, `Passer à Pro et comparer` render with zero truncation or overlap |
| `de` | `de_01_home.png`, `de_02_settings.png` | PASS — `Einstellungen` bottom nav label renders in full (`labelSmall`); long German compounds (`Standard-Buchwährung`, `Lokales Profil einrichten`) fit cleanly |
| `it` | `it_01_home.png`, `it_02_settings.png` | PASS — `Impostazioni`, `Scansiona e dividi`, `Configura profilo locale` fit without clipping or wrapping bugs |
| `ja` | `ja_01_home.png`, `ja_02_settings.png` | PASS — Japanese glyphs crisp; `スキャン&割り勘` and `支出を追加` align on single balanced lines; `設定` & `予算` nav items clean |
| `ko` | `ko_01_home.png`, `ko_02_settings.png` | PASS — Hangul typography clean (`스캔 및 분할`, `지출 추가`, `전체 32개...`), zero clipping |
| `zh-CN` | `zh-CN_01_home.png`, `zh-CN_02_settings.png` | PASS — Simplified Chinese crisp (`扫描与分账`, `记一笔`, `全部 32 种...`), well-proportioned spacing |
| `hi` | `hi_01_home.png`, `hi_02_settings.png` | PASS — Devanagari ligatures and vowel signs render cleanly (`बहीखाता`, `स्कैन और बांटें`, `लोकल प्रोफ़ाइल कॉन्फ़िगर करें`) with generous vertical clearance |
| `id` | `id_01_home.png`, `id_02_settings.png` | PASS — Indonesian strings (`Pindai & Bagi`, `Tambah Pengeluaran`, `Pengaturan`) fit within buttons and nav bar without overflow |
| `tr` | `tr_01_home.png`, `tr_02_settings.png` | PASS — Turkish diacritics (`ÜCRETSİZ`, `Bütçeler`, `Yükselt & Karşılaştır`) crisp with balanced multi-row chip wrapping |
| `ar` (RTL) | `ar_01_home.png`, `ar_02_settings.png` | PASS (RTL Verified) — App bar mirrors badge (`الخطة المجانية`) to start-left and brand/title to end-right; settlement cards mirror action button (`✓ تسوية`) left and amounts/participants right; bottom nav flows RTL (`السجل` -> `مسح` -> `الميزانيات` -> `الإعدادات`); directional arrows, icons, and Settings cards mirror properly with zero clipped Arabic script |

---

## 4. Quality & Release Gate Summary

- **Logcat Crash Gate**: `PASS` — 0 `FATAL EXCEPTION` entries across all button flows and all 13 locales.
- **FOSS Binary Purity**: `PASS` — verified zero Google Play Services, Firebase, or tracker bytecode in FOSS release APK.
- **16 KB Page-Size Alignment**: `PASS` — verified compliant for Android 15+.
- **Conclusion**: SplitLedger passed 100% of static checks, dual-flavor unit tests, real emulator E2E button assertions, and 13-language visual/RTL verification with zero open defects.
