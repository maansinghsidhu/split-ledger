# SplitLedger

> **Fiş çekin, kalemlere dokunarak bölüşün, bütçeleri takip edin — reklamsız ve hesapsız %100 çevrimdışı.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**Paket Kimliği:** `io.appfactory.splitledger` · **Sürüm:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Teknoloji:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## İsviçre Yardımcı (Swiss Utility) Görsel Kimliği

SplitLedger, **Swiss Utility ve Fiş Şeridi Hassasiyeti** tasarım sistemini ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) yüksek kontrastlı tablosal okunabilirlikle birleştirir:

| Açık Mod — Termal Fiş Fildişi | Koyu Mod — Grafit Defter Şeridi | Dokun-Seç Fiş Tuvali |
| :--- | :--- | :--- |
| Ağartılmamış sıcak fiş kağıdı (`#FAF9F5`), net beyaz defter kartları (`#FFFFFF`), `1dp` ince çizgiler (`#DDD9CE`) ve karbon mürekkebi (`#121417`). | Derin karbon grafit (`#121417`) zemin, arduvaz defter yüzeyleri (`#1A1D22`) ve sıcak fildişi yazı (`#F5F4EE`). | Özel Compose `Canvas` tırtıklı `8dp` fiş kenarları, normalize edilmiş OCR kutuları, Electric Cobalt (`#0052FF` / `#6B9EFF`) seçim halkaları ve yönlü rozetler (`+` / `→` / `✓` / `!`). |

- **Tipografi Eşleşmesi**: Başlıklar ve defter etiketleri için **IBM Plex Sans** + her fiyat, vergi/bahşiş satırı, döviz kuru ve bakiye farkı için **JetBrains Mono** (`tnum` tablo rakamları).
- **Material You Dinamik Palet**: Varsayılan olarak SplitLedger'ın Swiss Utility paletini kullanır; Ayarlar'da Android 12+ duvar kağıdından türetilen renkler için isteğe bağlı **Material You Dinamik Palet** anahtarı sunar.
- **Dokunsal Mikro Etkileşimler**: Kalem seçerken net `TextHandleMove` dokunsal tepkisi; hesap kapatırken veya PNG bölüşüm kartı dışa aktarırken mekanik `LongPress` damga hissi.

---

## Yerel Android Süper Güçleri

- **Android Paylaşım Sayfası Hedefi (`ACTION_SEND`)**: Herhangi bir fiş görselini (`image/*`) veya PDF fişini (`application/pdf`) doğrudan fotoğraf galerinizden, sohbet uygulamanızdan ya da dosya yöneticinizden SplitLedger bölücüsüne paylaşın.
- **Boyutlandırılabilir Jetpack Glance Ana Ekran Widget'ı (`SplitLedgerWidget`)**: Aktif grup net bakiyesini, kapanmamış transfer sayısını ve aylık bütçe hızını tek dokunuşlu **Fiş Tara** ve **+ Harcama** kısayollarıyla gösterir.
- **Statik Uygulama Kısayolları (`shortcuts.xml`)**: Doğrudan **Fiş Tara**, **Harcama Ekle** veya **Hesaplaş** ekranlarına atlamak için başlatıcı simgesine uzun basın.

---

## Ücretsiz vs. Pro Vision Özellikleri

SplitLedger, faturalandırmasız iki katmanlı bir mimariyle gelir (`EntitlementRepository` üzerinden `AppTier.FREE` / `AppTier.PRO`, `BuildConfig.BILLING_ENABLED = false`). Her iş akışını yerel olarak test etmek için **Ayarlar** bölümünden istediğiniz zaman **Ücretsiz** ve **Pro Önizleme** arasında geçiş yapabilirsiniz.

| Özellik | Ücretsiz (Sınırsız) | Pro Vision (Cihaz İçi) |
| :--- | :---: | :---: |
| Sınırsız çevrimdışı grup ve kişisel harcamalar (günlük limit yok, reklam yok) | Evet | Evet |
| Tek dokunuş **Kapat** damgalı en az transferle borç sadeleştirme | Evet | Evet |
| Eşit, Tam Tutar, Yüzde ve Pay bölüşüm yöntemleri | Evet | Evet |
| Orantılı vergi, servis ücreti ve bahşiş dağıtımı (En Büyük Kalan yuvarlaması) | Evet | Evet |
| Manuel fiş fotoğrafı ekleme + 4 gerçekçi demo fiş | Evet | Evet |
| Aylık kategori bütçe çubukları (`Yeme İçme`, `Market`, `Ulaşım`, `Seyahat`, `Ev`, `Vergiden Düşülebilir`) | Evet | Evet |
| PNG bölüşüm kartı, Markdown tablosu, CSV dosyası ve yerel JSON yedeği dışa aktarma | Evet | Evet |
| Cihaz içi tek dokunuş kalem bazlı fiş OCR (`play` sürümünde `ML Kit v2` / `foss` sürümünde satır bölümleme) | — | Evet |
| Canlı orantılı vergi ve bahşiş güncellemeli etkileşimli **Dokun-Seç** görsel fiş katmanı | — | Evet |
| Cihaz içi işyeri adı düzenleme ve otomatik vergiden düşülebilir sınıflandırma | — | Evet |
| Toplu çoklu fiş seyahat ve vergi tarama kuyruğu | — | Evet |
| Yerel olarak düzenlenebilir kurlarla 32 para birimli çevrimdışı döviz kuru tablosu | — | Evet |
| Birleştirilmiş çok sayfalı yazdırılabilir Vergi & Seyahat PDF + CSV paketi | — | Evet |

---

## Gizlilik Matrisi (`foss` vs `play`)

SplitLedger, [`app/build.gradle.kts`](../../app/build.gradle.kts) içindeki `distribution` boyutunda iki Gradle product flavor arasında dağıtım bağımlılıklarını temiz bir şekilde ayırır:

| Boyut | `foss` Sürümü (F-Droid / IzzyOnDroid / GitHub) | `play` Sürümü (Google Play) |
| :--- | :--- | :--- |
| **`INTERNET` İzni** | **Yok** — manifestte sıfır `INTERNET` izni; teknik olarak çevrimdışı | Yalnızca isteğe bağlı eşitleme için `app/src/play/AndroidManifest.xml` içinde tanımlı |
| **Hesap ve Giriş** | **Çevrimdışı FOSS Modu** (`FossLocalAccountRepository`) — yalnızca yerel görünen ad | Ayarlar'da isteğe bağlı **Credential Manager + Google ID + Firebase Auth** (yapılandırılmadığında Yerel Önizlemeye düşer) |
| **Bulut Eşitleme** | Yalnızca yerel JSON yedekleme ve geri yükleme (`FossCloudLedgerSyncRepository`) | İsteğe bağlı anlık **Cloud Firestore** yedek eşitlemesi (`PlayCloudLedgerSyncRepository`) — sıfır arka plan telemetrisi |
| **Cihaz İçi OCR Motoru** | **FOSS Yerel Satır OCR** (`FossReceiptOcrEngine` — saf Kotlin gri tonlama eşikleme ve satır izdüşümü) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — gömülü cihaz içi çıkarım) |
| **Reklam ve Analiz** | **Sıfır reklam, sıfır analiz, sıfır çökme izleyicisi** | **Sıfır reklam, sıfır analiz, sıfır çökme izleyicisi** |
| **Tekrarlanabilir Derleme Bayrakları** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | Play App Signing uyumlu AAB |

---

## Kaynak Koddan Derleme

**JDK 17** ve **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`) gerektirir.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Tekrarlanabilir açık kaynak sürüm APK'sını derlemek için:

```bash
./gradlew assembleFossRelease
```

---

## GitHub Keşif Etiketleri

Organik keşif için önerilen depo etiketleri:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## Lisans

[Apache License, Version 2.0](../../LICENSE) kapsamında lisanslanmıştır.
