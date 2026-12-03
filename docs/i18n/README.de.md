# SplitLedger

> **Belege fotografieren, Posten antippen zum Teilen, Budgets verfolgen — 100 % offline, ohne Werbung oder Kontozwang.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**Paket-ID:** `io.appfactory.splitledger` · **Version:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## Visuelle Identität im Swiss-Utility-Stil

SplitLedger verbindet ein Designsystem im Stil **Swiss Utility & Bonstreifen-Präzision** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) mit maximaler tabellarischer Lesbarkeit:

| Heller Modus — Thermopapier Elfenbein | Dunkler Modus — Graphit-Kassenband | Tippen-zum-Zuweisen-Belegfläche |
| :--- | :--- | :--- |
| Warmes ungebleichtes Bonpapier (`#FAF9F5`) mit klaren weißen Karten (`#FFFFFF`), `1dp`-Haarlinien (`#DDD9CE`) und Tiefschwarz (`#121417`). | Tiefer Karbongraphit (`#121417`) mit Schieferflächen (`#1A1D22`) und warmer Elfenbeinschrift (`#F5F4EE`). | Eigene Compose-`Canvas` mit gezackten `8dp`-Bonkanten, normalisierten OCR-Rahmen, Electric-Cobalt-Auswahlringen (`#0052FF` / `#6B9EFF`) und Richtungsabzeichen (`+` / `→` / `✓` / `!`). |

- **Typografie-Paarung**: **IBM Plex Sans** für Überschriften und Beschriftungen + **JetBrains Mono** (`tnum`-Tabellenziffern) für jeden Preis, Steuer-/Trinkgeldposten, Wechselkurs und Saldo.
- **Material You Dynamische Palette**: Nutzt standardmäßig die Swiss-Utility-Farben von SplitLedger und bietet in den Einstellungen optional eine **Material You Dynamische Palette** ab Android 12+.
- **Taktile Mikro-Interaktionen**: Präzise `TextHandleMove`-Haptik beim Zuweisen einzelner Posten und mechanisches `LongPress`-Stempelfeedback beim Begleichen von Salden oder Exportieren von PNG-Karten.

---

## Native Android-Stärken

- **Android Share-Sheet-Ziel (`ACTION_SEND`)**: Teile beliebige Belegfotos (`image/*`) oder PDF-Belege (`application/pdf`) direkt aus Galerie, Chat-App oder Dateimanager in den Splitter von SplitLedger.
- **Größenveränderliches Jetpack Glance Startbildschirm-Widget (`SplitLedgerWidget`)**: Zeigt den aktuellen Netto-Gruppensaldo, offene Überweisungen und das Monatsbudget mit 1-Tipp-Aktionen für **Beleg scannen** und **+ Ausgabe**.
- **Statische App-Shortcuts (`shortcuts.xml`)**: Über langes Drücken auf das App-Symbol direkt zu **Beleg scannen**, **Ausgabe** oder **Begleichen** springen.

---

## Funktionen: Free vs. Pro Vision

SplitLedger nutzt eine abrechnungsfreie Zwei-Stufen-Architektur (`AppTier.FREE` / `AppTier.PRO` über `EntitlementRepository`, mit `BuildConfig.BILLING_ENABLED = false`). Wechsle in den **Einstellungen** jederzeit zwischen **Free** und **Pro-Vorschau**, um jeden Ablauf lokal zu testen.

| Funktion | Free (Unbegrenzt) | Pro Vision (Auf dem Gerät) |
| :--- | :---: | :---: |
| Unbegrenzte Offline-Gruppen- & Privatausgaben (ohne Tageslimits, ohne Werbung) | Ja | Ja |
| Minimale Ausgleichszahlungen mit 1-Tipp-Stempel **Begleichen** | Ja | Ja |
| Aufteilungsmodi: Gleich, Exakt, Prozent & Anteile | Ja | Ja |
| Proportionale Steuer-, Service- & Trinkgeldverteilung (Largest-Remainder-Rundung) | Ja | Ja |
| Manuelle Belegfoto-Anhänge + 4 realistische Demobelege | Ja | Ja |
| Monatliche Kategorie-Budgetbalken (`Essen`, `Lebensmittel`, `Verkehr`, `Reise`, `Wohnen`, `Steuerlich absetzbar`) | Ja | Ja |
| Export von PNG-Karten, Markdown-Tabellen, CSV-Dateien & lokalen JSON-Backups | Ja | Ja |
| 1-Tipp-Einzelposten-OCR auf dem Gerät (`ML Kit v2` in `play` / Zeilensegmentierung in `foss`) | — | Ja |
| Interaktives **Tippen-zum-Zuweisen**-Belegoverlay mit proportionaler Live-Steuer & -Trinkgeld | — | Ja |
| Lokale Händler-Normalisierung & automatische Steuer-Kategorisierung | — | Ja |
| Stapel-Scanner-Warteschlange für Reise- & Steuerbelege | — | Ja |
| Offline-Wechselkurstabelle für 32 Währungen mit lokal bearbeitbaren Kursen | — | Ja |
| Konsolidiertes mehrseitiges PDF- & CSV-Steuer-/Reisepaket | — | Ja |

---

## Datenschutz-Matrix (`foss` vs. `play`)

SplitLedger trennt Distributionsabhängigkeiten sauber über zwei Gradle-Product-Flavors in der Dimension `distribution` in [`app/build.gradle.kts`](../../app/build.gradle.kts):

| Bereich | `foss`-Flavor (F-Droid / IzzyOnDroid / GitHub) | `play`-Flavor (Google Play) |
| :--- | :--- | :--- |
| **`INTERNET`-Berechtigung** | **Keine** — null `INTERNET`-Berechtigung im Manifest; technisch offline erzwungen | Ausschließlich in `app/src/play/AndroidManifest.xml` für optionalen Sync deklariert |
| **Konto & Anmeldung** | **Offline-FOSS-Modus** (`FossLocalAccountRepository`) — nur lokaler Anzeigename | Optional **Credential Manager + Google ID + Firebase Auth** in den Einstellungen (fällt ohne Konfiguration auf lokale Vorschau zurück) |
| **Cloud-Sync** | Nur lokaler JSON-Export & -Import (`FossCloudLedgerSyncRepository`) | Optionaler manueller **Cloud Firestore**-Snapshot-Sync (`PlayCloudLedgerSyncRepository`) — null Hintergrund-Telemetrie |
| **Lokale OCR-Engine** | **FOSS-Zeilen-OCR** (`FossReceiptOcrEngine` — reines Kotlin mit Graustufen-Schwellwert & Zeilenprojektion) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — gebündelte lokale Inferenz) |
| **Werbung & Analysen** | **Null Werbung, null Analysen, null Crash-Tracker** | **Null Werbung, null Analysen, null Crash-Tracker** |
| **Reproduzierbare Build-Flags** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | Play-App-Signing-kompatibles AAB |

---

## Aus dem Quellcode kompilieren

Erfordert **JDK 17** und **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

So erstellst du die reproduzierbare Open-Source-Release-APK:

```bash
./gradlew assembleFossRelease
```

---

## GitHub-Themen für die Auffindbarkeit

Empfohlene Repository-Topics für organisches Auffinden:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## Lizenz

Lizenziert unter der [Apache License, Version 2.0](../../LICENSE).
