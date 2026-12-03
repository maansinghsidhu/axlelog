# AxleLog

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`) ist ein quelloffener, *offline-first* Android **Kfz-Wartungstracker, Kraftstoff-Logbuch und Service-Intervall-Rechner**, gestaltet im Stil eines **analogen Kombiinstruments & taktilen Garagen-Logbuchs** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)).

Keine Werbung, keine Analyse-Tracker und keine Konto-Pflicht — öffne direkt dein Garagen-Kombiinstrument und erfasse Tankfüllungen, Service-Intervalle und Kilometerstände in Sekunden.

---

## Funktionsübersicht (Free Core vs. Pro Toolkit)

> Jeder Build enthält in den Einstellungen einen diskreten Schalter **Free ↔ Pro Vorschau**, sodass du alle Pro-Funktionen lokal testen kannst.

| Funktion | Free-Stufe | Pro-Vorschau |
| :--- | :---: | :---: |
| **Multi-Fahrzeug-Garage** (Verbrenner, Hybrid, EV, Motorrad) | Unbegrenzt | Unbegrenzt |
| **Verbrauchs- & Lade-Engine** (L/100km, km/L, MPG, Wh/km, kWh/100km, Kosten/Strecke) | Enthalten | Enthalten |
| **Service-Intervall-Engine** (Zeit- + Streckenregeln, RPM-Verschleißbögen, lokale Erinnerungen) | Enthalten | Enthalten |
| **Offline ISO-3779 VIN-Decoder** (WMI-Hersteller, Baujahr, Werk, Prüfziffer) | Enthalten | Enthalten |
| **Offline-Warnleuchten & SAE OBD-II P-Code-Ratgeber** | Enthalten | Enthalten |
| **Backup & Migration** (Fuelio, Car Report, LubeLogger CSV Import/Export + JSON) | Enthalten | Enthalten |
| **On-Device Tacho- & Zapfsäulen-OCR** (Kamera-/Galerie-Texterkennung) | — | Enthalten |
| **Prädiktive Wartung & Verbrauchs-Anomalie-Engine** (Tagesleistung + Einbruch-Alarme) | — | Enthalten |
| **Mehrseitiges PDF-Fahrzeug-Verkaufsdossier** (verifizierte Historie & Servicepaket) | — | Enthalten |

---

## Native Android-Stärken & Handwerk

- **Jetpack Glance Startbildschirm-Widget (`AxleLogGlanceWidget`)**: Zeigt aktives Fahrzeug, tabellarischen Kilometerstand, dringendsten Service-Countdown und 1-Tap-Tasten `+ Tanken` / `+ Service`.
- **Schnelleinstellungen-Kachel (`QuickFuelTileService`)**: Starte direkt „Tankfüllung erfassen“ aus den Android-Schnelleinstellungen.
- **Launcher-App-Verknüpfungen (`shortcuts.xml`)**: Langes Drücken auf das Icon für **Tankfüllung**, **Service** oder **Warnleuchten-Guide**.
- **Taktile Instrumenten-UI**:
  - Per `Canvas` gezeichnete 240°-RPM-Verschleißbögen & Kraftstoff-Anomaliediagramme.
  - Mechanischer Kilometerzähler-Stepper mit Klick-Haptik.
  - **Cockpit Carbon** Dunkelmodus (`#111317`), **Werkstatthandbuch-Papier** Hellmodus (`#F6F4EE`), **Space Grotesk + IBM Plex Sans + tabellarische JetBrains Mono** Typografie sowie optionales Material You.

---

## Datenschutzgarantie (`foss` vs. `play`)

| Build-Variante | Netzwerk & Berechtigungen | Cloud-Sync & Telemetrie |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | Entfernt explizit `android.permission.INTERNET` und `android.permission.ACCESS_NETWORK_STATE` über [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml). Keine Play Services, kein Firebase. | **100 % lokal nur auf dem Gerät.** |
| **`play`** (Google Play) | Kern-App bleibt 100 % offline-first ohne Login-Zwang. | Optionaler Google-Sign-In oder E-Mail/Passwort-Backup strikt isoliert im Auth-Tenant `axlelog-ywrox` und Firestore-Datenbank `axlelog` unter `tenants/axlelog/users/{uid}/...` ([`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)), inkl. zweistufiger Kontolöschung und automatischem Lokal-Vorschau-Fallback. |

---

## Aus dem Quellcode bauen

Voraussetzungen: **JDK 17** und **Android SDK (API 35)**.

```bash
# 100 % offline FOSS-Debug-APK bauen
./gradlew assembleFossDebug

# FOSS JVM- & Robolectric/Compose-Unit-Tests ausführen
./gradlew testFossDebugUnitTest
```

Vollständiges CI-Qualitätsgate ausführen (Formatierung, statische Analyse, Lint, Unit-Tests und FOSS-APK):

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Lizenz

AxleLog ist Open-Source-Software unter der **Apache License 2.0**. Siehe [`LICENSE`](../../LICENSE) für den vollständigen Text.
