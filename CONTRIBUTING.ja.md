# 開発に参加する

**日本語** · [简体中文](CONTRIBUTING.md) · [繁體中文](CONTRIBUTING.zh-TW.md) · [English](CONTRIBUTING.en.md) · [한국어](CONTRIBUTING.ko.md)

一人運用の小さなリポジトリですが、手順を書き残しておきます（引き継ぐ人＝未来の自分のため）。

## 環境

```bash
# JDK 17 + Android SDK 34（platform-34 / build-tools 34.0.0）
tools/fetch-assets.sh            # 辞書 + 0.vvm + onnxruntime + core AAR（git 管理外）
./gradlew :app:assembleRelease
# 出力：app/build/outputs/apk/release/app-arm64-v8a-release.apk
```

環境の落とし穴（TLS 傍受、`sdkmanager` の失敗、エミュレータ無し）と、各検証が何を証明できるかは
[docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md) にまとめてあります。**コードを触る前に第 3 節「ハード制約」を読んでください**——
各項目は実際に起きた事故（style 一覧が空、起動時クラッシュ、冷起動ごとに 59 MB 再コピー）に対応しています。

## 手順

1. ブランチは `main` のみ、直接コミット。コミットメッセージは中国語で 1 行、何をなぜ変えたか。
2. `assembleRelease` が通ること、[検証マトリクス](docs/DEVELOPMENT-CONSTRAINTS.md) に沿って確認すること。
3. バージョンはセマンティックバージョニング：
   - バグ修正 → PATCH（0.4.1）
   - 機能追加・ドキュメント構成の変更 → MINOR（0.5.0）
   - 互換性破壊（applicationId、設定の保存形式）→ MAJOR
   - `versionCode = 主*10000 + 副*100 + 修`
4. タグ（`v0.4.0`）→ GitHub Release に APK を添付 → [CHANGELOG.md](CHANGELOG.md) を更新。
5. ドキュメントも同時に更新：インターフェースは [docs/API.md](docs/API.md)、構造は [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)、
   判断を覆すときは**新しい** ADR を追加し、古い方に「ADR-xxxx に置き換え」と書く。

## やってはいけないこと

- `applicationId` の変更（別アプリになります。システム TTS の身元とユーザーデータが失われます）
- [ADR-0007 / ADR-0009](docs/DECISIONS.md) を読まずに AndroidX やコルーチンを入れる
- `uikit/` の編集（上流の同梱コピー。次の同期で衝突します）
- `assets/`、`jniLibs/`、`libs/*.aar` のコミット
- 引数 1 つの uikit ウィジェットを XML に置く（`InflateException`）
- Binder スレッドでの合成（呼び出し側がタイムアウトします）

## コミットメッセージ

```
0.4.0: 短语/语音输入/分享朗读/导出WAV/延时朗读/用户词典/本地音源导入/省电档/合成缓存
0.2.0: 修启动闪退（UikitProgressBar 移出 XML）+ 跨语种 + 改名换标
```

先頭にバージョン、コロンの後に範囲。バグ修正は「修 xxx」で始めます。

## ライセンス

提出＝MIT でのマージに同意（[LICENSE](LICENSE)）。音源・辞書・ONNX Runtime に触れる変更は先に
[LICENSE-SCOPE.md](LICENSE-SCOPE.md) を読んでください——コードは MIT、音源は MIT ではありません。
