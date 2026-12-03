# SplitLedger — Politique de Confidentialité

**Dernière mise à jour :** 2026-12-02 · **ID du paquet :** `io.appfactory.splitledger`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Stockage Local Prioritaire
Vos groupes de dépenses, soldes des membres, historiques de règlements, budgets mensuels par catégorie et taux de change personnalisés sont stockés **100 % localement** dans la base de données de votre appareil. SplitLedger fonctionne immédiatement sans inscription ni création de compte obligatoire.

## 2. Numérisation des Reçus sur l'Appareil (`Caméra`, `Galerie`, `PDF`)
Les images de reçus et fichiers PDF que vous capturez ou partagez dans SplitLedger sont traités **100 % sur votre appareil** pour extraire les lignes d'articles, taxes, frais de service et pourboires. Les photos de reçus ne quittent jamais votre téléphone pour le traitement OCR, et les fichiers temporaires d'import partagé ou de cache d'exportation peuvent être effacés à tout moment depuis **Paramètres**.

## 3. Zéro Publicité et Zéro Traceur
SplitLedger ne contient **aucun SDK publicitaire**, **aucune analytique comportementale** et **aucune bibliothèque de suivi tierce** dans aucune de ses éditions.

## 4. Mode Hors Ligne Open Source (Variante `foss`)
La compilation open source `foss` (distribuée sur F-Droid, IzzyOnDroid et GitHub Releases) déclare **zéro permission `INTERNET`**. Tous les grands livres, pièces jointes de reçus et sauvegardes JSON/CSV restent exclusivement dans le stockage local de l'appareil.

## 5. Sauvegarde Cloud Facultative et Suppression de Compte (Variante `play`)
La connexion est strictement facultative. Si vous choisissez de vous connecter avec Google ou E-mail/Mot de passe dans la version Google Play, SplitLedger stocke une sauvegarde JSON isolée dans votre espace Firebase dédié (`split-ledger-ewli6`) et votre base Firestore (`split-ledger`) uniquement pour votre compte. Vous pouvez vous déconnecter en un geste ou supprimer définitivement votre compte cloud et sa sauvegarde à tout moment depuis **Paramètres** (tout en conservant votre grand livre local hors ligne intact).

## 6. Portabilité des Données et Avertissement Informatif
Vous gardez un contrôle total sur vos données à tout moment :
- Exportez des sauvegardes JSON complètes ou des rapports de dépenses CSV/PDF directement depuis **Paramètres** ou **Budgets et Coffre**.
- Restaurez à partir de sauvegardes JSON portables à tout moment.
- Les taux de change hors ligne sont des estimations intégrées que vous pouvez modifier localement par voyage ; les dossiers PDF et CSV exportés sont des documents d'organisation et ne constituent pas un conseil fiscal officiel. Vérifiez toujours les totaux scannés avant de régler un paiement.
