# AxleLog — Deep QA Button, Feature & 13-Language Visual Audit Report

- **Repository**: `maansinghsidhu/axlelog`
- **Branch / PR**: `feat/deep-qa-button-i18n-audit` (PR #3 -> `main`)
- **Audit Scope**: End-to-end interactive button/feature verification (`01`–`42`), dual-flavor static analysis & unit tests, FOSS binary purity check, and 13-locale visual/RTL sweep on KVM Android Emulator (API 33 `google_apis` x86_64).
- **Verified Green CI Run (Code + Maestro + 13-Locale Sweep)**: [`47685862869`](https://github.com/maansinghsidhu/axlelog/actions/runs/47685862869) (`0b3ca6e`)
  - **Stage 1 (`compile-check`)**: `success` (`spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest`)
  - **Stage 2 (`release-and-maestro`)**: `success` (`assembleFossRelease`, `assemblePlayRelease`, `assembleFossDebug`, FOSS DEX purity check, KVM API 33 Maestro E2E `4/4` flows passing with `0` failures in `365.922s`, plus `13`-locale screenshot sweep)

---

## 1. Root-Cause Fixes Shipped in This Audit

### A. CI Emulator & Maestro E2E Reliability
1. **System ANR Dialog Blocking Emulator (`18b1879`)**:
   - **Root cause**: On cold boot of the API 33 `google_apis` emulator with 2 cores / default RAM, `Pixel Launcher isn't responding` appeared on top of the app window, blocking Maestro's accessibility view hierarchy (`"AxleLog" is visible` failed across all 4 flows in run `47673660204`).
   - **Fix**: Allocated `cores: 4` and `ram-size: 3072M` in `.github/workflows/ci.yml`, and updated `.github/scripts/run_maestro.sh` to set `hide_error_dialogs=1`, `anr_show_background=0`, and automatically dismiss any pre-existing system ANR/crash dialog via `uiautomator` before starting Maestro.
2. **Deterministic Screenshot Collection (`eef0218`)**:
   - **Root cause**: Maestro 2.13.0 wrote `takeScreenshot` outputs under its test output directory rather than `maestro-artifacts/buttons/`.
   - **Fix**: Passed `--test-output-dir maestro-artifacts/test-output` in `.github/scripts/run_maestro.sh`, used flat screenshot names in `.maestro/*.yaml`, and collected all `[0-9][0-9]_*.png` screenshots into `maestro-artifacts/buttons/` for `buttons_contact_sheet.png` stitching (`42` screenshots).
3. **Async `StateFlow.stateIn` Test Race (`0b3ca6e`)**:
   - **Root cause**: `AuthSyncAndSubscriptionTest.settingsViewModel_logoutAndDeleteAccount_requiresReauthBeforeDeletingCloudData` asserted `vm.uiState.value` synchronously immediately after `beginDeleteAccount()` while `GarageSettingsViewModel.uiState` combines Room/DataStore flows via `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ...)`.
   - **Fix**: Awaited `withTimeout(5_000L) { vm.uiState.first { ... } }` for `StepOneWarning` and `StepTwoFinalConfirm`, matching the rest of `AuthSyncAndSubscriptionTest.kt`.

### B. Interactive UI, UX, Localization & RTL Fixes
4. **1-Tap Clear Name Button (`eef0218`)**:
   - Added a localized `Clear name` (`vehicle_cd_clear_name`) `Icons.Outlined.Close` trailing icon button to `Display Name *` in `VehicleEditorSheet.kt` across all 13 `values*/strings.xml` locales, eliminating middle-of-text cursor placement when editing vehicle names.
5. **Arabic RTL BiDi Isolation (`6ba0a5f`)**:
   - **Root cause**: In `ar_01_home.png` and `ar_02_guide_lights.png`, mixing LTR tokens (`USD 0.15`, `>115°C / 240°F`, `>=15%`) inside RTL Arabic paragraphs caused Unicode BiDi reordering (`ميل/USD 0.15`, `=<15%`, `(240°F / 115°C<)`).
   - **Fix**: Isolated LTR cost-per-distance (`\u2066$currencyCode .../$unitShort\u2069`) in `ClusterScreen.kt` and replaced/isolated comparison and breadcrumb operators in `values-ar/strings.xml` (`≥15%`, `\u2066>115°C / 240°F\u2069`, `≥25%`, `أكثر من 45 ميل/س`, `\u2066Google Play\u2069 ← الدفعات`).
6. **Service-Wear Gauge Day Suffix, 2-Line Title Wrapping & Japanese Orphan Fix (`6ba0a5f`, `a262f2d`)**:
   - Removed the redundant `d` suffix on day-based gauges in `InstrumentClusterCanvas.kt` (`304` + `days left` instead of `304d` + `days left`).
   - Updated `ServiceWearGaugeArc` rule title to `maxLines = 2, minLines = 2` so long localized titles (`es`, `fr`, `it`, `tr`) display completely without mid-word ellipsis while maintaining uniform card height.
   - Shortened Japanese `rule_title_oil` in `values-ja/strings.xml` to `オイル＆フィルター` so it fits cleanly on one line without an orphaned `ー` character.
7. **Singular Vehicle Count Badge (`6ba0a5f`)**:
   - Added `settings_fleet_badge_one` across all 13 `strings.xml` files and updated `GarageSettingsSections.kt` to show `"1 VEHICLE"` (and localized singular equivalents) instead of `"1 VEHICLES"`.
8. **Maestro Scroll Alignment (`eef0218`, `a262f2d`)**:
   - Updated `.maestro/02_cluster_fuel_service_ocr_flow.yaml` to scroll directly to `"Economy Drop:.*"` in Step 4 and scroll up to `"2019 Outback 2.5i"` in Step 5 so the odometer drum (`66,754` / `66,854`) and action buttons remain visible together.

---

## 2. Maestro End-to-End Button & Feature Coverage (`42/42` Verified)

All 4 Maestro E2E flows passed (`4/4` tests, `0` failures in run `47685862869`), generating 42 verified button/screen captures:

| Flow | Duration | Verified Capabilities & Screenshots |
| :--- | :---: | :--- |
| `01_empty_and_vehicle_flow` | `71.774s` | Empty Cluster landing (`01`), Add Vehicle sheet (`02`), Save custom SUV (`03`), Add second EV (`04`), Garage Fleet list (`05`), Clear-name & Edit vehicle (`06`), Delete confirm & `1 VEHICLE` badge (`07`). |
| `02_cluster_fuel_service_ocr_flow` | `103.749s` | Demo Outback cluster (`08`), Switch to EV `304` `days left` (`09`), Pro preview gate (`10`), Unlock Pro preview (`11`), Predictive telemetry chart & `Economy Drop: -22%` alert (`12`), On-device OCR sheet (`13`), LCD `66745` parse (`14`), Pre-filled Fill-Up (`15`), Stepper `+10`/`-1` & Save `66,754` (`16`), Service `+100` & Save `66,854` (`17`), Edit Fill-Up sheet (`18`). |
| `03_logbook_and_guide_flow` | `87.945s` | Logbook Fill-Ups (`19`), Pro PDF unlock (`20`), Delete Fill-Up dialog (`21`), Services tab & delete (`22`), Intervals tab (`23`), Add Custom Interval (`24`), Resale PDF Android Sharesheet (`25`), VIN empty (`26`), ISO-3779 VIN decode (`27`), Save VIN locally (`28`), Dash Lights (`29`), Warning Light detail sheet (`30`), OBD-II `P0420` search (`31`). |
| `04_settings_preferences_plans_legal_flow` | `102.414s` | Garage & Settings (`32`), SAF JSON export picker (`33`), Plans comparison (`34`), Pro activation (`35`), Terms & Privacy dialogs, 13-language picker (`36`), Manual Paper light theme (`37`), Dynamic Color / Haptics / EUR / L/100km (`38`), Check Due Intervals (`39`), Clear Temporary Cache dialog (`40`), Open-Source Licenses (`41`), Reset to Free Core (`42`). |

---

## 3. 13-Language Emulator Visual Audit (`26/26` Screenshots Inspected)

Every locale was switched via `adb shell cmd locale set-app-locales`, launched to Cluster Home (`_01_home.png`), and opened via manifest shortcut to Warning Lights Field Guide (`_02_guide_lights.png`) with zero fatal exceptions in logcat:

| Locale | Language | Home & Gauges | Field Guide | Visual / BiDi Notes |
| :--- | :--- | :---: | :---: | :--- |
| `en` | English | PASS | PASS | Baseline layout, crisp tabular typography, zero clipping. |
| `es` | Spanish | PASS | PASS | 2-line gauge title wraps cleanly without ellipsis (`Rotación y banda de neumáticos`). |
| `pt-BR` | Portuguese (Brazil) | PASS | PASS | Clean KPI labels, buttons, and severity chips. |
| `fr` | French | PASS | PASS | Full gauge titles visible (`Permutation et usure des pneus`). |
| `de` | German | PASS | PASS | Clean compound labels and wrapped severity chips. |
| `it` | Italian | PASS | PASS | Full gauge titles visible (`Inversione e battistrada pneumatici`). |
| `ja` | Japanese | PASS | PASS | `オイル＆フィルター` fits cleanly on 1 line with zero orphaned characters. |
| `ko` | Korean | PASS | PASS | Crisp Hangul layout, zero clipping or overlap. |
| `zh-CN` | Simplified Chinese | PASS | PASS | Clean compact CJK chips and gauge dials. |
| `hi` | Hindi | PASS | PASS | Devanagari script renders cleanly with proper line spacing. |
| `id` | Indonesian | PASS | PASS | Clean button sizing and card alignment. |
| `tr` | Turkish | PASS | PASS | Full 2-line gauge title (`Lastik Rotasyonu ve Diş Derinliği`), clean severity chips. |
| `ar` | Arabic (RTL) | PASS | PASS | Full RTL mirroring; BiDi-isolated `USD 0.15/ميل`, `≥15%`, and `(>115°C / 240°F)`. |
