# AxleLog

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`) è un'app Android open-source e *offline-first* per **tracciamento della manutenzione auto, diario dei consumi e motore degli intervalli di servizio**, progettata con un'identità visiva da **Quadro Strumenti Analogico e Libretto Tattile da Garage** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)).

Zero pubblicità, zero tracker analitici e nessuna registrazione obbligatoria: apri direttamente il tuo Quadro Garage e registra rifornimenti, tagliandi e letture del contachilometri in pochi secondi.

---

## Panoramica Funzioni (Free Core vs. Pro Toolkit)

> Ogni build include un selettore discreto **Free ↔ Anteprima Pro** nelle Impostazioni per provare localmente tutte le funzioni Pro.

| Funzionalità | Piano Free | Anteprima Pro |
| :--- | :---: | :---: |
| **Garage Multi-Veicolo** (Termico, Ibrido, EV, Moto) | Illimitato | Illimitato |
| **Consumi Carburante & Ricarica** (L/100km, km/L, MPG, Wh/km, kWh/100km, costo/distanza) | Incluso | Incluso |
| **Motore Intervalli di Servizio** (Regole tempo + km, archi usura RPM, promemoria locali) | Incluso | Incluso |
| **Decodificatore VIN ISO-3779 Offline** (Costruttore WMI, anno, fabbrica, cifra di controllo) | Incluso | Incluso |
| **Guida Offline Spie Cruscotto & Codici SAE OBD-II** | Incluso | Incluso |
| **Backup e Migrazione** (Import/export CSV Fuelio, Car Report, LubeLogger + JSON) | Incluso | Incluso |
| **OCR Contachilometri & Pompa su Dispositivo** (estrazione da fotocamera o galleria) | — | Incluso |
| **Motore Predittivo Manutenzione & Anomalie Consumi** (ritmo giornaliero + avvisi calo) | — | Incluso |
| **Dossier PDF di Rivendita Multipagina** (cronologia verificata & storico tagliandi) | — | Incluso |

---

## Superpoteri Nativi Android & Cura Costruttiva

- **Widget Home Jetpack Glance (`AxleLogGlanceWidget`)**: Mostra il veicolo attivo, il contachilometri tabulare, la prossima scadenza urgente e i pulsanti rapidi `+ Carburante` / `+ Intervento`.
- **Riquadro Impostazioni Rapide (`QuickFuelTileService`)**: Avvia direttamente `"Registra rifornimento"` dalla tendina delle notifiche.
- **Scorciatoie Launcher (`shortcuts.xml`)**: Tieni premuta l'icona per aprire **Registra rifornimento**, **Registra intervento** o **Guida Spie**.
- **Interfaccia Strumentale Tattile**:
  - Archi usura stile contagiri a 240° e grafici delle anomalie disegnati in `Canvas`.
  - Selettore meccanico a tamburo per contachilometri con aptica a scatto.
  - Tema scuro **Carbonio Cockpit** (`#111317`), tema chiaro **Carta da Manuale Tecnico** (`#F6F4EE`), font **Space Grotesk + IBM Plex Sans + JetBrains Mono tabulare** e colore dinamico Material You opzionale.

---

## Garanzia di Privacy (`foss` vs. `play`)

| Variante | Rete e Permessi | Cloud Sync e Telemetria |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | Rimuove esplicitamente `android.permission.INTERNET` e `android.permission.ACCESS_NETWORK_STATE` tramite [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml). Zero Play Services, zero Firebase. | **100% locale solo sul dispositivo.** |
| **`play`** (Google Play) | L'app principale resta 100% offline-first senza alcun blocco di accesso. | Backup facoltativo via Google Sign-In o Email/Password isolato sul tenant Auth `axlelog-ywrox` e database Firestore `axlelog` sotto `tenants/axlelog/users/{uid}/...` ([`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)), con eliminazione account in due passaggi e fallback automatico in Anteprima Locale se non configurato. |

---

## Compilazione da Sorgente

Prerequisiti: **JDK 17** e **Android SDK (API 35)**.

```bash
# Compila l'APK debug FOSS 100% offline
./gradlew assembleFossDebug

# Esegui i test unitari JVM e Robolectric/Compose FOSS
./gradlew testFossDebugUnitTest
```

Esegui il gate completo di qualità CI (formattazione, analisi statica, lint, unit test e APK FOSS):

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licenza

AxleLog è software open-source con licenza **Apache License 2.0**. Vedi [`LICENSE`](../../LICENSE) per il testo completo.
