# AxleLog — プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージID:** `io.appfactory.axlelog`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 端末内保存＆オンデバイス診断優先
車両情報、給油記録、整備記録、インターバルルール、オドメーター数値は、AxleLogのローカルRoom/SQLiteデータベース内に端末上で安全に保存されます。ISO-3779 VINデコード、警告灯検索、OBD-IIコード検索、および端末内オドメーター/給油機OCRは **100%ローカルで実行** され、カメラ画像やVIN番号が端末外へ送信されることは一切ありません。

## 2. 広告ゼロ＆トラッカーゼロ
AxleLogには **広告SDK**、**行動分析ツール**、**サードパーティのトラッキングライブラリ** が一切含まれていません。

## 3. オープンソース・オフラインモード（`foss`版）
オープンソース版の `foss` ビルド（F-Droid、IzzyOnDroid、GitHub Releasesで配布）は **`INTERNET` 権限を一切宣言せず**、Google Play ServicesおよびFirebase SDKをすべて排除しています。手動でCSV、JSON、またはPDFファイルをエクスポートしない限り、ガレージデータが端末から出ることはありません。

## 4. 任意のクラウドバックアップ（`play`版）
アカウントへのログインは完全に任意です。Google Play版でGoogleまたはメールによるサインインを選択した場合に限り、車両概要・給油ログ・整備ログのみが専用の分離されたAxleLogクラウドワークスペース（Authテナント `axlelog-ywrox`、Firestoreデータベース `axlelog`）に同期されます。**VIN番号は決してアップロードされません。** **ガレージと設定** からいつでもワンタップでログアウトしたり、クラウドアカウントと同期データを完全に削除したりできます。

また、[Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) を確認したり、[Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog) からオンラインでアカウントおよびクラウドデータの削除を申請したりできます。

## 5. ローカルストレージ管理＆データポータビリティ
データの所有権は常にユーザーにあります：
- **ガレージと設定** から直接、Fuelio / Car Report / LubeLogger形式のCSVインポート・エクスポートや完全なJSONバックアップを実行可能。
- 一時的なPDF出力ファイルやカメラ撮影キャッシュをワンタップで消去可能。
- アプリ内からクラウドアカウントと同期データを直接・完全に削除可能。

## 6. 情報提供および運転安全に関する免責事項
AxleLogの警告灯説明、OBD-II Pコード、VINデコード、整備カウントダウンは参考情報であり、認定整備士による診断に代わるものでは **ありません**。運転中にAxleLogを操作しないでください。
