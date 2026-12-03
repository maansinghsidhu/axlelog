# AxleLog (أكسل لوج)

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`) هو تطبيق Android مفتوح المصدر يعمل دون اتصال بالإنترنت أولًا (**متتبع صيانة السيارات، وسجل استهلاك الوقود، ومحرك فترات الصيانة**) مصمم بهوية بصرية تحاكي **لوحة العدادات التناظرية وسجل المرآب الملموس** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)).

بلا إعلانات، وبلا متعقبات تحليلات، وبلا جدار تسجيل إلزامي — افتح التطبيق مباشرة على لوحة مرآبك وسجّل التعبئات وفترات الصيانة وقراءات عداد المسافات في ثوانٍ.

---

## تفصيل المزايا (الأساسية المجانية مقابل مجموعة Pro)

> يتضمن كل إصدار مفتاح تبديل أنيق **مجاني ↔ معاينة Pro** في الإعدادات لتتمكن من تقييم جميع قدرات Pro محليًا.

| الميزة | الفئة المجانية | معاينة Pro |
| :--- | :---: | :---: |
| **مرآب متعدد المركبات** (احتراق داخلي، هجين، كهربائي EV، دراجة نارية) | غير محدود | غير محدود |
| **كفاءة الوقود والشحن** (من الفل إلى الفل: لتر/100كم، كم/لتر، MPG، واط.س/كم، ك.و.س/100كم، تكلفة المسافة) | مشمول | مشمول |
| **محرك فترات الصيانة** (قواعد الوقت + المسافة، أقواس تآكل RPM، تذكيرات محلية) | مشمول | مشمول |
| **فاكّ VIN ISO-3779 دون إنترنت** (الشركة المصنعة WMI، سنة الطراز، المصنع، مدقق خانة التحقق) | مشمول | مشمول |
| **دليل أضواء التحذير ورموز SAE OBD-II دون إنترنت** | مشمول | مشمول |
| **النسخ الاحتياطي والترحيل** (استيراد/تصدير CSV متوافق مع Fuelio وCar Report وLubeLogger + JSON) | مشمول | مشمول |
| **قراءة العداد والمضخة OCR على الجهاز** (استخراج نصي بالكاميرا أو المعرض) | — | مشمول |
| **محرك الصيانة التنبؤية وشذوذ الكفاءة** (معدل القيادة اليومي + تنبيهات الانخفاض) | — | مشمول |
| **ملف إعادة بيع المركبة PDF متعدد الصفحات** (تسلسل عداد موثق وحزمة صيانة كاملة) | — | مشمول |

---

## قدرات Android الأصلية والإتقان

- **أداة الشاشة الرئيسية Jetpack Glance (`AxleLogGlanceWidget`)**: تعرض مركبتك النشطة، وقراءة العداد المتراصة، والعد التنازلي لأقرب صيانة مستحقة، وروابط سريعة بنقرة واحدة `+ وقود` / `+ صيانة`.
- **بلاطة الإعدادات السريعة (`QuickFuelTileService`)**: افتح شاشة `"تسجيل تعبئة"` مباشرة من شريط الإعدادات السريعة في Android.
- **اختصارات مشغّل التطبيقات (`shortcuts.xml`)**: اضغط مطولًا على أيقونة التطبيق للوصول إلى **تسجيل تعبئة** أو **تسجيل صيانة** أو **دليل أضواء التحذير**.
- **واجهة أدوات ملموسة**:
  - أقواس تآكل صيانة بزاوية 240 درجة على نمط RPM ومخططات شذوذ الكفاءة مرسومة عبر `Canvas`.
  - أداة ضبط ميكانيكية لعداد المسافات مع اهتزاز نقر لمسي.
  - الوضع الداكن **كربون المقصورة** (`#111317`)، والوضع الفاتح **ورق دليل الصيانة التقني** (`#F6F4EE`)، وخطوط **Space Grotesk + IBM Plex Sans + JetBrains Mono** المدمجة، وألوان Material You الديناميكية الاختيارية.

---

## ضمان الخصوصية (`foss` مقابل `play`)

| نكهة البناء | الشبكة والأذونات | المزامنة السحابية والقياس |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | يزيل صراحة أذونات `android.permission.INTERNET` و`android.permission.ACCESS_NETWORK_STATE` عبر [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml). بلا خدمات Play وبلا Firebase. | **محلي 100% على الجهاز فقط.** |
| **`play`** (Google Play) | يظل التطبيق الأساسي دون إنترنت 100% دون أي جدار تسجيل دخول إلزامي. | نسخ احتياطي اختياري عبر Google Sign-In أو البريد/كلمة المرور معزول تمامًا ضمن مستأجر المصادقة `axlelog-ywrox` وقاعدة بيانات Firestore `axlelog` تحت `tenants/axlelog/users/{uid}/...` ([`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt))، مع دعم حذف الحساب بخطوتين والرجوع التلقائي للمعاينة المحلية عند عدم التهيئة. |

---

## البناء من المصدر

المتطلبات المسبقة: **JDK 17** و**Android SDK (API 35)**.

```bash
# بناء حزمة APK التجريبية FOSS غير المتصلة 100%
./gradlew assembleFossDebug

# تشغيل اختبارات الوحدة JVM وRobolectric/Compose لنسخة FOSS
./gradlew testFossDebugUnitTest
```

تشغيل بوابة الجودة الكاملة للتحقق (التنسيق، التحليل الساكن، الفحص، اختبارات الوحدة، وFOSS APK):

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## الترخيص

AxleLog برنامج مفتوح المصدر مرخص بموجب رخصة **Apache License 2.0**. راجع [`LICENSE`](../../LICENSE) للاطلاع على النص الكامل.
