# AxleLog — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.axlelog` (Google Play) · `io.appfactory.axlelog` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Storage & Diagnostics First
Your vehicles, fuel fill-ups, service records, interval rules, and odometer readings are stored privately on your device inside AxleLog's local Room/SQLite database. ISO-3779 VIN decoding, warning light lookup, OBD-II code lookup, and on-device odometer/pump OCR run **100% locally** — camera frames and VIN numbers never leave your phone.

## 2. Zero Ads & Zero Trackers
AxleLog contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission** and removes all Google Play Services and Firebase SDKs. Your garage data stays exclusively on your device unless you manually export a CSV, JSON, or PDF file.

## 4. Optional Cloud Backup (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email in the Google Play build, only your vehicle summaries, fuel logs, and service logs are synced to your isolated AxleLog cloud workspace (Auth tenant `axlelog-ywrox`, Firestore database `axlelog`). **VIN numbers are never uploaded.** You can log out with one tap or permanently delete your cloud account and synced backups anytime from **Garage & Settings**.

You can also review the [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) or request account and cloud data deletion online via the [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog).

## 5. Local Storage Control & Data Portability
You retain full ownership of your data at all times:
- Export and import Fuelio, Car Report, and LubeLogger CSVs or full JSON backups directly from **Garage & Settings**.
- Clear temporary PDF exports and camera capture cache files with one tap.
- Permanently delete your cloud account and synced data directly inside the app.

## 6. Informational & Driver Safety Disclaimer
AxleLog's warning light descriptions, OBD-II P-codes, VIN decoding, and maintenance countdowns are informational tools only — **not** a substitute for certified mechanical diagnostics. Never operate AxleLog while driving.
