# SplitLedger — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-02 · **ID pacchetto:** `io.appfactory.splitledger`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Archiviazione Registro Locale-First
I tuoi gruppi di spesa, i saldi dei partecipanti, la cronologia dei rimborsi, i budget mensili per categoria e i tassi di cambio personalizzati vengono salvati **al 100% localmente** nel database del dispositivo. SplitLedger funziona subito senza registrazione obbligatoria né creazione di un account.

## 2. Scansione Ricevute sul Dispositivo (`Fotocamera`, `Galleria`, `PDF`)
Le immagini e i PDF delle ricevute acquisiti o condivisi in SplitLedger vengono elaborati **al 100% sul tuo dispositivo** per estrarre singole voci, tasse, costi di servizio e mance. Le foto degli scontrini non lasciano mai il telefono per l'elaborazione OCR e i file temporanei di cache per importazione o esportazione condivisa possono essere cancellati in qualsiasi momento dalle **Impostazioni**.

## 3. Zero Pubblicità e Zero Tracciamento
SplitLedger non contiene **alcun SDK pubblicitario**, **alcuna analisi comportamentale** né **librerie di tracciamento di terze parti** in nessuna delle due edizioni.

## 4. Modalità Offline Open-Source (Flavor `foss`)
La build open-source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) dichiara **zero permessi `INTERNET`**. Tutti i registri, gli allegati delle ricevute e i backup JSON/CSV restano esclusivamente nella memoria locale del dispositivo.

## 5. Backup Cloud Opzionale ed Eliminazione Account (Flavor `play`)
L'accesso tramite account è strettamente opzionale. Se scegli di accedere con Google o E-mail/Password nella versione Google Play, SplitLedger salva uno snapshot di backup JSON isolato nel tuo tenant Firebase dedicato (`split-ledger-ewli6`) e nel database Firestore (`split-ledger`) esclusivamente per il tuo account. Puoi uscire con un tocco o eliminare definitivamente il tuo account cloud e il relativo backup in qualsiasi momento dalle **Impostazioni** (mantenendo intatto il registro locale offline).

## 6. Portabilità dei Dati e Avviso Informativo
Mantieni sempre il pieno controllo sui tuoi dati:
- Esporta backup JSON completi o report spese CSV/PDF direttamente da **Impostazioni** o **Budget e Cassaforte**.
- Ripristina in qualsiasi momento da backup JSON portatili.
- I tassi di cambio offline sono stime integrate che puoi modificare localmente per ogni viaggio; i pacchetti PDF e CSV esportati sono documenti organizzativi e non costituiscono consulenza fiscale formale. Verifica sempre i totali scansionati prima di saldare i pagamenti.
