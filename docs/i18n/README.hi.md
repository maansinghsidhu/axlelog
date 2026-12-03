# AxleLog (एक्सललॉग)

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`) एक ओपन-सोर्स, ऑफ़लाइन-प्रथम Android **कार रखरखाव ट्रैकर, ईंधन माइलेज लॉगबुक और वाहन सेवा अंतराल इंजन** है, जिसे **एनालॉग इंस्ट्रूमेंट क्लस्टर और स्पर्श-अनुभव गैराज लॉगबुक** की दृश्य पहचान के साथ बनाया गया है ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md))।

कोई विज्ञापन नहीं, कोई एनालिटिक्स ट्रैकर नहीं, और कोई अनिवार्य साइन-अप नहीं — सीधे अपने गैराज क्लस्टर पर खुलें और सेकंडों में ईंधन, सेवा अंतराल और ओडोमीटर रीडिंग दर्ज करें।

---

## सुविधाओं का विवरण (मुफ़्त कोर बनाम Pro टूलकिट)

> हर बिल्ड की सेटिंग्स में एक सहज **मुफ़्त ↔ Pro पूर्वावलोकन** स्विच शामिल है ताकि आप सभी Pro क्षमताओं का स्थानीय मूल्यांकन कर सकें।

| क्षमता | मुफ़्त टियर | Pro पूर्वावलोकन |
| :--- | :---: | :---: |
| **बहु-वाहन गैराज** (पेट्रोल/डीज़ल, हाइब्रिड, EV, मोटरसाइकिल) | असीमित | असीमित |
| **ईंधन और चार्ज दक्षता** (फुल-टू-फुल km/L, L/100km, MPG, Wh/km, kWh/100km, लागत/दूरी) | शामिल | शामिल |
| **सेवा अंतराल इंजन** (समय + दूरी नियम, RPM घिसाव आर्क, स्थानीय रिमाइंडर) | शामिल | शामिल |
| **ऑफ़लाइन ISO-3779 VIN डिकोडर** (WMI निर्माता, मॉडल वर्ष, प्लांट, चेक-अंक सत्यापन) | शामिल | शामिल |
| **ऑफ़लाइन चेतावनी लाइट और SAE OBD-II P-कोड गाइड** | शामिल | शामिल |
| **बैकअप और माइग्रेशन** (Fuelio, Car Report, LubeLogger CSV आयात/निर्यात + JSON) | शामिल | शामिल |
| **ऑन-डिवाइस ओडोमीटर और पंप डिस्प्ले OCR** (कैमरा/गैलरी पाठ निष्कर्षण) | — | शामिल |
| **पूर्वानुमान सेवा और दक्षता विसंगति इंजन** (दैनिक गति पूर्वानुमान + गिरावट अलर्ट) | — | शामिल |
| **ब्रांडेड मल्टी-पेज PDF वाहन रीसेल डोज़ियर** (सत्यापित समयरेखा और सेवा पैकेट) | — | शामिल |

---

## नेटिव Android क्षमताएँ और शिल्प

- **Jetpack Glance होम स्क्रीन विजेट (`AxleLogGlanceWidget`)**: आपका सक्रिय वाहन, सटीक ओडोमीटर रीडआउट, अगली देय सेवा काउंटडाउन और 1-टैप `+ ईंधन` / `+ सेवा` शॉर्टकट दिखाता है।
- **क्विक सेटिंग्स टाइल (`QuickFuelTileService`)**: Android क्विक सेटिंग्स पैनल से सीधे `"ईंधन दर्ज करें"` खोलें।
- **लॉन्चर ऐप शॉर्टकट (`shortcuts.xml`)**: **ईंधन दर्ज करें**, **सेवा दर्ज करें** या **चेतावनी लाइट गाइड** के लिए ऐप आइकन को दबाकर रखें।
- **स्पर्श-आधारित इंस्ट्रूमेंट UI**:
  - `Canvas` पर बने 240-डिग्री RPM-शैली सेवा-घिसाव आर्क और ईंधन दक्षता विसंगति चार्ट।
  - टिक हैप्टिक्स के साथ यांत्रिक ड्रम ओडोमीटर स्टेपर।
  - **कॉकपिट कार्बन** डार्क मोड (`#111317`), **तकनीकी सर्विस मैनुअल पेपर** लाइट मोड (`#F6F4EE`), बंडल किए गए **Space Grotesk + IBM Plex Sans + JetBrains Mono** फ़ॉन्ट और वैकल्पिक Material You रंग।

---

## गोपनीयता गारंटी (`foss` बनाम `play`)

| बिल्ड फ़्लेवर | नेटवर्क और अनुमतियाँ | क्लाउड सिंक और टेलीमेट्री |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml) के माध्यम से `android.permission.INTERNET` और `android.permission.ACCESS_NETWORK_STATE` को स्पष्ट रूप से हटाता है। कोई Play Services नहीं, कोई Firebase नहीं। | **100% केवल डिवाइस पर स्थानीय।** |
| **`play`** (Google Play) | मुख्य ऐप बिना किसी अनिवार्य लॉगिन के 100% ऑफ़लाइन-प्रथम रहता है। | सेटिंग्स में वैकल्पिक Google साइन-इन या ईमेल/पासवर्ड बैकअप, जो Auth टेनेंट `axlelog-ywrox` और Firestore डेटाबेस `axlelog` के अंतर्गत `tenants/axlelog/users/{uid}/...` ([`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)) तक सीमित है, दो-चरणीय खाता विलोपन और स्वचालित लोकल पूर्वावलोकन फ़ॉलबैक के साथ। |

---

## स्रोत से बिल्ड करें

आवश्यकताएँ: **JDK 17** और **Android SDK (API 35)**।

```bash
# 100% ऑफ़लाइन FOSS डीबग APK बिल्ड करें
./gradlew assembleFossDebug

# FOSS JVM और Robolectric/Compose यूनिट टेस्ट चलाएँ
./gradlew testFossDebugUnitTest
```

पूर्ण CI गुणवत्ता जाँच चलाएँ (फ़ॉर्मेटिंग, स्टैटिक एनालिसिस, लिंट, यूनिट टेस्ट और FOSS APK):

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## लाइसेंस

AxleLog **Apache License 2.0** के अंतर्गत लाइसेंस प्राप्त ओपन-सोर्स सॉफ़्टवेयर है। पूर्ण पाठ के लिए [`LICENSE`](../../LICENSE) देखें।
