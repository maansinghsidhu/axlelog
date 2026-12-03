# AxleLog

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`) est un **carnet d'entretien automobile, journal de consommation de carburant et moteur d'intervalles de révision** open-source et *offline-first* pour Android, façonné avec une identité visuelle de **Combiné d'Instruments Analogique et Carnet Tactile de Garage** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)).

Sans publicité, sans traceur analytique et sans inscription obligatoire — ouvrez directement votre Combiné de Garage et notez pleins, entretiens et relevés kilométriques en quelques secondes.

---

## Détail des Fonctions (Cœur Gratuit vs Kit Pro)

> Chaque build inclut un sélecteur discret **Gratuit ↔ Aperçu Pro** dans les Paramètres pour évaluer toutes les capacités Pro localement.

| Capacité | Offre Gratuite | Aperçu Pro |
| :--- | :---: | :---: |
| **Garage Multi-Véhicules** (Thermique, Hybride, Électrique, Moto) | Illimité | Illimité |
| **Consommation Carburant & Charge** (L/100km, km/L, MPG, Wh/km, kWh/100km, coût/distance) | Inclus | Inclus |
| **Moteur d'Intervalles d'Entretien** (Règles durée + distance, arcs RPM, rappels locaux) | Inclus | Inclus |
| **Décodeur VIN ISO-3779 Hors Ligne** (Constructeur WMI, année, usine, clé de contrôle) | Inclus | Inclus |
| **Guide Hors Ligne Voyants Tableau de Bord & Codes SAE OBD-II** | Inclus | Inclus |
| **Sauvegarde & Migration** (Import/export CSV Fuelio, Car Report, LubeLogger + JSON) | Inclus | Inclus |
| **OCR Compteur & Pompe sur l'Appareil** (extraction caméra ou galerie) | — | Inclus |
| **Moteur Prédictif d'Entretien & Anomalies de Conso** (rythme quotidien + alertes de dérive) | — | Inclus |
| **Dossier PDF de Revente Multipage** (historique kilométrique vérifié & factures) | — | Inclus |

---

## Atouts Natifs Android & Savoir-Faire

- **Widget d'Accueil Jetpack Glance (`AxleLogGlanceWidget`)** : Affiche le véhicule actif, le compteur tabulaire, la prochaine échéance et les raccourcis en 1 geste `+ Plein` / `+ Entretien`.
- **Tuile Réglages Rapides (`QuickFuelTileService`)** : Lancez directement `"Enregistrer un plein"` depuis le panneau des notifications Android.
- **Raccourcis du Lanceur (`shortcuts.xml`)** : Appui long sur l'icône pour **Enregistrer un plein**, **Enregistrer un entretien** ou **Guide des voyants**.
- **Interface Tactile d'Instruments** :
  - Arcs d'usure 240° façon compte-tours et graphiques d'anomalies dessinés en `Canvas`.
  - Molette mécanique de compteur kilométrique avec retour haptique.
  - Thème sombre **Carbone Cockpit** (`#111317`), thème clair **Papier Manuel Technique** (`#F6F4EE`), typographie **Space Grotesk + IBM Plex Sans + JetBrains Mono tabulaire** et couleur dynamique Material You en option.

---

## Garantie de Confidentialité (`foss` vs `play`)

| Variante | Réseau & Permissions | Synchronisation Cloud & Télémétrie |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | Supprime explicitement `android.permission.INTERNET` et `android.permission.ACCESS_NETWORK_STATE` via [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml). Zéro Play Services, zéro Firebase. | **100 % local sur l'appareil uniquement.** |
| **`play`** (Google Play) | L'application reste 100 % *offline-first* sans écran de connexion imposé. | Sauvegarde optionnelle via Google Sign-In ou E-mail/Mot de passe strictement cloisonnée au tenant Auth `axlelog-ywrox` et à la base Firestore `axlelog` sous `tenants/axlelog/users/{uid}/...` ([`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)), avec suppression de compte en deux étapes et repli automatique en Aperçu Local si non provisionné. |

---

## Compiler Depuis les Sources

Prérequis : **JDK 17** et **Android SDK (API 35)**.

```bash
# Compiler l'APK debug FOSS 100 % hors ligne
./gradlew assembleFossDebug

# Lancer les tests unitaires JVM et Robolectric/Compose FOSS
./gradlew testFossDebugUnitTest
```

Exécuter la validation complète CI (formatage, analyse statique, lint, tests unitaires et APK FOSS) :

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licence

AxleLog est un logiciel libre sous licence **Apache License 2.0**. Voir [`LICENSE`](../../LICENSE) pour le texte intégral.
