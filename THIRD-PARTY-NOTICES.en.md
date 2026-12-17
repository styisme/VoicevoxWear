# Third-party components and licences

**English** · [简体中文](THIRD-PARTY-NOTICES.md) · [繁體中文](THIRD-PARTY-NOTICES.zh-TW.md) · [日本語](THIRD-PARTY-NOTICES.ja.md) · [한국어](THIRD-PARTY-NOTICES.ko.md)

This repository contains **source code and Gradle dependencies only**. The large runtime binaries (dictionary, voice model,
onnxruntime, core AAR) are fetched by `tools/fetch-assets.sh` from official upstream releases and are not committed to git —
single files approach or exceed GitHub's 100 MB limit, and keeping them out makes it easy to follow upstream versions.

Licence boundaries (which part is MIT, which is not) are in [LICENSE-SCOPE.md](LICENSE-SCOPE.md); the full texts are in [`docs/licenses/`](docs/licenses/).

## Shipped inside the APK

| Component | Version | Licence | Source |
| --- | --- | --- | --- |
| VOICEVOX CORE (`voicevoxcore-android`) | 0.17.1 | MIT (© 2021 Hiroshiba Kazuyuki) | `app/libs/voicevoxcore-android-0.17.1.aar`, [VOICEVOX/voicevox_core](https://github.com/VOICEVOX/voicevox_core) |
| voicevox_onnxruntime | 1.17.3 | **VOICEVOX ONNX Runtime 利用規約** (MIT-based ONNX Runtime plus additional terms for VOICEVOX builds) | `app/src/main/jniLibs/arm64-v8a/libvoicevox_onnxruntime.so`, [VOICEVOX/onnxruntime-builder](https://github.com/VOICEVOX/onnxruntime-builder) |
| Open JTalk dictionary | 1.11.1 | Modified BSD 3-clause (© 2009 NAIST) | `app/src/main/assets/dict/`, ships with `COPYING` |
| VOICEVOX voice model `0.vvm` | 0.17.1 | VOICEVOX 音声モデル利用規約 + per-character terms | [VOICEVOX/voicevox_vvm](https://github.com/VOICEVOX/voicevox_vvm) releases |
| Zunko-family voice terms (ずんだもん et al.) | retrieved 2026-12-06 | Character terms (SSS / Zunko project, Japanese law) | <https://zunko.jp/con_ongen_kiyaku.html> |
| Gson | 2.10.1 | Apache-2.0 | Maven Central |
| Kotlin standard library | 1.9.24 | Apache-2.0 | Maven Central |
| wear-uikit (vendored) | this repo's `:uikit` | MIT (same maintainer) | [styisme/wear-uikit](https://github.com/styisme/wear-uikit) |

> **Key difference from the phone app**: the watch app has **no** AndroidX / Material Components and **no** `jump3r` (MP3 encoder).
> The former because the vendored uikit requires `android.useAndroidX=false` (ADR-0007 in [docs/DECISIONS.md](docs/DECISIONS.md)),
> the latter because the watch exports WAV only (ADR-0006). So this app contains **no LGPL component**.

> `0.vvm` is a **voice model**. The VOICEVOX 音声モデル利用規約 permits "embedding and redistribution" — bundling it into the APK is allowed,
> provided the terms are kept and public audio credits the character as `VOICEVOX:<name>` (the default voice is ずんだもん, i.e. `VOICEVOX:ずんだもん`).
> Per-character restrictions (politics, religion, defamation, …) are in the terms and unrelated to this project's MIT code.

> This app has **no in-app licence screen** (the phone app has `LicenseActivity`). This file plus `docs/licenses/` are authoritative;
> `assets/licenses/voicevox_vvm_TERMS.txt` inside the APK is pulled by `tools/fetch-assets.sh`.

## Build-time only

| Component | Licence | Use |
| --- | --- | --- |
| Gradle / AGP / Kotlin compiler | Apache-2.0 | Build |
| Android SDK platform-34 / build-tools 34.0.0 | Android SDK licence | Compile, `aapt2` verification |
| curl / tar used by `tools/fetch-assets.sh` | System tools | Fetch assets |

## This project's licence

Code is **MIT**, see [LICENSE](LICENSE). When distributing, keep:

- `LICENSE`, `LICENSE-SCOPE.md`, `THIRD-PARTY-NOTICES.md`
- the five term texts under `docs/licenses/`
- `assets/licenses/` and `assets/dict/COPYING` inside the APK

Contributions via issue/PR are merged under MIT by default; say so in the PR if you disagree.
