# ライセンスの範囲

**日本語** · [简体中文](LICENSE-SCOPE.md) · [繁體中文](LICENSE-SCOPE.zh-TW.md) · [English](LICENSE-SCOPE.en.md) · [한국어](LICENSE-SCOPE.ko.md)

このリポジトリは部分ごとに条件が異なり、「MIT」の一言では済みません。項目別に示します。

| 部分 | 場所 | 条件 | 商用利用 |
| --- | --- | --- | --- |
| アプリのコード（Kotlin / res / tools） | `app/src/**`、`tools/**` | **MIT**（本リポジトリの [LICENSE](LICENSE)） | 可 |
| 同梱 UI ライブラリ | `uikit/**` | **MIT**（上流 [styisme/wear-uikit](https://github.com/styisme/wear-uikit)） | 可 |
| VOICEVOX CORE バインディング | `app/libs/voicevoxcore-android-0.17.1.aar` | **MIT**（© Hiroshiba Kazuyuki） | 可 |
| voicevox_onnxruntime | `app/src/main/jniLibs/**` | **VOICEVOX ONNX Runtime 利用規約** | 規約による |
| Open JTalk 辞書 | `app/src/main/assets/dict/**` | **修正 BSD 3 条項**（奈良先端大） | 可（著作権表示と免責を保持） |
| 音源 `0.vvm` | `app/src/main/assets/models/**` | **VOICEVOX 音声モデル利用規約** ＋ キャラクター規約（ずんだもん等は zunko.jp） | 規約による |
| 生成された音声 | 実行時の出力 | 利用者に帰属。ただし**公開時は** `VOICEVOX:キャラ名` のクレジットが必要 | 規約による |

## 誤解しやすい 3 点

1. **コードが MIT ＝ 音源が自由、ではありません。** 音源は「組み込んで再配布」が許される資産であって MIT ではありません。キャラクターの制限（政治・宗教・誹謗・実在人物の類似など）は常に有効で、本リポジトリのコードライセンスとは無関係です。
2. **`voicevox_onnxruntime` は純粋な MIT ではありません。** MIT の ONNX Runtime を基にしていますが、VOICEVOX の配布版には独自の利用規約が付きます。原文は [`docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt`](docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt)。
3. **辞書には独立した著作権があります。** Open JTalk 辞書は奈良先端大の成果で、`COPYING` を同梱する必要があります（`tools/fetch-assets.sh` が `assets/dict/` に配置します）。

## 配布時に残すファイル

```
LICENSE
LICENSE-SCOPE.md
THIRD-PARTY-NOTICES.md
docs/licenses/VOICEVOX-CORE-MIT.txt
docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt
docs/licenses/OPEN-JTALK-DIC-COPYING.txt
docs/licenses/VOICEVOX-VOICE-MODEL-TERMS.txt
docs/licenses/ZUNKO-VOICE-TERMS.txt
```
