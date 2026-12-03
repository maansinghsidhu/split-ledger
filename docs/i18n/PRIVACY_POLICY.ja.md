# SplitLedger — プライバシーポリシー

**最終更新日:** 2026-12-02 · **パッケージ ID:** `io.appfactory.splitledger`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. ローカル優先の台帳ストレージ
支出グループ、メンバー残高、精算履歴、月間カテゴリ予算、およびカスタム為替レート設定はすべて、お使いの端末内データベースに **100% ローカル保存** されます。SplitLedger はアカウント作成やログインを一切必要とせず、すぐに利用できます。

## 2. 端末内レシートスキャン（`カメラ`、`ギャラリー`、`PDF`）
SplitLedger で撮影または共有したレシート画像や PDF は、品目、税金、サービス料、チップを抽出するため **100% 端末内でのみ** 処理されます。OCR 処理のためにレシート写真が外部へ送信されることはなく、共有インポートや書き出しの一時キャッシュは **設定** からいつでも消去できます。

## 3. 広告ゼロ・トラッカーゼロ
SplitLedger には、いずれのエディションにも **広告 SDK**、**行動解析アナリティクス**、および **サードパーティの追跡ライブラリ** が一切含まれていません。

## 4. オープンソース・オフラインモード（`foss` フレーバー）
オープンソースの `foss` ビルド（F-Droid、IzzyOnDroid、GitHub Releases で配布）は **`INTERNET` 権限を一切宣言していません**。すべての台帳、レシート添付ファイル、および JSON/CSV バックアップは端末内のローカルストレージにのみ保持されます。

## 5. 任意のクラウドバックアップとアカウント削除（`play` フレーバー）
アカウントへのログインは完全に任意です。Google Play 版で Google またはメール／パスワードによるログインを選択した場合、SplitLedger はあなたのアカウント専用の Firebase テナント（`split-ledger-ewli6`）および Firestore データベース（`split-ledger`）内に、独立した JSON バックアップスナップショットを保存します。**設定** からいつでもワンタップでログアウトしたり、ローカルのオフライン台帳を残したままクラウドアカウントとバックアップを完全に削除したりできます。

## 6. データポータビリティと情報に関する免責事項
あなたは自身の記録を常に完全に管理できます：
- **設定** または **月間予算＆保管庫** から、完全な JSON バックアップまたは CSV/PDF 支出レポートを直接書き出せます。
- 持ち運び可能な JSON バックアップからいつでも復元できます。
- オフライン為替レートは旅行ごとにローカルで上書き可能な同梱の目安値です。書き出される PDF および CSV パケットは整理用の補助記録であり、正式な税務助言ではありません。精算や支払いの前には必ずスキャンされたレシートの合計金額をご確認ください。
