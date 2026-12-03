# SplitLedger — Política de Privacidade

**Última atualização:** 2026-12-02 · **ID do pacote:** `io.appfactory.splitledger`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Armazenamento Local Primeiro
Seus grupos de despesas, saldos dos membros, histórico de acertos, orçamentos mensais por categoria e taxas de câmbio personalizadas são armazenados **100% localmente** no banco de dados do seu aparelho. O SplitLedger funciona imediatamente, sem cadastro ou criação de conta obrigatórios.

## 2. Leitura de Recibos no Aparelho (`Câmera`, `Galeria`, `PDF`)
As imagens de recibos e PDFs que você captura ou compartilha no SplitLedger são processados **100% no seu dispositivo** para extrair itens, impostos, taxas de serviço e gorjetas. As fotos dos recibos nunca saem do seu celular para processamento de OCR, e os arquivos temporários de importação compartilhada ou cache de exportação podem ser limpos a qualquer momento em **Configurações**.

## 3. Zero Anúncios e Zero Rastreadores
O SplitLedger não contém **nenhum SDK de publicidade**, **nenhuma analítica comportamental** e **nenhuma biblioteca de rastreamento de terceiros** em nenhuma das edições.

## 4. Modo Offline de Código Aberto (Variante `foss`)
A compilação de código aberto `foss` (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`**. Todos os livros, anexos de recibos e backups JSON/CSV ficam exclusivamente no armazenamento local do dispositivo.

## 5. Backup Opcional na Nuvem e Exclusão de Conta (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google ou E-mail/Senha na versão da Google Play, o SplitLedger armazena uma cópia JSON isolada no seu tenant dedicado do Firebase (`split-ledger-ewli6`) e banco Firestore (`split-ledger`) exclusivamente para a sua conta. Você pode sair com um toque ou excluir permanentemente sua conta na nuvem e o backup a qualquer momento em **Configurações** (mantendo seu livro offline local intacto).

## 6. Portabilidade de Dados e Aviso Informativo
Você mantém controle total sobre seus registros o tempo todo:
- Exporte backups JSON completos ou relatórios de despesas em CSV/PDF diretamente de **Configurações** ou **Orçamentos e Cofre**.
- Restaure a partir de backups JSON portáteis a qualquer momento.
- As taxas de câmbio offline são estimativas integradas que você pode ajustar localmente por viagem; os pacotes PDF e CSV exportados são registros organizacionais e não constituem aconselhamento fiscal formal. Confira sempre os totais escaneados antes de quitar pagamentos.
