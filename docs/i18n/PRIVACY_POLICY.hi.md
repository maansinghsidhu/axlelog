# AxleLog — गोपनीयता नीति

**अंतिम अपडेट:** 2026-12-03 · **पैकेज ID:** `io.appfactory.axlelog`

> **भाषाएँ:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. डिवाइस-प्रथम संग्रहण और डायग्नोस्टिक्स
आपके वाहन, ईंधन प्रविष्टियाँ, सेवा रिकॉर्ड, अंतराल नियम और ओडोमीटर रीडिंग AxleLog के स्थानीय Room/SQLite डेटाबेस के भीतर आपके डिवाइस पर निजी रूप से सहेजे जाते हैं। ISO-3779 VIN डिकोडिंग, चेतावनी लाइट खोज, OBD-II कोड खोज और ऑन-डिवाइस ओडोमीटर/पंप OCR **100% स्थानीय रूप से** चलते हैं — कैमरा फ़्रेम और VIN नंबर कभी आपके फ़ोन से बाहर नहीं जाते।

## 2. शून्य विज्ञापन और शून्य ट्रैकर
AxleLog में **कोई विज्ञापन SDK नहीं**, **कोई व्यवहार विश्लेषण नहीं**, और **कोई तृतीय-पक्ष ट्रैकिंग लाइब्रेरी नहीं** है।

## 3. ओपन-सोर्स ऑफ़लाइन मोड (`foss` फ़्लेवर)
ओपन-सोर्स `foss` बिल्ड (F-Droid, IzzyOnDroid और GitHub Releases पर वितरित) **शून्य `INTERNET` अनुमति** घोषित करता है और सभी Google Play Services तथा Firebase SDK हटाता है। जब तक आप स्वयं कोई CSV, JSON या PDF फ़ाइल निर्यात नहीं करते, आपका गैराज डेटा केवल आपके डिवाइस पर रहता है।

## 4. वैकल्पिक क्लाउड बैकअप (`play` फ़्लेवर)
खाता साइन-इन पूरी तरह वैकल्पिक है। यदि आप Google Play संस्करण में Google या ईमेल से साइन इन करना चुनते हैं, तो केवल आपके वाहन सारांश, ईंधन लॉग और सेवा लॉग आपके पृथक AxleLog क्लाउड कार्यक्षेत्र (Auth टेनेंट `axlelog-ywrox`, Firestore डेटाबेस `axlelog`) में सिंक होते हैं। **VIN नंबर कभी अपलोड नहीं होते।** आप **गैराज और सेटिंग्स** से कभी भी एक टैप में लॉग आउट कर सकते हैं या अपना क्लाउड खाता व सिंक किए गए बैकअप स्थायी रूप से हटा सकते हैं।

आप [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) की समीक्षा भी कर सकते हैं या [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog) के माध्यम से ऑनलाइन खाता और क्लाउड डेटा हटाने का अनुरोध कर सकते हैं।

## 5. स्थानीय संग्रहण नियंत्रण और डेटा पोर्टेबिलिटी
आप हर समय अपने डेटा के पूर्ण स्वामी रहते हैं:
- **गैराज और सेटिंग्स** से सीधे Fuelio, Car Report और LubeLogger CSV या पूर्ण JSON बैकअप निर्यात व आयात करें।
- अस्थायी PDF निर्यात और कैमरा कैप्चर कैश फ़ाइलें एक टैप से साफ़ करें।
- ऐप के भीतर ही अपना क्लाउड खाता और सिंक डेटा स्थायी रूप से हटाएँ।

## 6. सूचनात्मक और ड्राइवर सुरक्षा अस्वीकरण
AxleLog के चेतावनी लाइट विवरण, OBD-II P-कोड, VIN डिकोडिंग और रखरखाव काउंटडाउन केवल सूचनात्मक उपकरण हैं — ये प्रमाणित मैकेनिक जांच का विकल्प **नहीं** हैं। गाड़ी चलाते समय कभी भी AxleLog का उपयोग न करें।
