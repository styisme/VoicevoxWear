# 许可范围

**简体中文** · [繁體中文](LICENSE-SCOPE.zh-TW.md) · [English](LICENSE-SCOPE.en.md) · [日本語](LICENSE-SCOPE.ja.md) · [한국어](LICENSE-SCOPE.ko.md)

本仓库里不同成分适用不同条款，不能一句「MIT」概括。逐项看：

| 成分 | 位置 | 条款 | 能否商用 |
| --- | --- | --- | --- |
| 应用代码（Kotlin / res / tools） | `app/src/**`、`tools/**` | **MIT**（本仓库 [LICENSE](LICENSE)） | 可以 |
| vendored UI 库 | `uikit/**` | **MIT**（上游 [styisme/wear-uikit](https://github.com/styisme/wear-uikit)） | 可以 |
| VOICEVOX CORE 绑定 | `app/libs/voicevoxcore-android-0.17.1.aar` | **MIT**（© Hiroshiba Kazuyuki） | 可以 |
| voicevox_onnxruntime | `app/src/main/jniLibs/**` | **VOICEVOX ONNX Runtime 利用規約** | 见条款 |
| Open JTalk 词典 | `app/src/main/assets/dict/**` | **修改 BSD 3 条款**（奈良先端大） | 可以，须保留版权与免责声明 |
| 音源 `0.vvm` | `app/src/main/assets/models/**` | **VOICEVOX 音声モデル利用規約** + 角色条款（ずんだもん等另见 zunko.jp） | 见条款 |
| 生成出来的音频 | 运行产物 | 归使用者，但**公开发布须署名** `VOICEVOX:角色名` | 见条款 |

## 三条容易误解的地方

1. **代码 MIT ≠ 音源随便用。** 音源是「組み込んで再配布」被许可的资产，不是 MIT。角色的使用限制（政治、宗教、诽谤、真人相似等）永远有效，与本仓库代码许可无关。
2. **`voicevox_onnxruntime` 不是纯 MIT。** 它基于 MIT 的 ONNX Runtime，但 VOICEVOX 的发布版另附利用規約，条款原文在 [`docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt`](docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt)。
3. **词典有独立版权。** Open JTalk 词典是奈良先端大的成果，随包必须带 `COPYING`（`tools/fetch-assets.sh` 会随词典一起铺进 `assets/dict/`）。

## 分发时保留这些文件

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
