# SplitLedger

> **रसीदें स्कैन करें, आइटम बांटने को टैप करें, बजट ट्रैक करें — शून्य विज्ञापन या खाते के साथ 100% ऑफ़लाइन।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**पैकेज ID:** `io.appfactory.splitledger` · **संस्करण:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **स्टैक:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## स्विस यूटिलिटी विज़ुअल पहचान

SplitLedger **स्विस यूटिलिटी और रसीद-टेप परिशुद्धता** डिज़ाइन सिस्टम ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) को उच्च-कंट्रास्ट तालिकाबद्ध पठनीयता के साथ जोड़ता है:

| लाइट मोड — थर्मल रसीद आइवरी | डार्क मोड — ग्रेफ़ाइट लेजर टेप | टैप-टू-क्लेम रसीद कैनवास |
| :--- | :--- | :--- |
| गर्म अनब्लीच्ड रसीद पेपर (`#FAF9F5`) के साथ स्पष्ट लेजर सफ़ेद कार्ड (`#FFFFFF`), `1dp` हेयरलाइन नियम (`#DDD9CE`), और कार्बन स्याही (`#121417`)। | गहरा कार्बन ग्रेफ़ाइट (`#121417`) कैनवास, स्लेट लेजर सतहें (`#1A1D22`), और गर्म आइवरी स्याही (`#F5F4EE`)। | कस्टम Compose `Canvas` दाँतेदार `8dp` रसीद टेप किनारे, सामान्यीकृत OCR बाउंडिंग बॉक्स, इलेक्ट्रिक कोबाल्ट (`#0052FF` / `#6B9EFF`) क्लेम रिंग, और दिशात्मक सिमेंटिक बैज (`+` / `→` / `✓` / `!`)। |

- **टाइपोग्राफ़ी युग्मन**: शीर्षकों और लेजर लेबल के लिए **IBM Plex Sans** + प्रत्येक कीमत, टैक्स/टिप पंक्ति, विनिमय दर और शेष अंतर के लिए **JetBrains Mono** (`tnum` तालिकाबद्ध अंक)।
- **Material You डायनामिक पैलेट**: डिफ़ॉल्ट रूप से SplitLedger के स्विस यूटिलिटी पैलेट का उपयोग करता है, साथ ही Android 12+ वॉलपेपर-आधारित रंगों के लिए सेटिंग्स में एक वैकल्पिक **Material You डायनामिक पैलेट** टॉगल है।
- **स्पर्शनीय सूक्ष्म-अंतःक्रियाएं**: लाइन आइटम क्लेम करते समय स्पष्ट `TextHandleMove` हैप्टिक्स और बकाया निपटाने या PNG विभाजन कार्ड निर्यात करने पर `LongPress` यांत्रिक स्टाम्प फ़ीडबैक।

---

## मूल Android सुपरपावर

- **Android शेयर शीट लक्ष्य (`ACTION_SEND`)**: किसी भी रसीद छवि (`image/*`) या PDF रसीद (`application/pdf`) को सीधे अपने कैमरा रोल, चैट ऐप या फ़ाइल मैनेजर से SplitLedger के स्प्लिटर में साझा करें।
- **आकार बदलने योग्य Jetpack Glance होम स्क्रीन विजेट (`SplitLedgerWidget`)**: 1-टैप **रसीद स्कैन** और **+ खर्च** लॉन्च क्रियाओं के साथ आपका सक्रिय समूह शुद्ध शेष, अनिपटित लेनदेन गिनती और मासिक बजट गति दिखाता है।
- **स्थिर ऐप शॉर्टकट (`shortcuts.xml`)**: सीधे **रसीद स्कैन**, **खर्च जोड़ें**, या **हिसाब चुकाएं** पर जाने के लिए लॉन्चर आइकन को दबाकर रखें।

---

## मुफ़्त बनाम Pro Vision सुविधाएं

SplitLedger शून्य-बिलिंग दो-स्तरीय आर्किटेक्चर (`EntitlementRepository` के माध्यम से `AppTier.FREE` / `AppTier.PRO`, `BuildConfig.BILLING_ENABLED = false` के साथ) के साथ आता है। स्थानीय रूप से प्रत्येक कार्यप्रवाह का परीक्षण करने के लिए **सेटिंग्स** में कभी भी **मुफ़्त** और **Pro पूर्वावलोकन** के बीच स्विच करें।

| क्षमता | मुफ़्त (असीमित) | Pro Vision (ऑन-डिवाइस) |
| :--- | :---: | :---: |
| असीमित ऑफ़लाइन समूह और व्यक्तिगत खर्च (शून्य दैनिक सीमा, शून्य विज्ञापन) | हाँ | हाँ |
| 1-टैप **निपटाएं** स्टाम्प के साथ न्यूनतम-लेनदेन कर्ज़ सरलीकरण | हाँ | हाँ |
| बराबर, सटीक राशि, प्रतिशत और हिस्से विभाजन विधियां | हाँ | हाँ |
| आनुपातिक टैक्स, सेवा शुल्क और टिप आवंटन (Largest Remainder राउंडिंग) | हाँ | हाँ |
| मैनुअल रसीद फ़ोटो संलग्नक + 4 यथार्थवादी डेमो रसीदें | हाँ | हाँ |
| मासिक श्रेणी बजट बार (`भोजन`, `किराना`, `यातायात`, `यात्रा`, `घर`, `टैक्स-कटौती योग्य`) | हाँ | हाँ |
| PNG विभाजन कार्ड, Markdown तालिका, CSV स्प्रेडशीट और स्थानीय JSON बैकअप निर्यात | हाँ | हाँ |
| 1-टैप ऑन-डिवाइस आइटम-वार रसीद OCR (`play` में `ML Kit v2` / `foss` में पंक्ति विभाजन) | — | हाँ |
| लाइव आनुपातिक टैक्स व टिप के साथ इंटरैक्टिव **टैप-टू-क्लेम** विज़ुअल रसीद ओवरले | — | हाँ |
| ऑन-डिवाइस मर्चेंट नाम सुधार और स्वचालित टैक्स-कटौती योग्य वर्गीकरण | — | हाँ |
| बैच मल्टी-रसीद यात्रा और टैक्स स्कैनर कतार | — | हाँ |
| स्थानीय रूप से संपादन योग्य कस्टम दरों के साथ 32-मुद्रा ऑफ़लाइन विनिमय दर तालिका | — | हाँ |
| समेकित बहु-पृष्ठ प्रिंट योग्य टैक्स और यात्रा PDF + CSV बंडल | — | हाँ |

---

## गोपनीयता मैट्रिक्स (`foss` बनाम `play`)

SplitLedger [`app/build.gradle.kts`](../../app/build.gradle.kts) में `distribution` आयाम पर दो Gradle प्रोडक्ट फ़्लेवर में वितरण निर्भरताओं को स्पष्ट रूप से अलग रखता है:

| आयाम | `foss` फ़्लेवर (F-Droid / IzzyOnDroid / GitHub) | `play` फ़्लेवर (Google Play) |
| :--- | :--- | :--- |
| **`INTERNET` अनुमति** | **कोई नहीं** — मैनिफ़ेस्ट में शून्य `INTERNET` अनुमति; प्रवर्तन द्वारा ऑफ़लाइन | वैकल्पिक सिंक के लिए केवल `app/src/play/AndroidManifest.xml` में घोषित |
| **खाता और साइन-इन** | **ऑफ़लाइन FOSS मोड** (`FossLocalAccountRepository`) — केवल स्थानीय प्रदर्शन नाम | सेटिंग्स में वैकल्पिक **Credential Manager + Google ID + Firebase Auth** (कॉन्फ़िगर न होने पर स्वतः लोकल पूर्वावलोकन पर लौटता है) |
| **क्लाउड सिंक** | केवल स्थानीय JSON बैकअप और पुनर्स्थापना (`FossCloudLedgerSyncRepository`) | वैकल्पिक ऑन-डिमांड **Cloud Firestore** स्नैपशॉट सिंक (`PlayCloudLedgerSyncRepository`) — शून्य पृष्ठभूमि टेलीमेट्री |
| **ऑन-डिवाइस OCR इंजन** | **FOSS लोकल रो OCR** (`FossReceiptOcrEngine` — शुद्ध Kotlin ग्रेस्केल थ्रेशोल्डिंग और रो प्रोजेक्शन) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — बंडल किया गया ऑन-डिवाइस अनुमान) |
| **विज्ञापन और एनालिटिक्स** | **शून्य विज्ञापन, शून्य एनालिटिक्स, शून्य क्रैश ट्रैकर** | **शून्य विज्ञापन, शून्य एनालिटिक्स, शून्य क्रैश ट्रैकर** |
| **पुनरुत्पादनीय बिल्ड फ़्लैग** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | Play App Signing संगत AAB |

---

## स्रोत से निर्माण करें

इसके लिए **JDK 17** और **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`) आवश्यक हैं।

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

पुनरुत्पादनीय ओपन-सोर्स रिलीज़ APK बनाने के लिए:

```bash
./gradlew assembleFossRelease
```

---

## GitHub खोज विषय

ऑर्गेनिक खोज के लिए अनुशंसित रिपॉजिटरी विषय:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## लाइसेंस

[Apache License, Version 2.0](../../LICENSE) के अंतर्गत लाइसेंस प्राप्त।
