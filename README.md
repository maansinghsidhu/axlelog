# AxleLog

![AxleLog Feature Graphic](./fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="axlelog screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="axlelog screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="axlelog screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="axlelog screenshot 4" /> |
<!-- SCREENSHOTS:END -->

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](./LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](./app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](./gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](./app/src/foss/AndroidManifest.xml)

**Links:** [App Page](https://maansinghsidhu.github.io/northfield-software-ltd/apps/axlelog.html) · [GitHub Releases](https://github.com/maansinghsidhu/axlelog/releases)

**AxleLog** (`io.appfactory.axlelog`) is an open-source, offline-first Android **car maintenance tracker, fuel mileage logbook, and vehicle service interval engine** crafted with an **Analog Instrument Cluster & Tactile Garage Logbook** visual identity ([`docs/DESIGN_IDENTITY.md`](./docs/DESIGN_IDENTITY.md)).

No ads, no analytics trackers, and no mandatory sign-up wall — open straight to your Garage Cluster and log fill-ups, service intervals, and odometer readings in seconds.

---

## Feature Breakdown (Free Core vs. Pro Toolkit)

> Every build includes a discreet **Free ↔ Pro Preview** toggle in Settings so you can evaluate all Pro capabilities locally.

| Capability | Free Tier | Pro Preview |
| :--- | :---: | :---: |
| **Multi-Vehicle Garage** (ICE, Hybrid, EV, Motorcycle) | Unlimited | Unlimited |
| **Fuel & Charge Economy** (Full-to-full MPG, L/100km, Wh/km, kWh/100km, cost/mile) | Included | Included |
| **Service Interval Engine** (Time + mileage rules, RPM wear arcs, local reminders) | Included | Included |
| **Offline ISO-3779 VIN Decoder** (WMI maker, year, plant, check-digit validator) | Included | Included |
| **Offline Warning Light & SAE OBD-II P-Code Guide** | Included | Included |
| **Backup & Migration** (Fuelio, Car Report, LubeLogger CSV import/export + JSON) | Included | Included |
| **On-Device Odometer & Pump Display OCR** (camera/gallery text extraction) | — | Included |
| **Predictive Service & Economy Anomaly Engine** (rolling velocity + MPG drop alerts) | — | Included |
| **Branded Multi-Page PDF Vehicle Resale Dossier** (verified timeline & service packet) | — | Included |

---

## Native Android Superpowers & Craft

- **Jetpack Glance Home Screen Widget (`AxleLogGlanceWidget`)**: Displays your active vehicle, tabular odometer readout, highest-urgency due countdown, and 1-tap `+ Fuel` / `+ Service` deep links.
- **Quick Settings Tile (`QuickFuelTileService`)**: Launch directly into `"Log Fill-Up"` from the Android Quick Settings shade.
- **Launcher App Shortcuts (`shortcuts.xml`)**: Long-press the launcher icon for **Log Fill-Up**, **Log Service**, or **Warning Light Lookup**.
- **Tactile Instrument UI**:
  - Custom `Canvas` 240-degree RPM-style service-wear arcs & fuel economy anomaly charts.
  - Mechanical odometer drum stepper with tick haptics.
  - **Cockpit Carbon** dark mode (`#111317`), **Technical Service Manual Paper** light mode (`#F6F4EE`), bundled **Space Grotesk + IBM Plex Sans + tabular JetBrains Mono** typography, and opt-in Material You dynamic color.

---

## Privacy Guarantee (`foss` vs. `play`)

| Build Flavor | Network & Permissions | Cloud Sync & Telemetry |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | Explicitly strips `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` via [`app/src/foss/AndroidManifest.xml`](./app/src/foss/AndroidManifest.xml). Zero Play Services, zero Firebase. | **100% local on-device only.** |
| **`play`** (Google Play) | Core app remains 100% offline-first with zero mandatory login wall. | Optional opt-in Google Sign-In or Email/Password backup scoped strictly to Auth tenant `axlelog-ywrox` and named Firestore database `axlelog` under `tenants/axlelog/users/{uid}/...` ([`TenantConfig.kt`](./app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)), with two-step Delete Account support and automatic Local Preview fallback when unprovisioned. |

---

## Build From Source

Prerequisites: **JDK 17** and **Android SDK (API 35)**.

```bash
# Build the 100% offline FOSS debug APK
./gradlew assembleFossDebug

# Run FOSS JVM & Robolectric/Compose unit tests
./gradlew testFossDebugUnitTest
```

Run the full CI quality gate (formatting, static analysis, lint, unit tests, and FOSS APK):

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## License

AxleLog is open-source software licensed under the **Apache License 2.0**. See [`LICENSE`](./LICENSE) for the full text.
