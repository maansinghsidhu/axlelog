# AxleLog — Complete Button, Feature & Screen Audit Matrix

**App**: AxleLog (`io.appfactory.axlelog` FOSS / `com.axlelog` Play)  
**Audit Date**: 2026-12-06  
**Scope**: 100% of screens, navigation tabs, sheets, dialogs, buttons, chips, toggles, and Android system integrations.

---

## 1. Global Navigation & Chrome (`AppRoot.kt`, `AxleDestination.kt`)

| Screen / Component | Interactive Control | Expected Real Function | Code Status |
|---|---|---|---|
| Top App Bar | `PRO` Badge | Visible when `tier == AppTier.PRO` across Cluster/Logbook/Guide/Garage | Verified |
| Bottom Navigation Bar / Rail | `Cluster` Tab | Switches root body to `ClusterScreen` | Verified |
| Bottom Navigation Bar / Rail | `Logbook` Tab | Switches root body to `LogbookScreen` | Verified |
| Bottom Navigation Bar / Rail | `Guide` Tab | Switches root body to `FieldGuideScreen` | Verified |
| Bottom Navigation Bar / Rail | `Garage` Tab | Switches root body to `GarageSettingsScreen` | Verified |

---

## 2. Cluster Dashboard (`ClusterScreen.kt`)

| Section / State | Interactive Control | Expected Real Function | Code Status |
|---|---|---|---|
| Empty Garage Landing | `Add Your First Vehicle` Button | Opens `VehicleEditorSheet(null)` to create first vehicle | Verified |
| Empty Garage Landing | `Load Demo Garage (Outback + EV)` Button | Seeds 2 vehicles (`2019 Outback 2.5i`, `2023 Ioniq 5 SEL`), 9 fuel logs, 4 service logs, interval rules; switches to dashboard | Verified (Snackbar localized via `UiText`) |
| Vehicle Switcher Bar | Vehicle `FilterChip`s | Calls `selectVehicle(id)`, persists active vehicle ID, updates odometer/gauges/telemetry | Verified |
| Vehicle Switcher Bar | `+ Vehicle` OutlinedButton | Opens `VehicleEditorSheet(null)` to add another vehicle | Verified |
| Hero Cluster Card | `+ Fill-Up` Button | Opens `FuelEntrySheet(null)` pre-populated with active vehicle & odometer | Verified |
| Hero Cluster Card | `Scan odometer or pump` Camera Button | If FREE: opens `ProPreviewSheet`; if PRO: opens `OcrScannerSheet` | Verified |
| Hero Cluster Card | `+ Service` Button | Opens `ServiceEntrySheet(null)` pre-populated with active vehicle & odometer | Verified |
| Service-Wear Gauges (`LazyRow`) | Wear Gauge Card (`ServiceWearGaugeArc`) | Opens `ServiceEntrySheet(null)` to log maintenance | Verified (Default rule titles & countdowns localized) |
| Predictive Telemetry Card | `Preview Predictive & Anomaly Pro` Button (FREE) | Opens `ProPreviewSheet` for Predictive Service & Anomaly Radar | Verified |
| Recent Entries | Fuel / Service `ActivityTile`s | Opens `FuelEntrySheet(existing)` or `ServiceEntrySheet(existing)` in Edit mode | Verified |

---

## 3. Logbook Screen (`LogbookScreen.kt`)

| Section / Tab | Interactive Control | Expected Real Function | Code Status |
|---|---|---|---|
| Logbook Header | `PDF (Pro)` / `Resale PDF` Button | If FREE: opens `ProPreviewSheet`; if PRO: generates multi-page PDF dossier via `ResaleDossierPdfExporter` & launches share intent (or snackbar fallback) | Verified |
| Segmented Selector | `Fill-Ups` / `Services` / `Intervals` Tabs | Switches `selectedLogbookTab` and persists via `SavedStateHandle` | Verified |
| Fill-Ups Tab | `+ Log Fill-Up` Button | Opens `FuelEntrySheet(null)` | Verified |
| Fill-Ups Tab | Fuel Ledger Card (`FuelLedgerCard`) | Opens `FuelEntrySheet(existing)` in Edit mode | Verified |
| Fill-Ups Tab | Delete Fuel IconButton | Opens `DeleteLogConfirmDialog`; `Delete` removes log & recalculates vehicle odometer; `Cancel` dismisses | Verified |
| Services Tab | `+ Log Service` Button | Opens `ServiceEntrySheet(null)` | Verified |
| Services Tab | Service Ledger Card | Opens `ServiceEntrySheet(existing)` in Edit mode | Verified |
| Services Tab | Delete Service IconButton | Opens `DeleteLogConfirmDialog`; `Delete` removes service & recalculates odometer; `Cancel` dismisses | Verified |
| Intervals Tab | `+ Add Custom Interval` OutlinedButton | Opens `IntervalRuleEditorSheet(null)` | Verified |
| Intervals Tab | Interval Rule Card | Opens `IntervalRuleEditorSheet(existing)` in Edit mode (localized default rule title) | Verified (Fixed edit title localization) |

---

## 4. Offline Field Guide (`FieldGuideScreen.kt`)

| Section / Tab | Interactive Control | Expected Real Function | Code Status |
|---|---|---|---|
| Segmented Selector | `VIN Decoder` / `Dash Lights` / `OBD-II Codes` Tabs | Switches `activeTab` and persists via `SavedStateHandle` | Verified |
| VIN Decoder Pane | VIN `OutlinedTextField` | Normalizes to 17 uppercase chars and decodes ISO-3779 WMI, region, year, check digit | Verified (All errors, countries, placeholders localized) |
| VIN Decoder Pane | Sample VIN Buttons (`2019 Subaru Outback`, `2023 Hyundai Ioniq 5`, `2022 Ford F-150`) | Populates VIN input and decodes immediately | Verified |
| VIN Decoder Pane | `Save VIN to <vehicle>` Button | Saves decoded VIN, make, and modelYear to active vehicle locally; shows localized Snackbar | Verified |
| Dash Lights Pane | Search `OutlinedTextField` | Filters 14 dashboard warning lights across both English and localized names/meanings/causes | Fixed (`filterLightsLocalized`) |
| Dash Lights Pane | Severity `FilterChip`s (`All`, `PULL OVER NOW`, `SERVICE SOON`, `ADVISORY`) | Filters warning lights by severity | Verified |
| Dash Lights Pane | Warning Light Card | Opens `WarningLightDetailSheet` | Verified |
| Warning Light Detail Sheet | `Got It` Button | Dismisses `WarningLightDetailSheet` | Verified |
| OBD-II Codes Pane | Search `OutlinedTextField` | Filters 20+ OBD-II P/C/U codes across code, English, and localized title/system/symptoms | Fixed (`filterObdCodesLocalized`) |
| OBD-II Codes Pane | Severity `FilterChip`s | Filters OBD-II codes by severity | Verified |

---

## 5. Garage & Settings (`GarageSettingsScreen.kt`, `GarageSettingsSections.kt`, `AccountAndLegalDialogs.kt`)

| Section / Card | Interactive Control | Expected Real Function | Code Status |
|---|---|---|---|
| Offline Privacy Card (FOSS) | `Export Local JSON Backup` Button | Launches SAF `CreateDocument` to export full JSON backup | Verified |
| Account & Cloud Backup Card (Play) | `Sign In / Create Account`, `Sync Now`, `Log Out`, `Delete Account`, Web Portals | Opens `AuthScreen`, triggers tenant-isolated Firestore sync, confirms logout, 2-step + reauth account deletion | Verified (`findActivity()` fix applied) |
| Subscription & Plan Card | `View Plans & Compare Free vs Pro` / `Manage Plan & Benefits` Button | Opens `SubscriptionScreen` | Verified |
| Garage Fleet Card | Edit Vehicle IconButton | Opens `VehicleEditorSheet(v)` | Verified |
| Garage Fleet Card | Delete Vehicle IconButton | Opens `DeleteVehicleConfirmDialog`; `Delete Vehicle` deletes vehicle & updates active vehicle | Verified |
| Garage Fleet Card | `+ Add Vehicle` OutlinedButton | Opens `VehicleEditorSheet(null)` | Verified |
| Language Card | `App Language` Card | Opens `LanguagePickerDialog` (System Default + 13 locales); selecting a locale updates `LocaleManager` / recreates activity | Verified (Added RTL-mirrored trailing arrow) |
| Language Picker Dialog | Radio rows + `Cancel` | Switches app locale immediately or cancels | Verified |
| App Preferences Card | Theme Segmented Selector (`System`, `Carbon Dark`, `Manual Paper`) | Switches & persists `ThemePreference` and updates `enableEdgeToEdge` bar styles | Verified |
| App Preferences Card | `Material You Dynamic Color` Switch | Toggles & persists dynamic color | Verified |
| App Preferences Card | `Mechanical Tick Haptics` Switch | Toggles & persists tactile haptic feedback | Verified |
| App Preferences Card | Currency `FilterChip`s (`USD`, `EUR`, `GBP`, `CAD`, `AUD`) | Updates & persists currency code across UI & PDF | Verified |
| App Preferences Card | Efficiency Unit Override `FilterChip`s (`Auto` + 7 units) | Updates & persists preferred economy display unit | Verified |
| Service Reminders Card | `Offline Maintenance Alerts` Switch | Requests `POST_NOTIFICATIONS` on API 33+ if needed, schedules daily `AlarmManager` check, evaluates now | Verified |
| Service Reminders Card | `Check Due Intervals Now` OutlinedButton | Evaluates all vehicle intervals immediately & posts local notification/Snackbar | Verified |
| Data & Privacy Card | `Import Fuelio / Car Report / LubeLogger CSV` Button | Launches SAF `GetContent` and imports CSV logs into active vehicle | Verified |
| Data & Privacy Card | `Fuel CSV`, `Service CSV`, `JSON Backup` Buttons | Launch SAF `CreateDocument` and write UTF-8 CSV/JSON | Verified (2-line safe button text) |
| Data & Privacy Card | `Restore JSON` Button | Launches SAF `OpenDocument` and restores full JSON backup | Verified (2-line safe button text) |
| Data & Privacy Card | `Resale Dossier PDF (Pro)` / `Export Vehicle Resale Dossier (PDF)` Button | FREE opens `ProPreviewSheet`; PRO exports PDF dossier | Verified |
| Data & Privacy Card | `Clear Temporary Cache` Button | Opens `ClearCacheConfirmDialog` showing cache size; confirms deletion of `exports/` and `camera_captures/` | Verified |
| Data & Privacy Card | `Privacy Policy` / `Terms of Service` TextButtons | Open `LegalInfoDialog` with `Close` button | Verified |
| About & Growth Card | `Rate App`, `Share`, `Send Feedback`, `Open-Source Licenses` | Opens store/GitHub URL, system Share sheet, `mailto:` chooser (with Snackbar fallbacks), and `LegalInfoDialog` | Verified (2-line safe button text) |
| Developer & Tier Preview Card | Expandable Header | Expands/collapses runtime tier switcher (`Free Core` / `Pro Preview`) | Verified |
| Developer & Tier Preview Card | `Free Core` / `Pro Preview` Segmented Selector | Toggles `EntitlementRepository` between Free Core and Pro Preview at runtime | Verified |

---

## 6. Modal Editors, OCR, Plans & Auth

| Modal / Screen | Interactive Control | Expected Real Function | Code Status |
|---|---|---|---|
| `FuelEntrySheet` | Close (`X`), `Scan Odometer / Pump`, `-100/-10/-1/-/+1/+10/+100` steppers, Volume/Cost inputs, VolumeUnit chips (`L`, `gal`, `UK gal`, `kWh`), `Full Tank` & `Missed Previous` switches, Grade/Notes, `Save Fill-Up` / `Update Fill-Up` | Validates finite bounds, computes live trip delta & economy preview, saves/updates Room `FuelLog`, recalculates vehicle odometer, refreshes Glance widget | Verified |
| `ServiceEntrySheet` | Close (`X`), ServiceType chips (`OIL`, `TIRE`, `BRAKE`, `BATT`, `INSP`, `FILT`, `FLUID`, `REPR`, `MISC`), Title, Odometer steppers, Cost, Next Due Odometer, Notes, `Save Service` / `Update Service` | Auto-fills title & next-due odometer from matching interval rule, validates, saves/updates Room `ServiceLog` | Verified |
| `VehicleEditorSheet` | Close (`X`), Name, VehicleType chips (8), FuelType chips (7), OdometerUnit selector (`km`/`mi`), Current Odometer, Year/Make/Model, VIN, Notes, `Save Vehicle` / `Update Vehicle` | Validates bounds, creates/updates Room `Vehicle` + default interval rules, sets active vehicle | Verified |
| `IntervalRuleEditorSheet` | Close (`X`), ServiceType chips (9), Title, Every Distance, Every Months, `Active Interval Tracking` Switch, `Save Interval Rule` | Validates positive distance or months, saves/updates Room `ServiceIntervalRule` | Verified (Edit title localized) |
| `OcrScannerSheet` | Close (`X`), `Enable Camera` / `Snap & Parse Odometer`, `Pick Photo` / Gallery icon, 3 Demo LCD Bench buttons (`Amber Instrument Odometer`, `Gas Pump LCD (US Gal)`, `EV Fast Charger Screen`), `Apply Extracted Fields` | Captures/loads/renders bitmap, runs on-device OCR (`LocalContrastDigitRecognizer` in FOSS / ML Kit in Play), displays parsed values, pre-fills `FuelEntrySheet` | Verified |
| `ProPreviewSheet` | `Activate Pro Preview (Free Local Eval)`, `Compare Free vs Pro Plans`, `Keep Using Free Core` | Enables Pro Preview or navigates to `SubscriptionScreen` or dismisses | Verified |
| `SubscriptionScreen` | TopBar Back, 3 `PlanOptionCard`s (`Monthly Pass`, `Annual Garage`, `Lifetime Driver`), `Try Pro Preview` / `Upgrade`, `Restore Purchases` & `Manage on Google Play` (Play), `Terms of Service`, `Privacy Policy` | Selects plan, activates Pro Preview, checks entitlements, opens legal dialogs | Verified (Fixed narrow `Free`/`Pro` column widths) |
| `AuthScreen` (Play) | TopBar Back, `Continue with Google`, `Sign In` / `Create Account` segmented selector, Driver Name/Email/Password + show/hide password toggle, `Forgot Password?` -> `ForgotPasswordDialog`, Submit button, `Continue Offline Without Account` | Validates email/password, triggers Credential Manager / Firebase Auth, sends reset email, or escapes offline | Verified (`findActivity()` fix applied) |

---

## 7. Native Android Superpowers

| Integration | Entry Point | Expected Real Function | Code Status |
|---|---|---|---|
| Jetpack Glance Widget | `AxleLogWidgetReceiver` / `AxleLogGlanceWidget` | Displays active vehicle odometer, top due service countdown, 1-tap `+ Fuel` & `+ Service` launch intents | Verified |
| Quick Settings Tile | `QuickFuelTileService` | Launches `MainActivity` with `ACTION_LOG_FUEL` directly into `FuelEntrySheet` | Verified |
| App Shortcuts | `shortcuts.xml` (`LOG_FUEL`, `LOG_SERVICE`, `WARNING_LIGHTS`) | Cold-starts or routes via `onNewIntent` to `FuelEntrySheet`, `ServiceEntrySheet`, or `FieldGuideScreen(LIGHTS)` | Verified |
| Local Maintenance Reminders | `ServiceReminderScheduler`, `ServiceReminderReceiver`, `BootReminderReceiver` | Schedules daily `AlarmManager` check, persists across reboot, posts notification when intervals are due/overdue | Verified |
