# SplitLedger

> **Fotografe recibos, toque nos itens para dividir e acompanhe orçamentos — 100% offline, sem anúncios ou contas.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**ID do pacote:** `io.appfactory.splitledger` · **Versão:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## Identidade Visual Swiss Utility

O SplitLedger combina um sistema de design **Swiss Utility e Precisão de Fita de Recibo** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) com legibilidade tabular de alto contraste:

| Modo Claro — Marfim de Recibo Térmico | Modo Escuro — Fita de Livro Grafite | Tela de Recibo Tocar para Reivindicar |
| :--- | :--- | :--- |
| Papel de recibo quente não branqueado (`#FAF9F5`) com cartões brancos nítidos (`#FFFFFF`), linhas finas de `1dp` (`#DDD9CE`) e tinta carbono (`#121417`). | Tela grafite carbono profundo (`#121417`) com superfícies ardósia (`#1A1D22`) e tinta marfim quente (`#F5F4EE`). | Bordas serrilhadas de `8dp` em Compose `Canvas`, caixas OCR normalizadas, anéis de seleção Cobalto Elétrico (`#0052FF` / `#6B9EFF`) e emblemas direcionais (`+` / `→` / `✓` / `!`). |

- **Combinação Tipográfica**: **IBM Plex Sans** para cabeçalhos e rótulos do livro + **JetBrains Mono** (algarismos tabulares `tnum`) para cada preço, linha de imposto/gorjeta, taxa de câmbio e variação de saldo.
- **Paleta Dinâmica Material You**: Usa por padrão a paleta Swiss Utility do SplitLedger, com a opção **Paleta dinâmica Material You** em Configurações para cores derivadas do papel de parede no Android 12+.
- **Microinterações Táteis**: Resposta tátil nítida `TextHandleMove` ao reivindicar itens e retorno mecânico `LongPress` ao quitar saldos ou exportar cartões PNG.

---

## Superpoderes Nativos do Android

- **Alvo do Compartilhar do Android (`ACTION_SEND`)**: Compartilhe qualquer imagem de recibo (`image/*`) ou PDF (`application/pdf`) diretamente da galeria, app de mensagens ou gerenciador de arquivos para o divisor do SplitLedger.
- **Widget Redimensionável Jetpack Glance (`SplitLedgerWidget`)**: Exibe o saldo líquido do grupo ativo, acertos pendentes e ritmo de orçamento mensal com ações de 1 toque para **Escanear recibo** e **+ Gasto**.
- **Atalhos Estáticos (`shortcuts.xml`)**: Segure o ícone do inicializador para ir direto para **Escanear recibo**, **Adicionar gasto** ou **Quitar saldos**.

---

## Recursos Grátis vs. Pro Vision

O SplitLedger traz uma arquitetura de dois níveis sem cobrança (`AppTier.FREE` / `AppTier.PRO` via `EntitlementRepository`, com `BuildConfig.BILLING_ENABLED = false`). Alterne entre **Grátis** e **Prévia Pro** a qualquer momento em **Configurações** para testar cada fluxo localmente.

| Capacidade | Grátis (Ilimitado) | Pro Vision (No aparelho) |
| :--- | :---: | :---: |
| Gastos pessoais e em grupo ilimitados offline (zero limites diários, zero anúncios) | Sim | Sim |
| Simplificação de dívidas com mínimo de transferências e carimbo **Quitar** em 1 toque | Sim | Sim |
| Modos de divisão Igual, Exato, Percentual e Cotas | Sim | Sim |
| Rateio proporcional de imposto, taxa de serviço e gorjeta (arredondamento Maior Resto) | Sim | Sim |
| Anexos manuais de foto de recibo + 4 recibos demo realistas | Sim | Sim |
| Barras mensais de orçamento (`Restaurantes`, `Mercado`, `Transporte`, `Viagem`, `Casa`, `Dedutíveis`) | Sim | Sim |
| Exportar cartões PNG, tabelas Markdown, planilhas CSV e backups JSON locais | Sim | Sim |
| OCR de recibos por item em 1 toque (`ML Kit v2` no `play` / segmentação por linhas no `foss`) | — | Sim |
| Sobreposição visual interativa **Tocar para reivindicar** com imposto e gorjeta ao vivo | — | Sim |
| Normalização de estabelecimentos no aparelho e marcação automática dedutível | — | Sim |
| Fila de scanner em lote para recibos de viagem e fiscais | — | Sim |
| Tabela offline de câmbio com 32 moedas e ajustes locais editáveis | — | Sim |
| Pacote imprimível consolidado multipágina de Viagens e Impostos em PDF + CSV | — | Sim |

---

## Matriz de Privacidade (`foss` vs `play`)

O SplitLedger isola as dependências de distribuição em dois product flavors do Gradle na dimensão `distribution` em [`app/build.gradle.kts`](../../app/build.gradle.kts):

| Dimensão | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Permissão `INTERNET`** | **Nenhuma** — zero permissão `INTERNET` no manifesto; offline por imposição | Declarada estritamente em `app/src/play/AndroidManifest.xml` para sincronização opcional |
| **Conta e Login** | **Modo FOSS Offline** (`FossLocalAccountRepository`) — apenas nome de exibição local | **Credential Manager + Google ID + Firebase Auth** opcional em Configurações (fallback automático para Prévia Local sem provisionamento) |
| **Sincronização na Nuvem** | Apenas backup e restauração JSON local (`FossCloudLedgerSyncRepository`) | Sincronização de snapshots sob demanda no **Cloud Firestore** (`PlayCloudLedgerSyncRepository`) — zero telemetria em segundo plano |
| **Motor OCR no Aparelho** | **OCR Local de Linhas FOSS** (`FossReceiptOcrEngine` — limiarização em escala de cinza e projeção de linhas em Kotlin puro) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — inferência integrada no aparelho) |
| **Anúncios e Analytics** | **Zero anúncios, zero analytics, zero rastreadores de falhas** | **Zero anúncios, zero analytics, zero rastreadores de falhas** |
| **Flags de Compilação Reproduzível** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | AAB compatível com Play App Signing |

---

## Compilar a Partir do Código-Fonte

Requer **JDK 17** e **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Para compilar o APK de lançamento reproduzível de código aberto:

```bash
./gradlew assembleFossRelease
```

---

## Tópicos de Descoberta no GitHub

Tópicos recomendados para descoberta orgânica do repositório:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## Licença

Licenciado sob a [Apache License, Version 2.0](../../LICENSE).
