# SplitLedger — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-02 · **ID Paket:** `io.appfactory.splitledger`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Penyimpanan Buku Kas Lokal-Utama
Grup pengeluaran, saldo anggota, riwayat pelunasan, anggaran kategori bulanan, dan penggantian mata uang kustom Anda disimpan **100% secara lokal** di basis data perangkat Anda. SplitLedger langsung bekerja tanpa wajib daftar atau pembuatan akun.

## 2. Pemindaian Struk Di Perangkat (`Kamera`, `Galeri`, `PDF`)
Gambar struk dan PDF yang Anda potret atau bagikan ke SplitLedger diproses **100% di perangkat Anda** untuk mengekstrak baris item, pajak, biaya layanan, dan tip. Foto struk tidak pernah meninggalkan ponsel Anda untuk pemrosesan OCR, dan file cache ekspor atau impor bersama sementara dapat dihapus kapan saja dari **Pengaturan**.

## 3. Nol Iklan & Nol Pelacak
SplitLedger tidak mengandung **SDK iklan**, **analitik perilaku**, maupun **pustaka pelacakan pihak ketiga** pada kedua edisi.

## 4. Mode Offline Sumber Terbuka (Flavor `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) mendeklarasikan **nol izin `INTERNET`**. Semua buku kas, lampiran struk, dan cadangan JSON/CSV tetap tersimpan eksklusif di penyimpanan perangkat lokal.

## 5. Cadangan Cloud Opsional & Penghapusan Akun (Flavor `play`)
Login akun sepenuhnya opsional. Jika Anda memilih masuk dengan Google atau Email/Kata Sandi di build Google Play, SplitLedger menyimpan snapshot cadangan JSON terisolasi di tenant Firebase khusus (`split-ledger-ewli6`) dan basis data Firestore (`split-ledger`) semata-mata untuk akun Anda. Anda dapat keluar dengan satu ketukan atau menghapus akun cloud beserta cadangannya secara permanen kapan saja dari **Pengaturan** (sambil tetap menjaga buku kas offline lokal Anda tetap utuh).

## 6. Portabilitas Data & Penafian Informasi
Anda memegang kendali penuh atas catatan Anda setiap saat:
- Ekspor cadangan JSON lengkap atau laporan pengeluaran CSV/PDF langsung dari **Pengaturan** atau **Anggaran & Brankas**.
- Pulihkan dari cadangan JSON portabel kapan saja.
- Nilai tukar offline adalah perkiraan bawaan yang dapat Anda ubah secara lokal per perjalanan; paket PDF dan CSV yang diekspor adalah catatan organisasi dan bukan nasihat pajak resmi. Selalu periksa ulang total struk yang dipindai sebelum melunasi pembayaran.
