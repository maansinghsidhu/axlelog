# AxleLog — Datenschutzerklärung

**Zuletzt aktualisiert:** 2026-12-03 · **Paket-ID:** `io.appfactory.axlelog`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Lokale Speicherung & Diagnose zuerst
Deine Fahrzeuge, Tankfüllungen, Service-Einträge, Intervallregeln und Kilometerstände werden privat auf deinem Gerät in der lokalen Room/SQLite-Datenbank von AxleLog gespeichert. ISO-3779 VIN-Decodierung, Warnleuchten-Suche, OBD-II-Code-Suche und On-Device Tacho-/Zapfsäulen-OCR laufen **100 % lokal** — Kamerabilder und FIN/VIN-Nummern verlassen niemals dein Telefon.

## 2. Keine Werbung & keine Tracker
AxleLog enthält **keine Werbe-SDKs**, **keine Verhaltensanalyse** und **keine Tracking-Bibliotheken von Drittanbietern**.

## 3. Open-Source-Offline-Modus (`foss`-Variante)
Der Open-Source-Build `foss` (über F-Droid, IzzyOnDroid und GitHub Releases) deklariert **keine `INTERNET`-Berechtigung** und entfernt sämtliche Google Play Services und Firebase-SDKs. Deine Garagendaten bleiben ausschließlich auf deinem Gerät, sofern du nicht manuell eine CSV-, JSON- oder PDF-Datei exportierst.

## 4. Optionales Cloud-Backup (`play`-Variante)
Die Anmeldung ist strikt freiwillig. Wenn du dich in der Google-Play-Version mit Google oder E-Mail anmeldest, werden ausschließlich Fahrzeugzusammenfassungen, Kraftstoff- und Service-Logs in deinem isolierten AxleLog-Cloudbereich (Auth-Tenant `axlelog-ywrox`, Firestore-Datenbank `axlelog`) gesichert. **VIN-Nummern werden niemals hochgeladen.** Du kannst dich jederzeit mit einem Tipp abmelden oder dein Cloud-Konto samt Backups dauerhaft unter **Garage & Einstellungen** löschen.

Du kannst außerdem die [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) einsehen oder die Löschung deines Kontos und der Cloud-Daten online über das [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog) beantragen.

## 5. Lokale Kontrolle & Datenportabilität
Du behältst jederzeit die volle Kontrolle über deine Daten:
- Exportiere und importiere Fuelio-, Car-Report- und LubeLogger-CSVs oder vollständige JSON-Backups direkt in **Garage & Einstellungen**.
- Lösche temporäre PDF-Exporte und Kamera-Cache-Dateien mit einem Tipp.
- Lösche dein Cloud-Konto und synchronisierte Daten dauerhaft direkt in der App.

## 6. Hinweis zur Fahrsicherheit
Warnleuchten-Beschreibungen, OBD-II P-Codes, VIN-Decodierung und Wartungs-Countdowns dienen nur zu Informationszwecken — sie ersetzen **keine** zertifizierte Kfz-Diagnose. Bediene AxleLog niemals während der Fahrt.
