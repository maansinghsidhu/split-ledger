# SplitLedger — Datenschutzerklärung

**Zuletzt aktualisiert:** 2026-12-02 · **Paket-ID:** `io.appfactory.splitledger`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Lokale Kassenbuch-Speicherung
Deine Ausgabengruppen, Mitgliedersalden, Zahlungsverläufe, monatlichen Kategorie-Budgets und eigenen Währungskurse werden **100 % lokal** in deiner Gerätedatenbank gespeichert. SplitLedger funktioniert sofort ohne verpflichtende Registrierung oder Kontoerstellung.

## 2. Lokale Beleg-Erkennung (`Kamera`, `Galerie`, `PDF`)
Belegbilder und PDFs, die du aufnimmst oder an SplitLedger teilst, werden **100 % auf deinem Gerät** verarbeitet, um Einzelposten, Steuern, Servicegebühren und Trinkgeld auszulesen. Belegfotos verlassen für die OCR niemals dein Smartphone, und temporäre Import- oder Export-Cache-Dateien können jederzeit in den **Einstellungen** gelöscht werden.

## 3. Keine Werbung & keine Tracker
SplitLedger enthält in keiner Edition **Werbe-SDKs**, **Verhaltensanalysen** oder **Tracking-Bibliotheken von Drittanbietern**.

## 4. Open-Source-Offline-Modus (`foss`-Flavor)
Der Open-Source-`foss`-Build (verteilt über F-Droid, IzzyOnDroid und GitHub Releases) deklariert **keinerlei `INTERNET`-Berechtigung**. Alle Kassenbücher, Beleg-Anhänge und JSON-/CSV-Backups bleiben ausschließlich im lokalen Gerätespeicher.

## 5. Optionales Cloud-Backup & Kontolöschung (`play`-Flavor)
Eine Kontoanmeldung ist strikt optional. Wenn du dich in der Google-Play-Version optional mit Google oder E-Mail/Passwort anmeldest, speichert SplitLedger einen isolierten JSON-Backup-Snapshot in deinem dedizierten Firebase-Mandanten (`split-ledger-ewli6`) und deiner Firestore-Datenbank (`split-ledger`) ausschließlich für dein Konto. Du kannst dich mit einem Tipp abmelden oder dein Cloud-Konto samt Backup jederzeit in den **Einstellungen** dauerhaft löschen (dein lokales Offline-Buch bleibt dabei erhalten).

## 6. Datenportabilität & Informationshinweis
Du behältst jederzeit die volle Kontrolle über deine Daten:
- Exportiere vollständige JSON-Backups oder CSV-/PDF-Ausgabenberichte direkt über **Einstellungen** oder **Budgets & Tresor**.
- Stelle jederzeit Daten aus portablen JSON-Backups wieder her.
- Offline-Wechselkurse sind mitgelieferte Schätzwerte, die du pro Reise lokal überschreiben kannst; exportierte PDF- und CSV-Pakete sind organisatorische Aufzeichnungen und keine formelle Steuerberatung. Prüfe gescannte Belegsummen vor dem Begleichen von Zahlungen immer sorgfältig.
