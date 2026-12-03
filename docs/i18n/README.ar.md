# SplitLedger

> **التقط الإيصالات، انقر على البنود لتقسيمها، وتابع الميزانيات — 100% بلا اتصال ودون إعلانات أو حسابات.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**معرّف الحزمة:** `io.appfactory.splitledger` · **الإصدار:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **البنية:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## الهوية البصرية للأدوات السويسرية (Swiss Utility)

يجمع SplitLedger بين نظام تصميم **الأدوات السويسرية ودقة شريط الإيصال** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) ووضوح الجداول عالي التباين:

| الوضع الفاتح — ورق إيصالات حراري عاجي | الوضع الداكن — شريط سجل جرافيت | لوحة الإيصال بتقنية انقر للمطالبة |
| :--- | :--- | :--- |
| ورق إيصالات دافئ غير مبيّض (`#FAF9F5`) مع بطاقات سجل بيضاء واضحة (`#FFFFFF`) وخطوط فاصلة `1dp` (`#DDD9CE`) وحبر كربوني (`#121417`). | خلفية جرافيت كربوني عميق (`#121417`) مع أسطح سجل أردوازية (`#1A1D22`) وحبر عاجي دافئ (`#F5F4EE`). | حواف شريط إيصال مسنّنة `8dp` مخصصة عبر Compose `Canvas`، ومربعات تحديد OCR مُعايرة، وحلقات مطالبة بلون كوبالت كهربائي (`#0052FF` / `#6B9EFF`)، وشارات دلالية اتجاهية (`+` / `→` / `✓` / `!`). |

- **تناغم الخطوط**: خط **IBM Plex Sans** للعناوين وتسميات السجل + خط **JetBrains Mono** (أرقام جدولية `tnum`) لكل سعر وبند ضريبة/إكرامية وسعر صرف وفارق رصيد.
- **لوحة Material You الديناميكية**: يعتمد افتراضيًا لوحة الألوان السويسرية لـ SplitLedger، مع مفتاح تبديل اختياري لـ **لوحة ألوان Material You الديناميكية** في الإعدادات لألوان خلفية Android 12+.
- **تفاعلات لمسية دقيقة**: اهتزاز `TextHandleMove` دقيق عند تخصيص بنود الإيصال واستجابة ختم ميكانيكي `LongPress` عند تسوية الأرصدة أو تصدير بطاقات التقسيم PNG.

---

## قدرات أندرويد الأصلية

- **هدف قائمة المشاركة (`ACTION_SEND`)**: شارك أي صورة إيصال (`image/*`) أو ملف PDF (`application/pdf`) مباشرة من ألبوم الصور أو تطبيقات المحادثة أو مدير الملفات إلى مقسّم SplitLedger.
- **أداة شاشة رئيسية Jetpack Glance قابلة لتغيير الحجم (`SplitLedgerWidget`)**: تعرض صافي رصيد المجموعة النشطة وعدد التحويلات غير المسوّاة ووتيرة الميزانية الشهرية مع إجراءات تشغيل بنقرة واحدة لـ **مسح إيصال** و**+ مصروف**.
- **اختصارات تطبيق ثابتة (`shortcuts.xml`)**: اضغط مطولًا على أيقونة التطبيق للانتقال مباشرة إلى **مسح إيصال** أو **إضافة مصروف** أو **تسوية الحساب**.

---

## مزايا المجاني مقابل Pro Vision

يأتي SplitLedger ببنية ثنائية المستويات بلا فوترة (`AppTier.FREE` / `AppTier.PRO` عبر `EntitlementRepository` مع `BuildConfig.BILLING_ENABLED = false`). بدّل بين **المجاني** و**معاينة Pro** في أي وقت من **الإعدادات** لاختبار كل مسار عمل محليًا.

| القدرة | مجاني (غير محدود) | Pro Vision (على الجهاز) |
| :--- | :---: | :---: |
| مصاريف جماعية وشخصية غير محدودة بلا اتصال (بلا سقف يومي، بلا إعلانات) | نعم | نعم |
| تبسيط الديون بأقل عدد تحويلات مع ختم **تسوية** بنقرة واحدة | نعم | نعم |
| أوضاع التقسيم بالتساوي، والمبلغ المحدد، والنسبة المئوية، والحصص | نعم | نعم |
| توزيع نسبي للضريبة ورسوم الخدمة والإكرامية (تقريب أكبر باقٍ) | نعم | نعم |
| إرفاق صور الإيصالات يدويًا + 4 إيصالات تجريبية واقعية | نعم | نعم |
| أشرطة ميزانيات الفئات الشهرية (`الطعام`، `البقالة`، `المواصلات`، `السفر`، `المنزل`، `قابل للخصم الضريبي`) | نعم | نعم |
| تصدير بطاقات تقسيم PNG وجداول Markdown وملفات CSV ونسخ JSON محلية | نعم | نعم |
| تعرّف ضوئي على بنود الإيصالات بنقرة على الجهاز (`ML Kit v2` في `play` / تقسيم الصفوف في `foss`) | — | نعم |
| تراكب إيصال مرئي تفاعلي **انقر للمطالبة** مع تحديث فوري للضريبة والإكرامية النسبيتين | — | نعم |
| توحيد أسماء المتاجر على الجهاز والتصنيف التلقائي للخصم الضريبي | — | نعم |
| قائمة انتظار ماسح دفعات إيصالات السفر والضرائب | — | نعم |
| جدول أسعار صرف بلا اتصال لـ 32 عملة مع تعديلات محلية قابلة للتحرير | — | نعم |
| حزمة PDF + CSV للضرائب والسفر متعددة الصفحات وقابلة للطباعة | — | نعم |

---

## مصفوفة الخصوصية (`foss` مقابل `play`)

يعزل SplitLedger تبعيات التوزيع بوضوح عبر نكهتَي Gradle على بُعد `distribution` في [`app/build.gradle.kts`](../../app/build.gradle.kts):

| البُعد | نكهة `foss` (F-Droid / IzzyOnDroid / GitHub) | نكهة `play` (Google Play) |
| :--- | :--- | :--- |
| **إذن `INTERNET`** | **لا يوجد** — بلا إذن `INTERNET` في ملف البيان؛ عمل بلا اتصال بالإلزام | مُصرّح به حصريًا في `app/src/play/AndroidManifest.xml` للمزامنة الاختيارية |
| **الحساب وتسجيل الدخول** | **وضع FOSS بلا اتصال** (`FossLocalAccountRepository`) — اسم عرض محلي فقط | اختياري عبر **Credential Manager + Google ID + Firebase Auth** في الإعدادات (يعود تلقائيًا للمعاينة المحلية عند عدم التهيئة) |
| **المزامنة السحابية** | نسخ احتياطي واستعادة محلية بصيغة JSON فقط (`FossCloudLedgerSyncRepository`) | مزامنة لقطات **Cloud Firestore** اختيارية عند الطلب (`PlayCloudLedgerSyncRepository`) — بلا قياس عن بُعد في الخلفية |
| **محرك OCR على الجهاز** | **FOSS Local Row OCR** (`FossReceiptOcrEngine` — عتبة تدرج رمادي وإسقاط صفوف بـ Kotlin خالص) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — استدلال مدمج على الجهاز) |
| **الإعلانات والتحليلات** | **بلا إعلانات، بلا تحليلات، بلا متتبعات أعطال** | **بلا إعلانات، بلا تحليلات، بلا متتبعات أعطال** |
| **رايات البناء القابل لإعادة الإنتاج** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | AAB متوافق مع توقيع تطبيقات Play |

---

## البناء من الشفرة المصدرية

يتطلب **JDK 17** و**Android SDK 35** (`compileSdk = 35`، `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

لبناء ملف APK لإصدار مفتوح المصدر قابل لإعادة الإنتاج:

```bash
./gradlew assembleFossRelease
```

---

## مواضيع الاكتشاف على GitHub

مواضيع المستودع الموصى بها للاكتشاف العضوي:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## الرخصة

مرخّص بموجب [Apache License, Version 2.0](../../LICENSE).
