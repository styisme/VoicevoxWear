# サードパーティ製コンポーネントとライセンス

**日本語** · [简体中文](THIRD-PARTY-NOTICES.md) · [繁體中文](THIRD-PARTY-NOTICES.zh-TW.md) · [English](THIRD-PARTY-NOTICES.en.md) · [한국어](THIRD-PARTY-NOTICES.ko.md)

本リポジトリには**ソースコードと Gradle 依存だけ**が入っています。実行時に必要な大きなバイナリ（辞書、音源、onnxruntime、core AAR）は
`tools/fetch-assets.sh` が上流の公式リリースから取得し、git には入れません——単一ファイルが GitHub の 100 MB 上限に近いか超えるためで、
上流のバージョンに追従しやすくもあります。

ライセンスの境界（どこが MIT でどこが違うか）は [LICENSE-SCOPE.md](LICENSE-SCOPE.md)、条文の原文は [`docs/licenses/`](docs/licenses/) にあります。

## APK に含まれるもの

| コンポーネント | バージョン | ライセンス | 入手元 |
| --- | --- | --- | --- |
| VOICEVOX CORE（`voicevoxcore-android`） | 0.17.1 | MIT（© 2021 Hiroshiba Kazuyuki） | `app/libs/voicevoxcore-android-0.17.1.aar`、[VOICEVOX/voicevox_core](https://github.com/VOICEVOX/voicevox_core) |
| voicevox_onnxruntime | 1.17.3 | **VOICEVOX ONNX Runtime 利用規約**（MIT の ONNX Runtime に VOICEVOX 版の追加条項） | `app/src/main/jniLibs/arm64-v8a/libvoicevox_onnxruntime.so`、[VOICEVOX/onnxruntime-builder](https://github.com/VOICEVOX/onnxruntime-builder) |
| Open JTalk 辞書 | 1.11.1 | 修正 BSD 3 条項（© 2009 奈良先端科学技術大学院大学） | `app/src/main/assets/dict/`、`COPYING` 同梱 |
| VOICEVOX 音源 `0.vvm` | 0.17.1 | VOICEVOX 音声モデル利用規約 ＋ 各キャラクター規約 | [VOICEVOX/voicevox_vvm](https://github.com/VOICEVOX/voicevox_vvm) のリリース |
| ずん子系音源の利用規約（ずんだもん等） | 2026-12-06 取得 | キャラクター本体の規約（SSS／ずん子プロジェクト、日本法） | <https://zunko.jp/con_ongen_kiyaku.html> |
| Gson | 2.10.1 | Apache-2.0 | Maven Central |
| Kotlin 標準ライブラリ | 1.9.24 | Apache-2.0 | Maven Central |
| wear-uikit（同梱） | 本リポジトリの `:uikit` | MIT（作者は本プロジェクトと同じ） | [styisme/wear-uikit](https://github.com/styisme/wear-uikit) |

> **スマホ版との重要な違い**：ウォッチ版には AndroidX / Material Components が**ありません**。`jump3r`（MP3 エンコーダ）も**ありません**。
> 前者は同梱 uikit が `android.useAndroidX=false` を要求するため（[docs/DECISIONS.md](docs/DECISIONS.md) の ADR-0007）、
> 後者はウォッチが WAV のみ書き出すため（[ADR-0006](docs/DECISIONS.md)）です。したがって本アプリに**LGPL のコンポーネントは含まれません**。

> `0.vvm` は**音源**です。VOICEVOX 音声モデル利用規約は「組み込んで再配布」を認めており、APK への同梱は許されます。
> ただし条文を保持し、音声を公開するときは `VOICEVOX:キャラ名` でクレジットしてください（既定の声はずんだもんなので `VOICEVOX:ずんだもん`）。
> キャラクターごとの追加制限（政治・宗教・誹謗など）は条文にあり、本プロジェクトのコードの MIT とは無関係です。

> 本アプリに**アプリ内ライセンス画面はありません**（スマホ版には `LicenseActivity` があります）。本ファイルと `docs/licenses/` が正です。
> APK 内の `assets/licenses/voicevox_vvm_TERMS.txt` は `tools/fetch-assets.sh` が上流から取得します。

## 開発・ビルド時のみ使うもの

| コンポーネント | ライセンス | 用途 |
| --- | --- | --- |
| Gradle / AGP / Kotlin コンパイラ | Apache-2.0 | ビルド |
| Android SDK platform-34 / build-tools 34.0.0 | Android SDK ライセンス | コンパイル、`aapt2` 検証 |
| `tools/fetch-assets.sh` の curl / tar | システムツール | アセット取得 |

## 本プロジェクトのライセンス

コードは **MIT**、[LICENSE](LICENSE) を参照。配布時は次を残してください。

- `LICENSE`、`LICENSE-SCOPE.md`、`THIRD-PARTY-NOTICES.md`
- `docs/licenses/` の 5 つの条文
- APK 内の `assets/licenses/` と `assets/dict/COPYING`

issue/PR での貢献は既定で MIT としてマージします。異論があれば PR で先に示してください。
