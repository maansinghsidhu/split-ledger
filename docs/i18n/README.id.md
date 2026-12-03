# SplitLedger

> **Potret struk, ketuk item untuk membagi, lacak anggaran — 100% offline tanpa iklan atau akun.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**ID Paket:** `io.appfactory.splitledger` · **Versi:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## Identitas Visual Swiss Utility

SplitLedger memadukan sistem desain **Swiss Utility & Presisi Pita Struk** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) dengan keterbacaan tabular berkontras tinggi:

| Mode Terang — Gading Kertas Struk Termal | Mode Gelap — Pita Buku Kas Grafit | Kanvas Struk Ketuk-untuk-Klaim |
| :--- | :--- | :--- |
| Kertas struk hangat tanpa pemutih (`#FAF9F5`) dengan kartu putih buku kas yang tajam (`#FFFFFF`), garis tipis `1dp` (`#DDD9CE`), dan tinta karbon (`#121417`). | Kanvas grafit karbon pekat (`#121417`) dengan permukaan buku kas slate (`#1A1D22`) dan tinta gading hangat (`#F5F4EE`). | Tepi pita struk bergerigi `8dp` dengan Compose `Canvas` kustom, kotak batas OCR ternormalisasi, cincin klaim Electric Cobalt (`#0052FF` / `#6B9EFF`), dan lencana semantik terarah (`+` / `→` / `✓` / `!`). |

- **Pasangan Tipografi**: **IBM Plex Sans** untuk judul dan label buku kas + **JetBrains Mono** (angka tabular `tnum`) untuk setiap harga, baris pajak/tip, nilai tukar, dan selisih saldo.
- **Palet Dinamis Material You**: Menggunakan palet Swiss Utility SplitLedger secara default, dengan opsi toggle **Palet Dinamis Material You** di Pengaturan untuk warna berbasis wallpaper Android 12+.
- **Interaksi Mikro Taktil**: Haptik `TextHandleMove` yang tegas saat mengklaim baris item dan umpan balik stempel mekanis `LongPress` saat melunasi saldo atau mengekspor kartu bagi PNG.

---

## Superpower Android Asli

- **Target Share Sheet Android (`ACTION_SEND`)**: Bagikan gambar struk (`image/*`) atau struk PDF (`application/pdf`) langsung dari galeri, aplikasi obrolan, atau pengelola file ke pembagi SplitLedger.
- **Widget Layar Utama Jetpack Glance Fleksibel (`SplitLedgerWidget`)**: Menampilkan saldo bersih grup aktif, jumlah transfer belum lunas, dan laju anggaran bulanan dengan aksi cepat 1-ketuk **Pindai Struk** dan **+ Pengeluaran**.
- **Pintasan Aplikasi Statis (`shortcuts.xml`)**: Tekan lama ikon peluncur untuk langsung melompat ke **Pindai Struk**, **Tambah Pengeluaran**, atau **Lunasi**.

---

## Fitur Gratis vs. Pro Vision

SplitLedger hadir dengan arsitektur dua tingkat tanpa penagihan (`AppTier.FREE` / `AppTier.PRO` melalui `EntitlementRepository`, dengan `BuildConfig.BILLING_ENABLED = false`). Beralih antara **Gratis** dan **Pratinjau Pro** kapan saja di **Pengaturan** untuk menguji setiap alur kerja secara lokal.

| Kemampuan | Gratis (Tak Terbatas) | Pro Vision (Di Perangkat) |
| :--- | :---: | :---: |
| Pengeluaran grup & pribadi offline tak terbatas (nol batas harian, nol iklan) | Ya | Ya |
| Penyederhanaan utang transfer minimum dengan stempel **Lunasi** 1-ketuk | Ya | Ya |
| Mode pembagian Sama Rata, Nominal Pasti, Persentase & Porsi | Ya | Ya |
| Alokasi pajak, biaya layanan & tip proporsional (pembulatan Largest Remainder) | Ya | Ya |
| Lampiran foto struk manual + 4 struk demo realistis | Ya | Ya |
| Bilah anggaran kategori bulanan (`Makan`, `Belanja Harian`, `Transportasi`, `Perjalanan`, `Rumah`, `Pengurang Pajak`) | Ya | Ya |
| Ekspor kartu bagi PNG, tabel Markdown, spreadsheet CSV & cadangan JSON lokal | Ya | Ya |
| OCR struk per item di perangkat 1-ketuk (`ML Kit v2` di `play` / segmentasi baris di `foss`) | — | Ya |
| Overlay struk visual interaktif **Ketuk-untuk-Klaim** dengan pajak & tip proporsional langsung | — | Ya |
| Normalisasi merchant di perangkat & kategorisasi otomatis pengurang pajak | — | Ya |
| Antrean pemindai perjalanan & pajak multi-struk massal | — | Ya |
| Tabel nilai tukar offline 32 mata uang dengan penggantian lokal yang dapat diedit | — | Ya |
| Bundel PDF + CSV Pajak & Perjalanan terpadu multi-halaman siap cetak | — | Ya |

---

## Matriks Privasi (`foss` vs `play`)

SplitLedger memisahkan dependensi distribusi secara bersih di dua product flavor Gradle pada dimensi `distribution` di [`app/build.gradle.kts`](../../app/build.gradle.kts):

| Dimensi | Flavor `foss` (F-Droid / IzzyOnDroid / GitHub) | Flavor `play` (Google Play) |
| :--- | :--- | :--- |
| **Izin `INTERNET`** | **Tidak ada** — nol izin `INTERNET` dalam manifes; offline secara mutlak | Dideklarasikan khusus di `app/src/play/AndroidManifest.xml` untuk sinkronisasi opsional |
| **Akun & Masuk** | **Mode FOSS Offline** (`FossLocalAccountRepository`) — hanya nama tampilan lokal | Opsional **Credential Manager + Google ID + Firebase Auth** di Pengaturan (otomatis jatuh ke Pratinjau Lokal bila belum dikonfigurasi) |
| **Sinkronisasi Cloud** | Hanya cadangan & pemulihan JSON lokal (`FossCloudLedgerSyncRepository`) | Sinkronisasi snapshot **Cloud Firestore** opsional sesuai permintaan (`PlayCloudLedgerSyncRepository`) — nol telemetri latar belakang |
| **Mesin OCR Di Perangkat** | **OCR Baris Lokal FOSS** (`FossReceiptOcrEngine` — thresholding grayscale & proyeksi baris murni Kotlin) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — inferensi di perangkat yang dibundel) |
| **Iklan & Analitik** | **Nol iklan, nol analitik, nol pelacak kerusakan** | **Nol iklan, nol analitik, nol pelacak kerusakan** |
| **Flag Build Reproducible** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | AAB kompatibel dengan Play App Signing |

---

## Bangun Dari Sumber

Memerlukan **JDK 17** dan **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Untuk membangun APK rilis sumber terbuka yang reproducible:

```bash
./gradlew assembleFossRelease
```

---

## Topik Penemuan GitHub

Topik repositori yang direkomendasikan untuk penemuan organik:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## Lisensi

Dilisensikan di bawah [Apache License, Version 2.0](../../LICENSE).
