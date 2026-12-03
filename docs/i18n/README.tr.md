# AxleLog

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`), **Analog Gösterge Paneli ve Dokunsal Garaj Kayıt Defteri** görsel kimliğiyle ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) hazırlanmış açık kaynaklı, *çevrimdışı öncelikli* Android **araç bakım takipçisi, yakıt tüketimi kayıt defteri ve bakım aralığı motorudur**.

Reklam yok, analiz izleyicisi yok ve zorunlu üyelik duvarı yok — doğrudan Garaj Göstergenize açılın ve saniyeler içinde yakıt dolumlarını, bakım aralıklarını ve kilometre okumalarını kaydedin.

---

## Özellik Dağılımı (Ücretsiz Çekirdek vs. Pro Araç Seti)

> Her derleme, tüm Pro yeteneklerini yerel olarak değerlendirebilmeniz için Ayarlar'da sade bir **Ücretsiz ↔ Pro Önizleme** anahtarı içerir.

| Özellik | Ücretsiz Katman | Pro Önizleme |
| :--- | :---: | :---: |
| **Çoklu Araç Garajı** (İçten Yanmalı, Hibrit, EV, Motosiklet) | Sınırsız | Sınırsız |
| **Yakıt ve Şarj Verimliliği** (Tam depo L/100km, km/L, MPG, Wh/km, kWh/100km, mesafe başı maliyet) | Dahil | Dahil |
| **Bakım Aralığı Motoru** (Süre + kilometre kuralları, RPM aşınma yayları, yerel hatırlatıcılar) | Dahil | Dahil |
| **Çevrimdışı ISO-3779 VIN Çözücü** (WMI üretici, model yılı, fabrika, kontrol basamağı doğrulayıcı) | Dahil | Dahil |
| **Çevrimdışı Uyarı Işıkları ve SAE OBD-II P-Kodu Rehberi** | Dahil | Dahil |
| **Yedekleme ve Geçiş** (Fuelio, Car Report, LubeLogger CSV içe/dışa aktarım + JSON) | Dahil | Dahil |
| **Cihaz İçi Kilometre ve Pompa Ekranı OCR** (kamera/galeri metin okuma) | — | Dahil |
| **Öngörülü Bakım ve Tüketim Anomali Motoru** (günlük sürüş hızı tahmini + düşüş uyarıları) | — | Dahil |
| **Markalı Çok Sayfalı PDF Araç Satış Dosyası** (doğrulanmış kilometre çizelgesi ve bakım paketi) | — | Dahil |

---

## Yerel Android Güçleri ve İşçilik

- **Jetpack Glance Ana Ekran Widget'ı (`AxleLogGlanceWidget`)**: Aktif aracınızı, tablo hizalı kilometre okumasını, en acil bakım geri sayımını ve tek dokunuşla `+ Yakıt` / `+ Bakım` derin bağlantılarını gösterir.
- **Hızlı Ayarlar Kutucuğu (`QuickFuelTileService`)**: Doğrudan Android Hızlı Ayarlar panelinden `"Yakıt Kaydet"` ekranını başlatır.
- **Başlatıcı Uygulama Kısayolları (`shortcuts.xml`)**: **Yakıt Kaydet**, **Bakım Kaydet** veya **Uyarı Işığı Rehberi** için başlatıcı simgesine uzun basın.
- **Dokunsal Gösterge Arayüzü**:
  - `Canvas` üzerinde çizilen 240 derecelik RPM tarzı bakım aşınma yayları ve yakıt verimliliği anomali grafikleri.
  - Tıklama dokunsal geri bildirimli mekanik tambur kilometre seçici.
  - **Kokpit Karbon** koyu tema (`#111317`), **Teknik Servis Kılavuzu Kağıdı** açık tema (`#F6F4EE`), gömülü **Space Grotesk + IBM Plex Sans + tablo hizalı JetBrains Mono** tipografi ve isteğe bağlı Material You dinamik renk.

---

## Gizlilik Garantisi (`foss` vs. `play`)

| Derleme Türü | Ağ ve İzinler | Bulut Eşitleme ve Telemetri |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml) üzerinden `android.permission.INTERNET` ve `android.permission.ACCESS_NETWORK_STATE` izinlerini açıkça kaldırır. Sıfır Play Hizmetleri, sıfır Firebase. | **%100 yalnızca cihazda yerel.** |
| **`play`** (Google Play) | Çekirdek uygulama zorunlu giriş duvarı olmadan %100 çevrimdışı öncelikli kalır. | Ayarlar'da isteğe bağlı Google Girişi veya E-posta/Parola yedeği; Auth kiracısı `axlelog-ywrox` ve `axlelog` Firestore veritabanında `tenants/axlelog/users/{uid}/...` altında sıkıca yalıtılmıştır ([`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)). İki adımlı Hesap Silme ve yapılandırılmadığında otomatik Yerel Önizleme yedeği sunar. |

---

## Kaynaktan Derleme

Gereksinimler: **JDK 17** ve **Android SDK (API 35)**.

```bash
# %100 çevrimdışı FOSS debug APK'sını derleyin
./gradlew assembleFossDebug

# FOSS JVM ve Robolectric/Compose birim testlerini çalıştırın
./gradlew testFossDebugUnitTest
```

Tam CI kalite kapısını çalıştırın (biçimlendirme, statik analiz, lint, birim testler ve FOSS APK):

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Lisans

AxleLog, **Apache License 2.0** altında lisanslanmış açık kaynaklı bir yazılımdır. Tam metin için [`LICENSE`](../../LICENSE) dosyasına bakın.
