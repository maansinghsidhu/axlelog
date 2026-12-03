# AxleLog

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`) adalah aplikasi Android sumber terbuka yang *offline-first* untuk **pelacakan perawatan mobil, buku log konsumsi BBM, dan mesin interval servis**, dirancang dengan identitas visual **Kluster Instrumen Analog & Buku Log Garasi Taktil** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)).

Tanpa iklan, tanpa pelacak analitik, dan tanpa paksaan mendaftar — langsung buka Kluster Garasi Anda dan catat pengisian BBM, interval servis, serta angka odometer dalam hitungan detik.

---

## Rincian Fitur (Inti Gratis vs. Perangkat Pro)

> Setiap build menyertakan sakelar **Gratis ↔ Pratinjau Pro** yang rapi di Pengaturan agar Anda dapat menguji semua fitur Pro secara lokal.

| Kemampuan | Tingkat Gratis | Pratinjau Pro |
| :--- | :---: | :---: |
| **Garasi Multi-Kendaraan** (ICE, Hibrida, EV, Sepeda Motor) | Tanpa Batas | Tanpa Batas |
| **Efisiensi BBM & Pengisian Daya** (penuh-ke-penuh km/L, L/100km, MPG, Wh/km, kWh/100km, biaya/jarak) | Termasuk | Termasuk |
| **Mesin Interval Servis** (Aturan waktu + jarak, busur keausan RPM, pengingat lokal) | Termasuk | Termasuk |
| **Dekoder VIN ISO-3779 Offline** (Pabrikan WMI, tahun, pabrik, validator digit cek) | Termasuk | Termasuk |
| **Panduan Lampu Peringatan & Kode SAE OBD-II Offline** | Termasuk | Termasuk |
| **Cadangan & Migrasi** (Impor/ekspor CSV Fuelio, Car Report, LubeLogger + JSON) | Termasuk | Termasuk |
| **OCR Odometer & Layar Pompa Di Perangkat** (ekstraksi teks kamera/galeri) | — | Termasuk |
| **Mesin Servis Prediktif & Anomali Efisiensi** (kecepatan harian + peringatan penurunan) | — | Termasuk |
| **Berkas Jual Kembali Kendaraan PDF Multi-Halaman** (linimasa terverifikasi & paket servis) | — | Termasuk |

---

## Keunggulan Native Android & Desain

- **Widget Layar Utama Jetpack Glance (`AxleLogGlanceWidget`)**: Menampilkan kendaraan aktif, pembacaan odometer tabular, hitungan mundur servis jatuh tempo paling mendesak, dan pintasan 1 ketuk `+ BBM` / `+ Servis`.
- **Ubin Pengaturan Cepat (`QuickFuelTileService`)**: Buka langsung `"Catat BBM"` dari panel Pengaturan Cepat Android.
- **Pintasan Peluncur Aplikasi (`shortcuts.xml`)**: Tekan lama ikon aplikasi untuk **Catat BBM**, **Catat Servis**, atau **Panduan Lampu Peringatan**.
- **UI Instrumen Taktil**:
  - Busur keausan servis gaya RPM 240 derajat & grafik anomali konsumsi BBM yang digambar dengan `Canvas`.
  - Pemilih odometer mekanis bergaya drum dengan umpan balik haptik klik.
  - Mode gelap **Karbon Kokpit** (`#111317`), mode terang **Kertas Manual Servis Teknis** (`#F6F4EE`), tipografi tersemat **Space Grotesk + IBM Plex Sans + JetBrains Mono tabular**, serta warna dinamis Material You opsional.

---

## Jaminan Privasi (`foss` vs. `play`)

| Varian Build | Jaringan & Izin | Sinkronisasi Cloud & Telemetri |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | Menghapus secara eksplisit `android.permission.INTERNET` dan `android.permission.ACCESS_NETWORK_STATE` melalui [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml). Tanpa Play Services, tanpa Firebase. | **100% lokal hanya di perangkat.** |
| **`play`** (Google Play) | Aplikasi inti tetap 100% offline-first tanpa dinding login wajib. | Cadangan opsional lewat Google Sign-In atau Email/Kata Sandi yang terisolasi ketat pada tenant Auth `axlelog-ywrox` dan database Firestore `axlelog` di bawah `tenants/axlelog/users/{uid}/...` ([`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)), dilengkapi penghapusan akun dua langkah dan fallback otomatis Pratinjau Lokal saat belum diprovisikan. |

---

## Membangun Dari Sumber

Prasyarat: **JDK 17** dan **Android SDK (API 35)**.

```bash
# Bangun APK debug FOSS 100% offline
./gradlew assembleFossDebug

# Jalankan pengujian unit JVM & Robolectric/Compose FOSS
./gradlew testFossDebugUnitTest
```

Jalankan gerbang kualitas CI lengkap (pemformatan, analisis statis, lint, pengujian unit, dan APK FOSS):

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Lisensi

AxleLog adalah perangkat lunak sumber terbuka berlisensi **Apache License 2.0**. Lihat [`LICENSE`](../../LICENSE) untuk teks lengkapnya.
