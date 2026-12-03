# SplitLedger

> **Photographiez vos reçus, touchez les articles pour partager et suivez vos budgets — 100 % hors ligne, sans pub ni compte.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**ID du paquet :** `io.appfactory.splitledger` · **Version :** `1.0.0` (`10000`) · **SDK :** `minSdk 26` / `targetSdk 35` · **Stack :** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## Identité Visuelle Swiss Utility

SplitLedger associe un système de design **Swiss Utility et Précision Bande de Reçu** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) à une lisibilité tabulaire à fort contraste :

| Mode Clair — Ivoire Reçu Thermique | Mode Sombre — Bande Grand Livre Graphite | Canevas Reçu Toucher pour Réclamer |
| :--- | :--- | :--- |
| Papier thermique chaud non blanchi (`#FAF9F5`) avec cartes blanches nettes (`#FFFFFF`), filets fins `1dp` (`#DDD9CE`) et encre carbone (`#121417`). | Canevas graphite carbone profond (`#121417`) avec surfaces ardoise (`#1A1D22`) et encre ivoire chaude (`#F5F4EE`). | Bords dentelés `8dp` en Compose `Canvas`, cadres OCR normalisés, anneaux Cobalt Électrique (`#0052FF` / `#6B9EFF`) et badges directionnels (`+` / `→` / `✓` / `!`). |

- **Duo Typographique** : **IBM Plex Sans** pour les titres et libellés du grand livre + **JetBrains Mono** (chiffres tabulaires `tnum`) pour chaque prix, ligne de taxe/pourboire, taux de change et écart de solde.
- **Palette Dynamique Material You** : Utilise par défaut la palette Swiss Utility de SplitLedger, avec une option **Palette dynamique Material You** dans Paramètres pour les couleurs issues du fond d'écran sous Android 12+.
- **Micro-Interactions Tactiles** : Retour haptique net `TextHandleMove` lors de la réclamation d'articles et retour mécanique `LongPress` lors du règlement de soldes ou de l'export de cartes PNG.

---

## Super-Pouvoirs Natifs Android

- **Cible de Partage Android (`ACTION_SEND`)** : Partagez toute image de reçu (`image/*`) ou reçu PDF (`application/pdf`) directement depuis votre galerie, messagerie ou gestionnaire de fichiers vers le répartiteur SplitLedger.
- **Widget Redimensionnable Jetpack Glance (`SplitLedgerWidget`)** : Affiche le solde net du groupe actif, le nombre de virements en attente et le rythme budgétaire mensuel avec raccourcis en 1 geste vers **Scanner reçu** et **+ Dépense**.
- **Raccourcis d'Application Statiques (`shortcuts.xml`)** : Effectuez un appui long sur l'icône du lanceur pour accéder directement à **Scanner reçu**, **Ajouter dépense** ou **Régler**.

---

## Fonctions Gratuites vs. Pro Vision

SplitLedger intègre une architecture à deux niveaux sans facturation (`AppTier.FREE` / `AppTier.PRO` via `EntitlementRepository`, avec `BuildConfig.BILLING_ENABLED = false`). Basculez entre **Gratuit** et **Aperçu Pro** à tout moment dans **Paramètres** pour tester chaque flux localement.

| Capacité | Gratuit (Illimité) | Pro Vision (Sur l'appareil) |
| :--- | :---: | :---: |
| Dépenses de groupe et personnelles illimitées hors ligne (zéro plafond quotidien, zéro pub) | Oui | Oui |
| Simplification des dettes au nombre minimal de virements avec tampon **Régler** en 1 geste | Oui | Oui |
| Modes de partage Égal, Exact, Pourcentage et Parts | Oui | Oui |
| Répartition proportionnelle des taxes, frais de service et pourboires (arrondi au plus fort reste) | Oui | Oui |
| Pièces jointes photo manuelles + 4 reçus de démonstration réalistes | Oui | Oui |
| Barres mensuelles de budget (`Restaurants`, `Courses`, `Transport`, `Voyage`, `Maison`, `Déductibles`) | Oui | Oui |
| Export de cartes PNG, tableaux Markdown, feuilles CSV et sauvegardes JSON locales | Oui | Oui |
| OCR de reçus par article en 1 geste (`ML Kit v2` en `play` / segmentation par lignes en `foss`) | — | Oui |
| Calque visuel interactif **Toucher pour réclamer** avec taxes et pourboires en direct | — | Oui |
| Normalisation des commerçants sur l'appareil et classement fiscal déductible automatique | — | Oui |
| File de scanner par lot pour reçus de voyage et fiscaux | — | Oui |
| Table de change hors ligne de 32 devises avec ajustements locaux modifiables | — | Oui |
| Dossier imprimable consolidé multipage Voyages et Impôts en PDF + CSV | — | Oui |

---

## Matrice de Confidentialité (`foss` vs `play`)

SplitLedger isole proprement les dépendances de distribution sur deux product flavors Gradle sur la dimension `distribution` dans [`app/build.gradle.kts`](../../app/build.gradle.kts) :

| Dimension | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Permission `INTERNET`** | **Aucune** — zéro permission `INTERNET` dans le manifeste ; hors ligne par construction | Déclarée strictement dans `app/src/play/AndroidManifest.xml` pour la synchro facultative |
| **Compte et Connexion** | **Mode FOSS Hors Ligne** (`FossLocalAccountRepository`) — nom local uniquement | **Credential Manager + Google ID + Firebase Auth** facultatifs dans Paramètres (repli automatique vers Aperçu Local si non configuré) |
| **Synchronisation Cloud** | Sauvegarde et restauration JSON locales uniquement (`FossCloudLedgerSyncRepository`) | Synchro à la demande sur **Cloud Firestore** (`PlayCloudLedgerSyncRepository`) — zéro télémétrie en arrière-plan |
| **Moteur OCR sur l'Appareil** | **OCR Local par Lignes FOSS** (`FossReceiptOcrEngine` — seuillage en niveaux de gris et projection par lignes en Kotlin pur) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — inférence embarquée sur l'appareil) |
| **Publicités et Analytique** | **Zéro pub, zéro analytique, zéro suivi des plantages** | **Zéro pub, zéro analytique, zéro suivi des plantages** |
| **Drapeaux de Compilation Reproductible** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | AAB compatible avec Play App Signing |

---

## Compiler Depuis les Sources

Nécessite **JDK 17** et **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Pour compiler l'APK de sortie reproductible open source :

```bash
./gradlew assembleFossRelease
```

---

## Sujets de Découverte GitHub

Sujets recommandés pour la découverte organique du dépôt :

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## Licence

Sous licence [Apache License, Version 2.0](../../LICENSE).
