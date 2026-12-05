# AxleLog — Politique de Confidentialité

**Dernière mise à jour :** 2026-12-03 · **ID du paquet :** `io.appfactory.axlelog`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Stockage Local et Diagnostics d'Abord
Vos véhicules, pleins, entretiens, règles d'intervalles et relevés kilométriques sont stockés de façon privée sur votre appareil dans la base locale Room/SQLite d'AxleLog. Le décodage VIN ISO-3779, la consultation des voyants, la recherche OBD-II et l'OCR compteur/pompe s'exécutent **100 % localement** — les images caméra et numéros VIN ne quittent jamais votre téléphone.

## 2. Zéro Publicité et Zéro Traceur
AxleLog ne contient **aucun SDK publicitaire**, **aucune analyse comportementale** et **aucune bibliothèque de pistage tierce**.

## 3. Mode Hors Ligne Open-Source (Variante `foss`)
La version open-source `foss` (distribuée sur F-Droid, IzzyOnDroid et GitHub Releases) déclare **zéro permission `INTERNET`** et retire tous les SDK Google Play Services et Firebase. Vos données de garage restent exclusivement sur votre appareil sauf export manuel CSV, JSON ou PDF.

## 4. Sauvegarde Cloud Optionnelle (Variante `play`)
La connexion à un compte est strictement facultative. Si vous choisissez de vous connecter avec Google ou par E-mail dans la version Google Play, seuls les résumés de vos véhicules, relevés de carburant et journaux d'entretien sont synchronisés vers votre espace cloud isolé AxleLog (tenant Auth `axlelog-ywrox`, base Firestore `axlelog`). **Les numéros VIN ne sont jamais envoyés.** Vous pouvez vous déconnecter en un geste ou supprimer définitivement votre compte cloud et vos sauvegardes synchronisées à tout moment depuis **Garage et Paramètres**.

Vous pouvez également consulter la [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) ou demander en ligne la suppression de votre compte et de vos données cloud via le [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog).

## 5. Contrôle du Stockage Local et Portabilité
Vous conservez à tout moment la pleine propriété de vos données :
- Exportez et importez des CSV Fuelio, Car Report et LubeLogger ou des sauvegardes JSON complètes directement depuis **Garage et Paramètres**.
- Effacez les exports PDF temporaires et le cache caméra en un geste.
- Supprimez définitivement votre compte cloud et vos données synchronisées directement dans l'application.

## 6. Avertissement Informatif et Sécurité Routière
Les descriptions de voyants, codes P OBD-II, décodages VIN et échéances d'entretien sont fournis uniquement à titre informatif et ne remplacent **pas** un diagnostic mécanique certifié. N'utilisez jamais AxleLog en conduisant.
