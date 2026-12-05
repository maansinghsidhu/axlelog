# AxleLog — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-03 · **ID pacchetto:** `io.appfactory.axlelog`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Archiviazione Locale e Diagnostica Prima di Tutto
I tuoi veicoli, rifornimenti, interventi di manutenzione, regole degli intervalli e letture del contachilometri vengono salvati privatamente sul dispositivo nel database locale Room/SQLite di AxleLog. Decodifica VIN ISO-3779, guida spie cruscotto, codici OBD-II e OCR locale di contachilometri/pompa girano **al 100% localmente** — i fotogrammi della fotocamera e i numeri di telaio VIN non lasciano mai il telefono.

## 2. Zero Pubblicità e Zero Tracker
AxleLog non include **alcun SDK pubblicitario**, **alcuna analisi comportamentale** e **alcuna libreria di tracciamento di terze parti**.

## 3. Modalità Offline Open-Source (Variante `foss`)
La build open-source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) dichiara **zero permessi `INTERNET`** e rimuove tutti gli SDK Google Play Services e Firebase. I dati del garage restano esclusivamente sul tuo dispositivo a meno che tu non esporti manualmente un file CSV, JSON o PDF.

## 4. Backup Cloud Opzionale (Variante `play`)
L'accesso con account è strettamente facoltativo. Se scegli di accedere con Google o Email nella versione Google Play, vengono sincronizzati solo i riepiloghi dei veicoli, i rifornimenti e gli interventi nel tuo spazio cloud isolato AxleLog (tenant Auth `axlelog-ywrox`, database Firestore `axlelog`). **I numeri VIN non vengono mai caricati.** Puoi disconnetterti con un tocco o eliminare definitivamente il tuo account cloud e i backup sincronizzati in qualsiasi momento da **Garage e Impostazioni**.

Puoi inoltre consultare la [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) o richiedere l'eliminazione dell'account e dei dati cloud online tramite l'[Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog).

## 5. Controllo dei Dati Locali e Portabilità
Mantieni sempre il pieno possesso dei tuoi dati:
- Esporta e importa file CSV di Fuelio, Car Report e LubeLogger o backup completi JSON direttamente da **Garage e Impostazioni**.
- Cancella le esportazioni PDF temporanee e la cache della fotocamera con un tocco.
- Elimina definitivamente l'account cloud e i dati sincronizzati direttamente dentro l'app.

## 6. Avviso Informativo e Sicurezza alla Guida
Descrizioni delle spie, codici P OBD-II, decodifica VIN e conti alla rovescia di manutenzione sono solo strumenti informativi — **non** sostituiscono una diagnosi meccanica certificata. Non utilizzare mai AxleLog durante la guida.
