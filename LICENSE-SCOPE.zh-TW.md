# 許可範圍

**繁體中文** · [简体中文](LICENSE-SCOPE.md) · [English](LICENSE-SCOPE.en.md) · [日本語](LICENSE-SCOPE.ja.md) · [한국어](LICENSE-SCOPE.ko.md)

本倉庫裡不同成分適用不同條款，不能一句「MIT」概括。逐項看：

| 成分 | 位置 | 條款 | 能否商用 |
| --- | --- | --- | --- |
| 應用程式碼（Kotlin / res / tools） | `app/src/**`、`tools/**` | **MIT**（本倉庫 [LICENSE](LICENSE)） | 可以 |
| vendored UI 庫 | `uikit/**` | **MIT**（上游 [styisme/wear-uikit](https://github.com/styisme/wear-uikit)） | 可以 |
| VOICEVOX CORE 繫結 | `app/libs/voicevoxcore-android-0.17.1.aar` | **MIT**（© Hiroshiba Kazuyuki） | 可以 |
| voicevox_onnxruntime | `app/src/main/jniLibs/**` | **VOICEVOX ONNX Runtime 利用規約** | 見條款 |
| Open JTalk 詞典 | `app/src/main/assets/dict/**` | **修改 BSD 3 條款**（奈良先端大） | 可以，須保留版權與免責宣告 |
| 音源 `0.vvm` | `app/src/main/assets/models/**` | **VOICEVOX 音聲モデル利用規約** + 角色條款（ずんだもん等另見 zunko.jp） | 見條款 |
| 生成出來的音訊 | 執行產物 | 歸使用者，但**公開發布須署名** `VOICEVOX:角色名` | 見條款 |

## 三條容易誤解的地方

1. **程式碼 MIT ≠ 音源隨便用。** 音源是「組み込んで再配布」被許可的資產，不是 MIT。角色的使用限制（政治、宗教、誹謗、真人相似等）永遠有效，與本倉庫程式碼許可無關。
2. **`voicevox_onnxruntime` 不是純 MIT。** 它基於 MIT 的 ONNX Runtime，但 VOICEVOX 的釋出版另附利用規約，條款原文在 [`docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt`](docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt)。
3. **詞典有獨立版權。** Open JTalk 詞典是奈良先端大的成果，隨包必須帶 `COPYING`（`tools/fetch-assets.sh` 會隨詞典一起鋪進 `assets/dict/`）。

## 分發時保留這些檔案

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
