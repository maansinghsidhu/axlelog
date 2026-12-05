# AxleLog — Kebijakan Privasi

**Pembaruan Terakhir:** 2026-12-03 · **ID Paket:** `io.appfactory.axlelog`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Penyimpanan di Perangkat & Diagnostik Utama
Kendaraan, pengisian BBM, catatan servis, aturan interval, dan pembacaan odometer Anda disimpan secara pribadi di perangkat Anda dalam database lokal Room/SQLite milik AxleLog. Dekode VIN ISO-3779, pencarian lampu peringatan, pencarian kode OBD-II, dan OCR odometer/pompa di perangkat berjalan **100% secara lokal** — bingkai kamera dan nomor VIN tidak pernah meninggalkan ponsel Anda.

## 2. Tanpa Iklan & Tanpa Pelacak
AxleLog **tidak berisi SDK periklanan**, **tidak ada analitik perilaku**, dan **tidak ada pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) menyatakan **nol izin `INTERNET`** serta menghapus semua SDK Google Play Services dan Firebase. Data garasi Anda tetap berada secara eksklusif di perangkat Anda kecuali Anda mengekspor file CSV, JSON, atau PDF secara manual.

## 4. Cadangan Cloud Opsional (Varian `play`)
Masuk ke akun bersifat sepenuhnya opsional. Jika Anda memilih masuk dengan Google atau Email pada build Google Play, hanya ringkasan kendaraan, log BBM, dan log servis Anda yang disinkronkan ke ruang kerja cloud AxleLog Anda yang terisolasi (tenant Auth `axlelog-ywrox`, database Firestore `axlelog`). **Nomor VIN tidak pernah diunggah.** Anda dapat keluar dengan satu ketukan atau menghapus akun cloud dan cadangan tersinkron secara permanen kapan saja dari **Garasi & Pengaturan**.

Anda juga dapat meninjau [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) atau mengajukan penghapusan akun dan data cloud secara daring melalui [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog).

## 5. Kontrol Penyimpanan Lokal & Portabilitas Data
Anda tetap memiliki kepemilikan penuh atas data Anda setiap saat:
- Ekspor dan impor CSV Fuelio, Car Report, dan LubeLogger atau cadangan JSON lengkap langsung dari **Garasi & Pengaturan**.
- Bersihkan ekspor PDF sementara dan file cache tangkapan kamera dengan satu ketukan.
- Hapus akun cloud dan data tersinkron secara permanen langsung di dalam aplikasi.

## 6. Penafian Informasi & Keselamatan Pengemudi
Deskripsi lampu peringatan, kode P OBD-II, dekode VIN, dan hitungan mundur perawatan dalam AxleLog hanyalah alat bantu informasional — **bukan** pengganti diagnostik mekanik bersertifikat. Jangan pernah mengoperasikan AxleLog saat mengemudi.
