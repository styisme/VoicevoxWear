# Licence scope

**English** · [简体中文](LICENSE-SCOPE.md) · [繁體中文](LICENSE-SCOPE.zh-TW.md) · [日本語](LICENSE-SCOPE.ja.md) · [한국어](LICENSE-SCOPE.ko.md)

Different parts of this repository are under different terms; "MIT" alone is not accurate. Item by item:

| Part | Location | Terms | Commercial use |
| --- | --- | --- | --- |
| Application code (Kotlin / res / tools) | `app/src/**`, `tools/**` | **MIT** (this repo's [LICENSE](LICENSE)) | Yes |
| Vendored UI library | `uikit/**` | **MIT** (upstream [styisme/wear-uikit](https://github.com/styisme/wear-uikit)) | Yes |
| VOICEVOX CORE binding | `app/libs/voicevoxcore-android-0.17.1.aar` | **MIT** (© Hiroshiba Kazuyuki) | Yes |
| voicevox_onnxruntime | `app/src/main/jniLibs/**` | **VOICEVOX ONNX Runtime 利用規約** | See terms |
| Open JTalk dictionary | `app/src/main/assets/dict/**` | **Modified BSD 3-clause** (NAIST) | Yes, keep copyright and disclaimer |
| Voice model `0.vvm` | `app/src/main/assets/models/**` | **VOICEVOX 音声モデル利用規約** + character terms (ずんだもん et al.: see zunko.jp) | See terms |
| Generated audio | runtime output | Belongs to the user, but **public release must credit** `VOICEVOX:<character>` | See terms |

## Three things that are easy to get wrong

1. **Code MIT ≠ voice models free for anything.** The voice model is an asset licensed for "embedding and redistribution", not MIT. Character restrictions (politics, religion, defamation, resemblance to real people) always apply and have nothing to do with this repo's code licence.
2. **`voicevox_onnxruntime` is not plain MIT.** It is built on MIT-licensed ONNX Runtime, but VOICEVOX's build adds its own terms; the text is in [`docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt`](docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt).
3. **The dictionary has separate copyright.** The Open JTalk dictionary is NAIST's work; `COPYING` must ship with it (`tools/fetch-assets.sh` places it into `assets/dict/`).

## Files to keep when distributing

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
