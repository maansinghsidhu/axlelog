# AxleLog（アクスルログ）

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`) は、**アナログ計器盤＆タクタイル整備ログブック**のビジュアルアイデンティティ（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）で作り込まれた、オープンソースかつオフラインファーストの Android **車両整備トラッカー・燃費ログブック・整備インターバル管理エンジン**です。

広告ゼロ、解析トラッカーゼロ、強制ログインなし — 起動直後にガレージクラスターが開き、給油記録、整備周期、オドメーターを数秒で記録できます。

---

## 機能一覧（無料コア vs. Proツールキット）

> すべてのビルドの設定画面に **無料コア ↔ Proプレビュー** の切替スイッチがあり、ローカル環境で全Pro機能を評価できます。

| 機能 | 無料プラン | Proプレビュー |
| :--- | :---: | :---: |
| **複数車両ガレージ**（ガソリン/ディーゼル、ハイブリッド、EV、バイク） | 無制限 | 無制限 |
| **燃費・電費エンジン**（満タン法 MPG、L/100km、km/L、Wh/km、kWh/100km、距離単価） | 搭載 | 搭載 |
| **整備インターバルエンジン**（期間＋距離ルール、RPM風摩耗ゲージ、ローカル通知） | 搭載 | 搭載 |
| **オフライン ISO-3779 VINデコーダー**（WMIメーカー、年式、工場、チェックデジット検証） | 搭載 | 搭載 |
| **オフライン警告灯＆SAE OBD-II Pコードガイド** | 搭載 | 搭載 |
| **バックアップ＆移行**（Fuelio、Car Report、LubeLogger CSV入出力＋JSON） | 搭載 | 搭載 |
| **端末内オドメーター＆給油機OCR**（カメラ/ギャラリー文字抽出） | — | 搭載 |
| **予測整備＆燃費異常検知エンジン**（走行ペース予測＋燃費急落アラート） | — | 搭載 |
| **ブランド付き複数ページPDF車両売却レポート**（検証済み走行距離履歴・整備記録） | — | 搭載 |

---

## Androidネイティブ機能＆クラフト

- **Jetpack Glance ホーム画面ウィジェット (`AxleLogGlanceWidget`)**: アクティブ車両、等幅オドメーター表示、最優先の整備カウントダウン、ワンタップ `+ 給油` / `+ 整備` ディープリンクを表示。
- **クイック設定タイル (`QuickFuelTileService`)**: Androidのクイック設定シェードから「給油を記録」を直接起動。
- **ランチャーアプリショートカット (`shortcuts.xml`)**: アプリアイコン長押しで **給油を記録**、**整備を記録**、**警告灯ガイド** へ直接ジャンプ。
- **タクタイル計器UI**:
  - `Canvas` 描画の240度RPMスタイル整備摩耗ゲージ＆燃費異常チャート。
  - ティック触覚フィードバック付き機械式ドラム型オドメーターステッパー。
  - **コックピット・カーボン**（ダーク `#111317`）、**整備マニュアル・ペーパー**（ライト `#F6F4EE`）、同梱フォント **Space Grotesk + IBM Plex Sans + 等幅JetBrains Mono**、および任意のMaterial You動的カラー。

---

## プライバシー保証（`foss` vs. `play`）

| ビルドフレーバー | ネットワーク＆権限 | クラウド同期＆テレメトリ |
| :--- | :--- | :--- |
| **`foss`**（F-Droid / IzzyOnDroid / GitHub Releases） | [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml) により `android.permission.INTERNET` と `android.permission.ACCESS_NETWORK_STATE` を明示的に削除。Play Services・Firebaseゼロ。 | **100%端末内ローカル専用。** |
| **`play`**（Google Play） | コア機能はログイン不要で100%オフラインファーストのまま動作。 | 設定画面から任意でGoogleログインまたはメール/パスワードによるバックアップが可能（Authテナント `axlelog-ywrox` および Firestoreデータベース `axlelog` の `tenants/axlelog/users/{uid}/...` に厳格分離、[`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)）。2段階アカウント削除および未プロビジョニング時のローカルプレビュー自動フォールバック対応。 |

---

## ソースからのビルド

前提条件: **JDK 17** および **Android SDK (API 35)**。

```bash
# 100%オフラインのFOSSデバッグAPKをビルド
./gradlew assembleFossDebug

# FOSS JVMおよびRobolectric/Composeユニットテストを実行
./gradlew testFossDebugUnitTest
```

CI品質ゲート一式（フォーマット、静的解析、Lint、ユニットテスト、FOSS APK）を実行：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## ライセンス

AxleLogは **Apache License 2.0** の下でライセンスされたオープンソースソフトウェアです。全文は [`LICENSE`](../../LICENSE) をご参照ください。
