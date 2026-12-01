# Design Identity — AxleLog

> **Mandatory Pre-UI Design Brief** (authored prior to UI implementation per `.agents/skills/android-design-craft/SKILL.md`).

- **Archetype**: **Tactile Instrument** — *Analog Instrument Cluster & Tactile Garage Logbook*
- **Brand Mood**: Precision automotive gauge telemetry paired with an oil-resistant technical service manual. Zero neon gamer clichés, zero generic purple CRUD cards; every metric feels calibrated, mechanical, high-contrast, and built to be read cleanly both at a sunlit fuel pump and inside a dark garage bay.

## 1. Color System (Light & Dark `ColorScheme` Tokens)

- **Dark Mode — Cockpit Carbon (`#111317`)**:
  - `background`: `#111317` (Deep Carbon Cluster)
  - `surface`: `#161920` (Anodized Dash Matte)
  - `surfaceContainerLow`: `#1B1F27` (Instrument Bezel Card)
  - `surfaceContainer`: `#212630` (Gauge Housing)
  - `surfaceContainerHigh`: `#282E3A` (Recessed Stepper Well)
  - `primary`: `#F59E0B` (Tachometer Amber) / `onPrimary`: `#1D1200`
  - `primaryContainer`: `#3F2900` / `onPrimaryContainer`: `#FFDC9E`
  - `secondary`: `#3B82F6` (Cobalt Telemetry) / `onSecondary`: `#041B44`
  - `secondaryContainer`: `#152E59` / `onSecondaryContainer`: `#D6E5FF`
  - `tertiary`: `#10B981` (Optimal Efficiency Emerald) / `onTertiary`: `#002116`
  - `error`: `#EF4444` (Caution / Check-Engine Red) / `onError`: `#2B0404`
  - `onSurface`: `#F1F3F5` / `onSurfaceVariant`: `#9CA5B4` / `outline`: `#3B4354` / `outlineVariant`: `#2A313E`

- **Light Mode — Technical Service Manual Paper (`#F6F4EE`)**:
  - `background`: `#F6F4EE` (Warm Shop-Manual Stock)
  - `surface`: `#F6F4EE`
  - `surfaceContainerLow`: `#EFECE3` (Index Card Stock)
  - `surfaceContainer`: `#E7E3D7` (Tabbed Maintenance Sheet)
  - `surfaceContainerHigh`: `#DDD8C9` (Recessed Stepper Well)
  - `primary`: `#A84B00` (Deep Amber-Copper Ink for >=4.5:1 WCAG text contrast on paper) / `onPrimary`: `#FFFFFF`
  - `primaryContainer`: `#FDE7C3` / `onPrimaryContainer`: `#381700`
  - `secondary`: `#2563EB` (Cobalt Telemetry Ink) / `onSecondary`: `#FFFFFF`
  - `secondaryContainer`: `#DBEAFE` / `onSecondaryContainer`: `#0F275C`
  - `tertiary`: `#047857` (Shop-Verified Green) / `onTertiary`: `#FFFFFF`
  - `error`: `#DC2626` (Caution Red) / `onError`: `#FFFFFF`
  - `onSurface`: `#14171D` / `onSurfaceVariant`: `#4B5563` / `outline`: `#9E9889` / `outlineVariant`: `#D5D0C2`

- **Gauge Semantic Tokens (Custom Extension)**:
  - `tachAmber`: `#F59E0B` (active gauge arc sweep & highlight badges)
  - `cautionRed`: `#DC2626` (overdue intervals, MPG drop anomalies, critical MIL lights)
  - `cobaltTelemetry`: `#2563EB` (service log markers, forecast horizon, cost curves)
  - `optimalEmerald`: `#10B981` (healthy wear intervals & valid ISO-3779 VIN checksum)

- **Material You Dynamic Color**:
  - Supported via an **opt-in toggle** in Settings (`dynamicColor = false` by default) so the signature instrument-cluster palette defines first impressions and screenshots.

## 2. Typography Pairing (100% Locally Bundled SIL OFL Fonts in `res/font/`)

- **Display / Cluster Headers**: `Space Grotesk` (`Regular`, `Medium`, `Bold`) — crisp geometric precision with subtle technical character, tight negative tracking on large odometer & cluster banners.
- **Body / Field Guide & Shop Notes**: `IBM Plex Sans` (`Regular`, `Medium`, `SemiBold`, `Bold`) — engineered technical clarity down to 12sp and up to 1.5x accessibility font scaling.
- **Telemetry & Odometer Numerals**: `JetBrains Mono` (`Regular`, `Medium`) with `fontFeatureSettings = "tnum"` everywhere odometer readings, MPG / L/100km / kWh/100km, cost-per-mile, 17-character VIN slots, and SAE OBD-II P-codes appear.

## 3. Signature Micro-Interactions & Haptics

1. **Custom Compose `Canvas` RPM-Style Service-Wear Arcs**:
   - 240-degree calibrated analog gauge dials with 13 outer tick marks, smooth `animateFloatAsState` spring sweeps, color progression (Cobalt/Emerald -> Tachometer Amber >= 80% wear -> Caution Red >= 100% overdue), and center tabular remaining-distance readout.
2. **Mechanical Odometer Drum Stepper & Tick Haptics**:
   - Tactile `-100 / -10 / -1 / +1 / +10 / +100` mechanical nudge controls paired with `AnimatedContent` vertical numeric roll and `HapticFeedbackType.TextHandleMove` per step + `HapticFeedbackType.LongPress` on log commit.
3. **Custom Compose `Canvas` Fuel Economy & Anomaly Telemetry Chart**:
   - Smooth telemetry line + rolling baseline ribbon + caution-red anomaly markers for >= 15% MPG drops + dashed forecast projection lines.

## 4. Native Android Superpowers

1. **Jetpack Glance Home Screen Widget (`AxleLogGlanceWidget`)**:
   - Displays active vehicle name, live tabular odometer (`142,810 mi`), highest-urgency due countdown (e.g., `Oil in 380 mi`), and 1-tap `+ Fuel` and `+ Service` deep-link actions with `>= 48dp` touch targets.
2. **Quick Settings Tile (`QuickFuelTileService`)**:
   - 1-tap `"Log Fill-Up"` directly from the Android Quick Settings shade into the Fill-Up / Odometer OCR sheet.
3. **Static App Shortcuts (`shortcuts.xml`)**:
   - Long-press launcher shortcuts for **Log Fill-Up**, **Log Service**, and **Warning Light Lookup**.

## 5. Accessibility, Layout & Edge-to-Edge Standards

- `enableEdgeToEdge()` enabled in `MainActivity` with transparent system bars and `WindowInsets.safeDrawing` / `imePadding()` across all scaffolds and sheets.
- Adaptive navigation (`NavigationBar` on compact phones, `NavigationRail` on medium/expanded widths via `WindowSizeClass`).
- All interactive controls `>= 48.dp` minimum touch target, explicit `contentDescription` on icon-only controls, `4.5:1+` contrast in both Carbon Dark and Paper Light, and `1.5x` font scaling resilience without clipping.
- Zero login wall, zero onboarding carousel: opens straight to the Garage Cluster with an inviting empty state ("Add Your Vehicle" primary CTA + optional 1-tap "Load Sample Garage") when empty.
