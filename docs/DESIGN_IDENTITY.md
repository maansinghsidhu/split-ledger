# Design Identity — SplitLedger

**Package**: `io.appfactory.splitledger`  
**Slug**: `split-ledger`  
**Tagline**: Snap receipts, tap items to split, track budgets — 100% offline with zero ads or accounts.

---

## 1. Archetype
**Swiss Utility & Receipt-Tape Precision**  
*(Strict 8dp architectural ledger grid, stark warm-ivory thermal receipt paper vs. deep carbon graphite surfaces, one electric cobalt primary accent, hairline rules, and tabular monospace currency alignment — completely distinct from ChromaTrue's 18% middle-grey optical darkroom and LabelRay's botanical apothecary.)*

---

## 2. Brand Mood & Spatial Grammar
SplitLedger feels like an ultra-clean Swiss financial instrument crossed with a freshly printed thermal café receipt:
- **Zero-Clutter Ledger Grid**: Strict `8.dp` spacing rhythm (`4.dp`, `8.dp`, `16.dp`, `24.dp`), sharp `4.dp` / `8.dp` receipt card corners, `1.dp` hairline grid dividers, and perforated/serrated thermal receipt tape edges rendered via Compose `Canvas`.
- **Light Mode ("Thermal Receipt Ivory")**: Warm unbleached thermal receipt paper (`#FAF9F5`) with crisp ledger white entry sheets (`#FFFFFF`), recessed ticket containers (`#F2F0E8`), carbon ink (`#121417`), and hairline slate rules (`#DDD9CE`).
- **Dark Mode ("Graphite Ledger Tape")**: Deep carbon graphite (`#121417`) canvas with elevated ledger slate cards (`#1A1D22`), recessed control trays (`#232730`), warm ivory ink (`#F5F4EE`), and muted ash rules (`#303642`).
- **Semantic Financial Clarity**: Color + directional glyphs (`+` / `→` / `✓` / `!`) ensure balances are unmistakable even without color vision:
  - **Electric Cobalt** (`#0052FF` light / `#6B9EFF` dark): Primary action, active tab, selected diner claim ring, interactive OCR bounding box focus.
  - **Emerald Credit** (`#0E7C5B` light / `#34D399` dark): `"Owed to you"`, `"Settled"`, under-budget pace.
  - **Vermilion Debit** (`#C83226` light / `#F87171` dark): `"You owe"`, over-budget alert, unclaimed remainder warning.
  - **Amber Instrument** (`#B45309` light / `#FBBF24` dark): Pro Vision badge, approaching-budget threshold (`>= 80%`), tax-deductible tag.

---

## 3. Color System (`ui/theme/Color.kt`)
| Token | Light Mode | Dark Mode | Role |
| :--- | :--- | :--- | :--- |
| `background` | `#FAF9F5` | `#121417` | Thermal receipt ivory / deep graphite canvas |
| `surface` | `#FAF9F5` | `#121417` | Main ledger background |
| `surfaceContainerLow` | `#FFFFFF` | `#1A1D22` | Serrated receipt cards & settlement rows |
| `surfaceContainer` | `#F2F0E8` | `#21252D` | Filter strips, tax/tip calculator drawers |
| `surfaceContainerHigh` | `#E7E4DA` | `#2B303A` | Pressed chips, keypad trays, widget tiles |
| `primary` | `#0052FF` | `#6B9EFF` | Single electric cobalt primary accent |
| `onPrimary` | `#FFFFFF` | `#001C55` | High-contrast label on primary |
| `primaryContainer` | `#DCE6FF` | `#00328F` | Selected split mode & claimed item highlight |
| `onPrimaryContainer` | `#001B5C` | `#DCE6FF` | Text on primary container |
| `secondary` | `#0E7C5B` | `#34D399` | Credit / settled / healthy budget semantic accent |
| `secondaryContainer` | `#D1FAE5` | `#064E3B` | Settled transfer & positive balance pill |
| `tertiary` | `#B45309` | `#FBBF24` | Pro Vision / tax-deductible / warning accent |
| `tertiaryContainer` | `#FEF3C7` | `#5C3400` | Pro preview tag & warning strip |
| `error` | `#C83226` | `#F87171` | Debt owed / over-budget / validation alert |
| `outline` | `#8F95A0` | `#6E7684` | Input borders & focused rule |
| `outlineVariant` | `#DDD9CE` | `#2F3541` | 1dp Swiss ledger grid hairlines |
| `onSurface` | `#121417` | `#F5F4EE` | >= 14:1 crisp ledger ink |
| `onSurfaceVariant` | `#4E5560` | `#AEB6C2` | >= 5.2:1 timestamps, categories, metadata |

### Material You Dynamic Color Strategy
- **Default**: `false` — ships with SplitLedger's Swiss Utility thermal-ivory & electric-cobalt palette so screenshots and the receipt-tape aesthetic are immediately recognizable.
- **Opt-In Toggle**: `"Material You Dynamic Palette"` in Settings lets users switch to Android 12+ wallpaper-derived chrome at any time.

---

## 4. Typography Pairing (`res/font/` + `ui/theme/Type.kt`)
- **UI, Headers & Ledger Labels**: **IBM Plex Sans** (`ibm_plex_sans_regular.ttf`, `ibm_plex_sans_medium.ttf`, `ibm_plex_sans_semibold.ttf`, `ibm_plex_sans_bold.ttf`) — engineered for crisp Swiss modernist tabular grids, legible down to compact line-item labels and generous at 1.5x font scale.
- **Currency, Tax/Tip, Quantities & Percentages**: **JetBrains Mono** (`jetbrains_mono_regular.ttf`, `jetbrains_mono_medium.ttf`) with `fontFeatureSettings = "tnum"` enforced across every price, total, balance delta, tax rate, conversion rate, and budget meter so decimal points stack in razor-straight vertical columns like a mechanical receipt tape.

---

## 5. Layout Architecture & Adaptive Surfaces
App launches **directly onto the Ledger workspace** — **zero login wall**, **zero multi-page onboarding carousel**, **zero ads**, **zero daily expense caps**.

1. **Ledger (Home Tab — Instant Offline Utility)**:
   - Top Swiss ledger header with active Trip/Group selector pill (plus `"All Personal & Group"` filter), net position summary strip (`Owed to you` / `You owe` / `Net`), and quick actions: `+ Add Expense` and `Scan Receipt`.
   - Smart **Minimum-Transfer Debt Simplification** drawer right above the tape: shows exact simplified transfers (`"Maya → You  $24.50"`) with 1-tap `Settle` confirmation stamp.
   - Chronological Receipt Tape feed with serrated receipt card headers, category chips, split-mode tags (`Equal`, `Itemized`, `%`, `Shares`, `Unequal`), optional attached receipt thumbnail badge, and `Export PNG / MD / CSV`.
   - Compact/Expanded Adaptive Layout (`WindowWidthSizeClass`): on Medium/Expanded widths (tablets/landscape), shows Group Summary + Settlements in the left rail and the Expense Tape / Detail Inspector in the right pane.
2. **Split & Scan Lab (Receipt Scanner & Interactive Splitter Tab)**:
   - Live CameraX viewfinder (with graceful offline fallback when camera permission is denied or on headless/emulator devices) + **Demo / Sample Receipt Bench** (4 realistic thermal receipts: *Bistro Ramen*, *Trader Joe's Grocery*, *Zurich Alpine Café CHF*, *Hardware & Office Tax*) + Gallery / Android Share Sheet (`ACTION_SEND`) image/PDF receiver.
   - **Free Tier Split Studio**: Enter or edit line items manually or split any amount by `Equal`, `Unequal`, `Percentage`, or `Shares` + **Proportional Tax, Service Charge & Tip Calculator** using **Largest Remainder (Hamilton) rounding** with exact penny reconciliation (`Sum of shares == Grand Total`).
   - **Pro Tier Visual AI Studio**:
     - **1-Tap Itemized Receipt OCR**: Extracts merchant, date, currency, line items, quantities, prices, tax, service charge, and tip (`foss`: pure open-source pixel row/column box detector + structured parser; `play`: bundled Google ML Kit Text Recognition v2).
     - **Interactive "Tap-to-Claim" Visual Receipt Overlay**: Displays the receipt image with clickable OCR bounding boxes directly over every dish/item; tap a diner chip (`Alex`, `Maya`, `Sam`, `You`) and tap boxes on the receipt to claim/share items with live proportional tax & tip recalculation!
     - **Export Shareable PNG Split Card**: Generates a high-DPI thermal-receipt summary PNG card + Markdown/CSV share sheet.
3. **Budgets & Travel Vault (Tab 3)**:
   - **Monthly Category Budget Bars**: Horizontal segmented Swiss progress bars per category (`Dining`, `Groceries`, `Transit`, `Travel`, `Home`, `Tax Deductible`) with tabular remaining/spent readouts and `80%` / `100%` alerts.
   - **Pro Semantic Categorization & Merchant Normalization**: Auto-normalizes messy POS strings (`"TRADER JOE'S #104"` -> `"Trader Joe's"`, `"SBUX 04821"` -> `"Starbucks"`) and flags tax-deductible receipts.
   - **Pro Batch Travel & Tax Folder Scanner + Offline Currency Table**: Scan/import multiple travel receipts in a batch queue, apply **30+ offline exchange rates** (editable locally), and export a consolidated **Tax/Travel PDF + CSV Bundle**.
4. **Settings & Account (Tab 4)**:
   - **Free <-> Pro Preview Switcher** (`BuildConfig.BILLING_ENABLED = false`): Instant 1-tap toggle between `AppTier.FREE` and `AppTier.PRO` + transparent feature comparison sheet.
   - **Optional Account & Sync Card**:
     - `play`: Real Android Credential Manager (`androidx.credentials` + `googleid`) when `BuildConfig.GOOGLE_WEB_CLIENT_ID` is configured, plus seamless **Local Google Sign-In Preview** when `GOOGLE_WEB_CLIENT_ID` is empty — shows Sign-In, Signed-In Avatar & Last Sync timestamp, `Sync Snapshot Now`, and Sign-Out.
     - `foss`: Clean zero-GMS **Offline FOSS Mode** with optional local profile display name & local JSON snapshot export/restore (zero Play Services blobs, zero `INTERNET` permission).
   - Default currency, Material You palette toggle, full JSON backup export & validated restore.

---

## 6. Signature Micro-Interactions & Tactile Haptics
1. **Interactive Tap-to-Claim Visual Receipt Overlay (`Canvas` + Gesture Overlay)**:
   - Thermal receipt card with custom `Canvas` serrated edge teeth (`8.dp` triangles), semi-transparent cobalt/emerald claim highlight rectangles aligned to normalized OCR bounding boxes `[0..1]`, multi-diner color dots when a dish is split 2- or 3-ways, and crisp `animateDpAsState` / `animateColorAsState` selection snaps.
2. **Tactile Claim & Settle Haptics**:
   - `HapticFeedbackType.TextHandleMove` crisp micro-tick when claiming/unclaiming a receipt line item, cycling diners, or switching split modes.
   - `HapticFeedbackType.LongPress` mechanical stamp pulse when stamping a settlement `"Settled"`, finishing a 1-tap OCR scan, or exporting a PNG receipt card.
3. **Animated Tabular Total Roll (`AnimatedContent`)**:
   - Per-person totals and remaining unassigned pennies animate smoothly while `tnum` monospace digits hold exact column alignment.

---

## 7. Native Android Superpowers
1. **Android Share Sheet Target (`ACTION_SEND` for `image/*` & `application/pdf`)**: Share any receipt photo, WhatsApp dinner bill screenshot, or PDF receipt directly into SplitLedger's receipt splitter.
2. **Resizable Jetpack Glance Home Screen Widget (`SplitLedgerWidget`)**: Displays current active group net balance + monthly budget pace + unsettled transfer count + 1-tap `"Scan Receipt"` and `"+ Expense"` launch buttons.
3. **Static App Shortcuts (`shortcuts.xml`)**: `"Scan Receipt"`, `"Add Expense"`, `"Settle Balances"`.

---

## 8. Non-Negotiable UX & Accessibility Guarantees
- **Edge-to-Edge**: `enableEdgeToEdge()`, explicit `WindowInsets` (`statusBarsPadding`, `navigationBarsPadding`, `imePadding`, `safeDrawing`).
- **Instant Value**: Zero login wall; ships with a rich empty state (`"No expenses yet — Log a bill or try a sample receipt"`) plus a 1-tap `"Load Sample Trip"` helper if the user wants to explore settlements immediately.
- **Accessibility**: Minimum `48.dp` touch targets on all buttons, checkboxes, diner pills, and OCR tap targets; `contentDescription` on every icon and canvas overlay; `>= 4.5:1` text contrast; verified at `1.5x` font scaling without text clipping.
- **Predictive Back**: Clean `NavHost` + `BackHandler` stack across all sheets and screens.
