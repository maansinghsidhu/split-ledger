# SplitLedger — Complete Button, Feature & Screen Audit Matrix

**App**: SplitLedger (`io.appfactory.splitledger` / `com.splitledger`)
**Flavors**: `foss` (100% offline, zero GMS) & `play` (optional Google Credential Manager + Firebase Auth/Firestore + ML Kit OCR)
**Audit Date**: 2026-12-05

---

## 1. Top-Level Navigation & Native Android Superpowers

| Surface | Control / Entry Point | Expected Real Function | Code Status |
|---|---|---|---|
| Bottom Bar / Nav Rail (`AppRoot.kt`) | `Ledger` tab | Switch to `LedgerScreen` preserving tab state | ✅ Wired & functional |
| Bottom Bar / Nav Rail (`AppRoot.kt`) | `Scan` tab | Switch to `SplitScanScreen` preserving tab state | ✅ Wired & functional |
| Bottom Bar / Nav Rail (`AppRoot.kt`) | `Budgets` tab | Switch to `BudgetsVaultScreen` preserving tab state | ✅ Wired & functional |
| Bottom Bar / Nav Rail (`AppRoot.kt`) | `Settings` tab | Switch to `SettingsScreen` preserving tab state | ✅ Wired & functional |
| Glance Widget (`SplitLedgerWidget.kt`) | `Scan Receipt` button | Launch `MainActivity` (`MODE_SCAN_RECEIPT`) directly to Scan tab | ✅ Wired & functional |
| Glance Widget (`SplitLedgerWidget.kt`) | `+ Expense` button | Launch `MainActivity` (`MODE_ADD_EXPENSE`) & open `AddExpenseBottomSheet` | ✅ Wired & functional |
| App Shortcuts (`shortcuts.xml`) | `Scan Receipt` / `Add Expense` / `Settle Up` | Launch `MainActivity` into Scan, Add Expense modal, or Ledger | ✅ Wired & functional |
| Share Sheet (`AndroidManifest.xml`) | Receive `image/*` or `application/pdf` (`ACTION_SEND`) | Copy shared file safely (<=25 MB) to cache & open Scan tab | ✅ Wired & functional |

---

## 2. Ledger Screen (`LedgerScreen.kt`)

| Control / Element | Expected Real Function | Code Status |
|---|---|---|
| Group `FilterChip` (`<Group> (<Currency>)`) | Switch active ledger space to selected group & recompute balances | ✅ Wired & functional |
| `Personal Only` `FilterChip` | Switch view to personal-only expenses (`groupId == null`) | ✅ Wired & functional |
| `New Group` `OutlinedButton` | Open `CreateGroupDialog` | ✅ Wired & functional |
| `CreateGroupDialog` → `Create` / `Cancel` | Validate non-blank name & 3-letter ISO currency, create Room group + members | ✅ Wired & functional |
| `Diner` `OutlinedButton` | Open `AddMemberDialog` for active group | ✅ Wired & functional |
| `AddMemberDialog` → `Add` / `Cancel` | Validate non-blank diner name (fixed: now shows inline error if blank) & insert member | ✅ Fixed & functional |
| `Scan & Split` `Button` | Navigate to `SplitScanScreen` | ✅ Wired & functional |
| `Add Expense` `OutlinedButton` | Open `AddExpenseBottomSheet` | ✅ Wired & functional |
| `OptionalSyncBanner` → `Backup` / `Sync` | Navigate to `SettingsScreen` (FOSS) or `AuthScreen` (Play) | ✅ Wired & functional |
| `OptionalSyncBanner` → `Close` (`X`) | Persist `syncBannerDismissed = true` in DataStore & hide banner | ✅ Wired & functional |
| `SettlementsSection` → `CSV` `TextButton` | Export visible ledger expenses to `.csv` & launch Android share sheet | ✅ Wired & functional |
| `SettlementsSection` → `Settle` `OutlinedButton` | Record settlement transfer in Room, update net balance & simplified debts | ✅ Wired & functional |
| `SearchFilterRow` `OutlinedTextField` | Filter visible expenses live by title, merchant, or category | ✅ Wired & functional |
| `EmptySearchResultsCard` → `Clear Search Filter` | Reset search query to `""` | ✅ Wired & functional |
| `EmptyLedgerCard` → `+ First Expense` | Open `AddExpenseBottomSheet` | ✅ Wired & functional |
| `EmptyLedgerCard` → `Scan Receipt` | Navigate to `SplitScanScreen` | ✅ Wired & functional |
| `EmptyLedgerCard` → `Load Sample Tokyo Trip Ledger` | Seed 4-diner Tokyo trip with itemized ramen & JR East JPY expenses | ✅ Wired & functional |
| `ExpenseTapeItemCard` → `PNG Card` | Render 1080px Swiss thermal receipt PNG & launch share sheet | ✅ Wired & functional |
| `ExpenseTapeItemCard` → `MD` | Format Markdown receipt breakdown & launch text share sheet | ✅ Wired & functional |
| `ExpenseTapeItemCard` → `Delete` icon + Snackbar `Undo` | Delete expense from Room & restore via Snackbar `Undo` action | ✅ Wired & functional |

---

## 3. Add Expense Bottom Sheet (`AddExpenseSheet.kt`)

| Control / Element | Expected Real Function | Code Status |
|---|---|---|
| `Title or Merchant` input | Enter merchant; auto-classifies category & tax-deductibility after >=3 chars | ✅ Wired & functional |
| `Subtotal` input + `Currency (tap)` selector | Enter subtotal; tap selector to cycle `USD/EUR/GBP/JPY/CHF/CAD/AUD/INR` | ✅ Wired & functional |
| `Tax` / `Service` / `Tip` inputs | Edit extras & recompute exact `Total (Exact)` live | ✅ Wired & functional |
| `Apply Defaults (X% tax · Y% tip)` `FilterChip` | Compute tax & tip from Settings defaults & populate fields | ✅ Wired & functional |
| Category `FilterChip`s (10 categories) | Select `ExpenseCategory` | ✅ Wired & functional |
| Scope `FilterChip`s (`Group` vs `Personal Only`) | Toggle group split vs personal expense | ✅ Wired & functional |
| `Mark as Tax-Deductible / Reimbursable` checkbox row | Toggle tax-deductible flag for Tax Vault | ✅ Wired & functional |
| `Paid By` `FilterChip`s | Select paying member | ✅ Wired & functional |
| `Split Method` `FilterChip`s (`Equal`, `Exact`, `Percent`, `Shares`) | Switch split algorithm & prefill Largest-Remainder defaults | ✅ Wired & functional |
| Participant checkbox rows + custom value inputs | Include/exclude members & edit exact/percent/weight shares | ✅ Wired & functional |
| `Attach Receipt / PDF (Free)` + `Remove` | Launch document picker, decode image/PDF into app cache, or clear attachment | ✅ Wired & functional |
| `Save Expense` `Button` | Validate non-negative amounts, positive total & share sum; save to Room | ✅ Wired & functional |

---

## 4. Scan & Tap-to-Claim Screen (`SplitScanScreen.kt`)

| Control / Element | Expected Real Function | Code Status |
|---|---|---|
| `ReceiptCameraCaptureCard` → `Enable Camera` / `Snap Receipt` | Request `CAMERA` permission or capture photo via CameraX | ✅ Wired & functional |
| `ReceiptCameraCaptureCard` → `Demo Receipt Bench` (fallback) | Load Bistro Ramen sample receipt when camera unavailable | ✅ Wired & functional |
| `ReceiptCameraCaptureCard` → `Gallery / PDF` / `Pick receipt photo` | Open `OpenDocument` picker for `image/*` or `application/pdf` | ✅ Wired & functional |
| Demo Receipt Bench `FilterChip`s (4 receipts) | Render receipt bitmap (`Bistro Ramen`, `Trader Joe's`, `Cafe Odeon`, `Staples`) & run OCR in Pro | ✅ Wired & functional |
| `1-Tap Extract Line Items (OCR)` `Button` (Pro) | Run flavor OCR engine (`FossReceiptOcrEngine` / `PlayReceiptOcrEngine`) & parse line items | ✅ Wired & functional |
| `Explore Pro Vision Plans` `OutlinedButton` (Free) | Open `SubscriptionScreen` | ✅ Wired & functional |
| `Visual Receipt Overlay` / `Line List (N)` `FilterChip`s (Pro) | Switch between interactive receipt bounding-box overlay and line list | ✅ Wired & functional |
| `TapToClaimVisualReceiptOverlay` → Diner chips & receipt boxes | Switch active claimant & toggle dish claims directly on receipt bitmap | ✅ Wired & functional |
| `DinerSelectorBar` + `ClaimableReceiptItemRow` + `Remove` icon | Select diner, toggle claim on row, or delete line item | ✅ Wired & functional |
| `ManualAddItemCard` → `Dish / Item`, price, `+` `Button` | Validate non-blank name & positive price, add claimed item & clear inputs | ✅ Wired & functional |
| `ReceiptExtrasEditorCard` → Title, Tax, Service, Tip inputs | Update merchant title & extras; reject negative fees | ✅ Wired & functional |
| Tip % chips (`15%..22%`) + `By Claim` / `Equal` chips | Compute tip from items subtotal or switch itemized vs equal split | ✅ Wired & functional |
| `Split Unclaimed` `OutlinedButton` | Assign all unclaimed items evenly across all group diners | ✅ Wired & functional |
| `Save to <Group>` `Button` | Validate items & zero unclaimed items (in itemized mode), save to Room & return to Ledger | ✅ Wired & functional |
| `Export PNG receipt card` `OutlinedButton` | Render PNG split card & share (emits localized message if draft empty) | ✅ Wired & functional |
| `Share Markdown split` `OutlinedButton` | Share Markdown breakdown (fixed: emits localized message instead of silent no-op if draft empty) | ✅ Fixed & functional |
| `Clear Scan Draft` `TextButton` | Reset current receipt draft & clear persisted `SavedStateHandle` draft | ✅ Wired & functional |

---

## 5. Budgets & Vault Screen (`BudgetsVaultScreen.kt`)

| Control / Element | Expected Real Function | Code Status |
|---|---|---|
| `BudgetBarCard` (per category) | Open `EditBudgetLimitDialog` (`Save` / `Cancel`), validate >= 0 & save to Room | ✅ Wired & functional |
| `TaxTravelBatchCard` → `Unlock Batch & PDF` (Free) | Open `SubscriptionScreen` | ✅ Wired & functional |
| `TaxTravelBatchCard` → `Batch Import` (Pro) | Open `OpenMultipleDocuments` picker (up to 10 receipts), OCR & save to Tax Vault | ✅ Wired & functional |
| `TaxTravelBatchCard` → `Batch Demo` (Pro) | Scan Cafe Odeon + Staples Business demos into Tax Vault | ✅ Wired & functional |
| `TaxTravelBatchCard` → `Tax PDF` (Pro) | Generate multi-page `PdfDocument` tax bundle & open share sheet | ✅ Wired & functional |
| `TaxTravelBatchCard` → `Tax CSV` (Pro) | Generate tax-only CSV & open share sheet | ✅ Wired & functional |
| `OfflineCurrencyConverterCard` → `From` / `To` buttons | Open searchable `CurrencyPickerDialog` (32 currencies) | ✅ Wired & functional |
| `OfflineCurrencyConverterCard` → `Swap currencies` icon | Swap `converterFrom` & `converterTo` codes & recalculate live | ✅ Wired & functional |
| `OfflineCurrencyConverterCard` → `Amount` input | Sanitize negative signs & convert live using custom/reference rates | ✅ Wired & functional |
| `CurrencyRateListRow` (32 currencies) | Open `EditCurrencyRateDialog` (`Save Rate`, `Reset`, `Cancel`) & persist custom rate in Room | ✅ Wired & functional |

---

## 6. Settings, Auth & Subscription Screens (`SettingsScreen.kt`, `AuthScreen.kt`, `SubscriptionScreen.kt`)

| Control / Element | Expected Real Function | Code Status |
|---|---|---|
| `AccountAndSyncCard` → `Configure Local Profile` / `Sign In or Create Account` | Open `CustomPreviewAccountDialog` (FOSS) or navigate to `AuthScreen` (Play) | ✅ Wired & functional (now 100% localized mode title/desc) |
| `AccountAndSyncCard` → `Google` (Play) | Trigger Credential Manager Google Sign-In / local preview fallback | ✅ Wired & functional |
| `AccountAndSyncCard` → `Sync Now` / `Log Out` / `Delete Account & Cloud Data` | Run local/cloud snapshot sync, logout confirmation, or 2-step + reauth account deletion | ✅ Wired & functional |
| `SubscriptionPlanSummaryCard` → `Upgrade & Compare` / `Manage Plan` | Navigate to `SubscriptionScreen` | ✅ Wired & functional |
| `SubscriptionPlanSummaryCard` → `Restore` | Refresh entitlements & show localized active tier status | ✅ Wired & functional |
| `PreferencesCard` → Theme chips (`System`, `Light`, `Dark`) | Persist `AppThemeMode` in DataStore & update `MainActivity` theme live | ✅ Wired & functional |
| `PreferencesCard` → Quick Currency chips + `All 32…` | Set default currency or open `CurrencyPickerDialog` | ✅ Wired & functional |
| `PreferencesCard` → `Tip %` & `Tax %` chips | Persist default tip/tax presets for Add Expense & Scan | ✅ Wired & functional |
| `PreferencesCard` → `Haptic Feedback` / `Material You Dynamic Palette` switches | Persist boolean flags in DataStore & update composition locals live | ✅ Wired & functional |
| `LanguageSectionCard` → `LanguagePickerDialog` (System Default + 13 locales) | Apply per-app locale via `LocaleManager` (API 33+) or `recreate()` (<33) | ✅ Wired & functional |
| `DataAndPrivacyCard` → `Export JSON` / `Restore` / `Export All Expenses (.csv)` | Export full JSON backup, restore <=5 MB JSON backup, or export all CSV | ✅ Wired & functional |
| `DataAndPrivacyCard` → `Clear Temporary Export Cache` | Open confirmation dialog & prune `exports/`, `shared/`, `cam-*` cache files | ✅ Wired & functional |
| `DataAndPrivacyCard` → `Privacy Policy` / `Terms of Service` | Open `PrivacyPolicySheet` / `TermsOfServiceSheet` modal bottom sheets | ✅ Wired & functional |
| `AboutAndGrowthCard` → `GitHub Releases`/`Rate App`, `Share App`, `Feedback`, `Open-Source Licenses` | Launch browser URL, system share sheet, `mailto:` intent, or licenses dialog | ✅ Wired & functional |
| `DeveloperPreviewAccordionCard` → `Preview Mode (Free <-> Pro)` switch | Toggle `AppTier.FREE` ↔ `AppTier.PRO` at runtime in DataStore | ✅ Wired & functional |
| `SubscriptionScreen` → `Back`, `Monthly`/`Yearly`/`Lifetime` cards, CTA, `Restore Purchases`, `Manage Plan`, Legal links | Select plan, toggle Pro Preview (when `BILLING_ENABLED = false`), restore, open Play subscriptions, or open legal sheets | ✅ Wired & functional |
| `AuthScreen` → `Back`, `Continue with Google`, `Sign In`/`Create Account` toggle, `Forgot password?`, `Show/Hide password`, `Save Local Profile`, `Continue Offline` | Validate inputs, sign in/up, reset password, save FOSS local profile, or return offline | ✅ Wired & functional |
