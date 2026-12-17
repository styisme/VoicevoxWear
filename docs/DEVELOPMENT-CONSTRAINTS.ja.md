# 開発環境の制約と検証の境界

**日本語** · [简体中文](DEVELOPMENT-CONSTRAINTS.md) · [繁體中文](DEVELOPMENT-CONSTRAINTS.zh-TW.md) · [English](DEVELOPMENT-CONSTRAINTS.en.md) · [한국어](DEVELOPMENT-CONSTRAINTS.ko.md)

> 構成は [styisme/ai-development-guidelines](https://github.com/styisme/ai-development-guidelines) の制約テンプレート（CC BY 4.0）に倣い、
> チェック項目は**本リポジトリの実情**で埋めています。引き継ぐ人が、どの結論に実測があり、どれが「コンパイルが通っただけ」かを一目で分かるようにするためです。

---

## 1. 環境

- [x] JDK 17 + Android SDK 34（platform-34 / build-tools 34.0.0 / platform-tools）、オフラインでビルド可
- [x] Gradle 8.7 + AGP 8.5.2 + Kotlin 1.9.24、`gradle-wrapper` はリポジトリ管理
- [ ] **KVM が無く Android エミュレータは動かない**（2 コア / 3 GB のクラウドビルド機）
- [ ] 開発中の実機（時計）が無く、利用者のインストール後のフィードバックのみ
- [ ] Android Lint は未導入（`lint.abortOnError = false`）
- [ ] 単体テスト無し（`app/src/test` は空）。純関数（`ZhJa.stripTones`、`Wav.parse`、`TtsCompat`）は追加しやすいが未着手
- [x] CI：`.github/workflows/android.yml` が SDK 34 を導入 → アセット取得 → `assembleRelease` → **APK 構造の検証**（`aapt2 dump badging` と `0.vvm` が `Stored` であることの断言）→ 成果物アップロード

### ここで踏んだ環境の罠（再現に必要）

| 症状 | 原因 | 対処 |
| --- | --- | --- |
| Gradle の依存取得で `SunCertPathBuilderException` | 外向きが中間ゲートウェイで傍受され、その自己署名 CA が JDK の cacerts に無い | CA を書き出して `keytool -importcert` で専用 trustStore へ入れ、`JAVA_TOOL_OPTIONS=-Djavax.net.ssl.trustStore=...` で実行 |
| `sdkmanager` が manifest を取得できない | 環境の `HTTP_PROXY` が空文字列で `MalformedURLException` | `platform-34-ext7_r03.zip` / `build-tools_r34-linux.zip` / `platform-tools_r37.0.4-linux.zip` を手動取得して展開。build-tools のディレクトリ名は `34.0.0` に変更 |
| `platform-34_r03.zip` が 404 | そのファイル名は存在しない | `platform-34-ext7_r03.zip` を使う |
| GitHub Actions が `setup-android` で失敗：`Failed to find package 'tools'` | この action が `sdkmanager tools` を実行するが、新しい cmdline-tools はこのパッケージを削除済み | action を使わず「足りないものだけ入れる」方式に変更（workflow の *Ensure Android SDK 34*） |

---

## 2. 検証手段（何を証明できるか順）

| 手段 | 証明できる | 証明できない |
| --- | --- | --- |
| `gradle :app:assembleRelease` | コードがコンパイルでき、リソースが AAPT2 を通り、R8 が欠落クラスを報告しない | 実行時の挙動 |
| `aapt2 dump badging` | パッケージ名、versionCode/Name、minSdk、権限一覧 | コンポーネントが実際にシステムから呼ばれるか |
| `unzip -l` | アセット/`.so` が入っているか、`0.vvm` が store（非圧縮）か | 展開ロジックが正しいか |
| `strings classes.dex \| grep <クラス名>` | 新しいクラスが R8 で削られていないか（Activity/Service/Receiver は manifest が保持） | 中のロジックが正しいか |
| 利用者が実機に導入してフィードバック | 起動、発音、クラッシュの有無 | 境界的なケース |

**明確にやらないこと**：「テスト済み」とは言いません。本リポジトリに自動テストは無く、いかなる「検証」も上のいずれか 1 項目を指します。

---

## 3. ハード制約（コードを触る前にこの節）

### ビルド

- [x] `android.useAndroidX=false` —— 同梱 uikit の前提。AndroidX 依存を足す前に [DECISIONS.md](DECISIONS.md) の ADR-0007 を読む
- [x] `minSdk 26` / `targetSdk 34` / `compileSdk 34` —— Wear OS 3 の下限。API 26+ のクラスにバージョン判定は不要（`Build.VERSION.SDK_INT >= 29` の MediaStore 分岐を除く）
- [x] `androidResources.noCompress += "vvm"` —— 外すと `Installer` の「展開済み」判定が壊れ、冷起動のたびに 59 MB をコピーし直す
- [x] `packaging.jniLibs.useLegacyPackaging = true` —— `.so` は `nativeLibraryDir` に置く必要があり、core は絶対パスで ORT を dlopen する
- [x] `splits.abi` は `-Pwear.abis` で制御、既定は `arm64-v8a`
- [x] `applicationId = com.styisme.voicevoxwear` は**変更不可** —— 別アプリになり、システム TTS の身元、既存設定、取得済み音源がすべて失われる
- [x] バージョン：セマンティック、`versionCode = 主*10000 + 副*100 + 修`（0.4.0 → 400）

### コード

- [x] `Engine` はプロセス唯一のシングルトン。2 つ目の `Synthesizer` を**作らない**
- [x] `synthesize` / `ensure` / `loadModel` / `removeModel` は必ずバックグラウンドスレッドで呼ぶ
- [x] キャッシュキーは出力に影響する全パラメータ（現在 6 段）を覆う。パラメータ追加時はキーも同時に変更
- [x] style の絞り込みはブラックリスト（`SING`/`SINGING_TEACHER`/`FRAME_DECODE` を除外）。**`== TALK` と書かない**（ADR-0002a）
- [x] uikit の単参コンストラクタしか持たない部品（`UikitProgressBar` など）はコードで生成し、XML に置かない
- [x] `MainActivity` の `buildUi()` は `try/catch` の中に置き、例外は `showFallback` へ
- [x] UI 構築失敗・エンジン失敗・音色無効はそれぞれ回落経路を持つ。新しい入口も同じ状態機械に接続する

### リソース

- [x] `values` は簡体中文（既定）、他に `values-en`、`values-ja`。3 つの `strings.xml` に同時にキーを追加
- [x] **英語文案のアポストロフィは `\'` と書く**。そうしないと AAPT が `Invalid unicode escape sequence` を出す
- [x] `resourceConfigurations = [zh, zh-rTW, ja, en, ko]`。言語追加時はここも更新しないと R8 がリソースを削る
- [x] 暗い背景色は `values-night` のみ。手動でダークを強制した場合はリソースが切り替わらないため、`BaseActivity` がウィンドウ背景を補う

### アセット

- [x] `assets/{dict, models, zh}`、`jniLibs/`、`libs/*.aar` は**コミットしない**。`tools/fetch-assets.sh` が復元
- [x] 内蔵音源や辞書を変えたら `Installer.BUNDLE_VERSION` を更新。そうしないと既存利用者が再展開しない
- [x] 内蔵は `0.vvm` のみ。`s*.vvm` は歌声用で永久に同梱しない（ADR-0005）

---

## 4. 責任の境界

- 本リポジトリの結論は 3 種類。書くときに混ぜない：
  1. **実測**：具体的な数値やコマンド出力を伴う（例「APK 86 MiB」「`unzip -l` で `0.vvm` は store」）。
  2. **静的推論**：ソース／逆コンパイルを読んで得たもの（例「`StyleType` は 5 つの値を持つ」）。
  3. **未検証**：明示的に「実機で未検証」と書く。
- 音源のコンプライアンス（キャラクターの利用制限）はコードの問題ではありません。[THIRD-PARTY-NOTICES.md](../THIRD-PARTY-NOTICES.md) を参照。
- リリースノートに「テスト済み」「安定」とは書かず、何を変え、どう検証したかだけを書きます。
