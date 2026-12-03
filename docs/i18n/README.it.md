# SplitLedger

> **Scatta scontrini, tocca le voci per dividere, monitora i budget — 100% offline, senza pubblicità né account obbligatori.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**ID pacchetto:** `io.appfactory.splitledger` · **Versione:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## Identità Visiva Swiss Utility

SplitLedger unisce un sistema di design **Swiss Utility e precisione da scontrino** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) con la massima leggibilità tabellare:

| Modalità Chiara — Carta Termica Avorio | Modalità Scura — Nastro Grafite | Area Scontrino Tocca-e-Assegna |
| :--- | :--- | :--- |
| Carta termica calda non sbiancata (`#FAF9F5`) con schede bianche nitide (`#FFFFFF`), linee sottili da `1dp` (`#DDD9CE`) e inchiostro carbone (`#121417`). | Sfondo grafite carbone profondo (`#121417`) con superfici ardesia (`#1A1D22`) e inchiostro avorio caldo (`#F5F4EE`). | `Canvas` Compose personalizzato con bordi seghettati da `8dp`, riquadri OCR normalizzati, anelli di selezione Electric Cobalt (`#0052FF` / `#6B9EFF`) e badge direzionali (`+` / `→` / `✓` / `!`). |

- **Abbinamento Tipografico**: **IBM Plex Sans** per intestazioni ed etichette + **JetBrains Mono** (cifre tabellari `tnum`) per ogni prezzo, riga di tasse/mancia, tasso di cambio e saldo.
- **Tavolozza Dinamica Material You**: Adotta per impostazione predefinita i colori Swiss Utility di SplitLedger, con opzione attivabile **Tavolozza dinamica Material You** nelle Impostazioni per i colori dallo sfondo su Android 12+.
- **Micro-interazioni Tattili**: Feedback aptico `TextHandleMove` quando si assegnano singole voci e risposta meccanica a timbro `LongPress` quando si saldano i conti o si esportano schede PNG.

---

## Superpoteri Nativi Android

- **Destinazione Share Sheet Android (`ACTION_SEND`)**: Condividi qualsiasi foto di ricevuta (`image/*`) o PDF (`application/pdf`) dalla galleria, dalle chat o dal file manager direttamente nel divisore di SplitLedger.
- **Widget Home Ridimensionabile Jetpack Glance (`SplitLedgerWidget`)**: Mostra il saldo netto del gruppo attivo, il numero di trasferimenti in sospeso e l'andamento del budget mensile con azioni rapide a 1 tocco **Scansiona ricevuta** e **+ Spesa**.
- **Scorciatoie App Statiche (`shortcuts.xml`)**: Tieni premuta l'icona di avvio per aprire subito **Scansiona ricevuta**, **Aggiungi spesa** o **Salda conti**.

---

## Funzionalità: Free vs. Pro Vision

SplitLedger utilizza un'architettura a due livelli senza fatturazione attiva (`AppTier.FREE` / `AppTier.PRO` tramite `EntitlementRepository`, con `BuildConfig.BILLING_ENABLED = false`). Passa tra **Free** e **Anteprima Pro** in qualsiasi momento dalle **Impostazioni** per provare localmente ogni flusso.

| Funzionalità | Free (Illimitato) | Pro Vision (Sul Dispositivo) |
| :--- | :---: | :---: |
| Spese offline illimitate personali e di gruppo (zero limiti giornalieri, zero annunci) | Sì | Sì |
| Semplificazione debiti con trasferimenti minimi e timbro **Salda** a 1 tocco | Sì | Sì |
| Modalità di divisione Equa, Esatta, Percentuale e a Quote | Sì | Sì |
| Ripartizione proporzionale di tasse, servizio e mancia (arrotondamento Largest Remainder) | Sì | Sì |
| Allegati foto manuali + 4 ricevute demo realistiche | Sì | Sì |
| Barre budget mensili (`Ristoranti`, `Spesa`, `Trasporti`, `Viaggi`, `Casa`, `Deducibili`) | Sì | Sì |
| Esportazione schede PNG, tabelle Markdown, fogli CSV e backup JSON locali | Sì | Sì |
| OCR ricevute voce per voce a 1 tocco sul dispositivo (`ML Kit v2` in `play` / segmentazione righe in `foss`) | — | Sì |
| Overlay visivo interattivo **Tocca-e-Assegna** con aggiornamento proporzionale live di tasse e mancia | — | Sì |
| Normalizzazione esercenti su dispositivo e classificazione automatica spese deducibili | — | Sì |
| Coda scanner batch multi-ricevuta per viaggi e contabilità | — | Sì |
| Tabella cambi offline per 32 valute con tassi personalizzabili localmente | — | Sì |
| Pacchetto consolidato multipagina PDF + CSV per viaggi e fisco | — | Sì |

---

## Matrice Privacy (`foss` vs `play`)

SplitLedger isola in modo pulito le dipendenze di distribuzione tra due product flavor di Gradle nella dimensione `distribution` in [`app/build.gradle.kts`](../../app/build.gradle.kts):

| Aspetto | Flavor `foss` (F-Droid / IzzyOnDroid / GitHub) | Flavor `play` (Google Play) |
| :--- | :--- | :--- |
| **Permesso `INTERNET`** | **Nessuno** — zero permessi `INTERNET` nel manifest; offline per progettazione | Dichiarato solo in `app/src/play/AndroidManifest.xml` per la sincronizzazione opzionale |
| **Account e Accesso** | **Modalità FOSS Offline** (`FossLocalAccountRepository`) — solo nome locale | Opzionale **Credential Manager + Google ID + Firebase Auth** nelle Impostazioni (fallback automatico su Anteprima Locale se non configurato) |
| **Sync Cloud** | Solo backup e ripristino JSON locale (`FossCloudLedgerSyncRepository`) | Sync snapshot on-demand opzionale su **Cloud Firestore** (`PlayCloudLedgerSyncRepository`) — zero telemetria in background |
| **Motore OCR Locale** | **OCR a righe FOSS** (`FossReceiptOcrEngine` — sogliatura in scala di grigi e proiezione righe in puro Kotlin) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — inferenza locale inclusa) |
| **Pubblicità e Analisi** | **Zero annunci, zero analisi, zero crash tracker** | **Zero annunci, zero analisi, zero crash tracker** |
| **Flag Build Riproducibili** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | AAB compatibile con Play App Signing |

---

## Compilazione da Sorgente

Richiede **JDK 17** e **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Per compilare l'APK release open-source riproducibile:

```bash
./gradlew assembleFossRelease
```

---

## Argomenti GitHub per la Scoperta Organica

Argomenti consigliati per il repository:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## Licenza

Rilasciato sotto [Apache License, Version 2.0](../../LICENSE).
