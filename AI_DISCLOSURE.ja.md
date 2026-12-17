# AI 関与の開示

**日本語** · [简体中文](AI_DISCLOSURE.md) · [繁體中文](AI_DISCLOSURE.zh-TW.md) · [English](AI_DISCLOSURE.en.md) · [한국어](AI_DISCLOSURE.ko.md)

> 最終更新：2026-12-17（バージョン 0.4.0）。関与の範囲やリスクが実質的に変わったときに更新します。
> 環境と検証の境界：[docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md)｜アーキテクチャ：[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

## 要点

本プロジェクト（VOICEVOX WEAR、VOICEVOX CORE 0.17.1 の Wear OS 移植）は大規模言語モデルを使って開発しました。
**コードはほぼすべて AI が生成し、人は目的の定義・受け入れ判断・ビルドのトラブルシュート・リリース判断を担当しました。**

「100% AI 生成」とは言いません。バージョン番号、容量の数字、「これは駄目だから次はこう」という判断はすべて人が負っています。

## AI が担当した範囲

- `app/src/main/java/com/styisme/voicevoxwear/**`：Kotlin（エンジンラッパー、アセット展開、クロスリンガル音素化の移植、システム TTS サービス、5 画面、アラームサービス）
- `app/src/main/res/**`：レイアウト、テーマ、3 言語の文案初稿（簡中 / 英 / 日）
- `app/proguard-rules.pro`、`app/build.gradle.kts`、`tools/fetch-assets.sh`、`.github/workflows/android.yml`：ビルドと CI の初稿
- `docs/**`、`README*`、`CHANGELOG.md`：構成と初稿

## 人が担当した範囲

- 目的と境界：歌は作らない・丸画面・オフライン・システム TTS の身元を保つ・「容量削減以外は全部」という取捨
- 上流の事実確認：0.17.1 の AAR は arm64/x64 のみ、ORT に Android armv7 は無い、`StyleType` の実際の値、`.vvm` 内 `ras.bin` の暗号コンテナ
- ビルドのトラブルシュート：TLS 傍受による `SunCertPathBuilderException`、`sdkmanager` が manifest を取得できない、AGP の `extractNativeLibs` 警告、AAPT のアポストロフィ処理
- 受け入れ：クラッシュが本当に直ったか（0.2.0）、クロスリンガルが正しい唯一の入口に繋がっているか、サイズが許容できるか
- リリース：バージョン番号、タグ、リリースノート、直リンク、そして「未検証」といった表現の慎重さ

## 既知の制約（AI 生成とは別で、現状のエンジニアリング事情）

- 自動テスト無し、エミュレータ無し（ビルド機に KVM が無い）。実行時の挙動は実機のフィードバックのみ
- クラッシュログの保存無し：画面の `showFallback` でしか分からない
- 32 ビットは不可、理由は [docs/32bit.md](docs/32bit.md)
- Wear Tile は未実装、理由は [docs/DECISIONS.md](docs/DECISIONS.md) の ADR-0007

## 出典と帰属

VOICEVOX CORE、音源、ONNX Runtime、Open JTalk 辞書の著作権と条件は各権利者に帰属します。[THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) を参照。
本ファイルは**コードがどう書かれたか**だけを述べるもので、上流ライセンスを変更しません。
