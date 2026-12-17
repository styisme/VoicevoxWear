# 第三方组件与许可

**简体中文** · [繁體中文](THIRD-PARTY-NOTICES.zh-TW.md) · [English](THIRD-PARTY-NOTICES.en.md) · [日本語](THIRD-PARTY-NOTICES.ja.md) · [한국어](THIRD-PARTY-NOTICES.ko.md)

本仓库只包含**源码与 Gradle 依赖**。运行时需要的大块二进制（词典、音源、onnxruntime、core AAR）由
`tools/fetch-assets.sh` 从上游官方 release 拉取，不进 git——单文件接近或超过 GitHub 100 MB 上限，也便于跟随上游版本。

许可边界（哪部分是 MIT、哪部分不是）见 [LICENSE-SCOPE.md](LICENSE-SCOPE.md)，条款原文见 [`docs/licenses/`](docs/licenses/)。

## 随 APK 分发的组件

| 组件 | 版本 | 许可 | 来源 |
| --- | --- | --- | --- |
| VOICEVOX CORE（`voicevoxcore-android`） | 0.17.1 | MIT（© 2021 Hiroshiba Kazuyuki） | `app/libs/voicevoxcore-android-0.17.1.aar`，[VOICEVOX/voicevox_core](https://github.com/VOICEVOX/voicevox_core) |
| voicevox_onnxruntime | 1.17.3 | **VOICEVOX ONNX Runtime 利用規約**（基于 MIT 的 ONNX Runtime，发布版另附条款） | `app/src/main/jniLibs/arm64-v8a/libvoicevox_onnxruntime.so`，[VOICEVOX/onnxruntime-builder](https://github.com/VOICEVOX/onnxruntime-builder) |
| Open JTalk 词典 | 1.11.1 | 修改 BSD 3 条款（© 2009 奈良先端科学技術大学院大学） | `app/src/main/assets/dict/`，包内自带 `COPYING` |
| VOICEVOX 音源 `0.vvm` | 0.17.1 | VOICEVOX 音声モデル利用規約 + 各角色条款 | [VOICEVOX/voicevox_vvm](https://github.com/VOICEVOX/voicevox_vvm) releases |
| ずん子系音源の利用規約（ずんだもん等） | 2026-12-06 取得 | 角色本体条款（SSS／ずん子企划，日本法） | <https://zunko.jp/con_ongen_kiyaku.html> |
| Gson | 2.10.1 | Apache-2.0 | Maven Central |
| Kotlin 标准库 | 1.9.24 | Apache-2.0 | Maven Central |
| wear-uikit（vendored） | 本仓库 `:uikit` | MIT（作者同本项目维护者） | [styisme/wear-uikit](https://github.com/styisme/wear-uikit) |

> **和手机版的关键差别**：手表版**没有** AndroidX / Material Components，也**没有** `jump3r`（MP3 编码器）。
> 前者因为 vendored uikit 要求 `android.useAndroidX=false`（见 [docs/DECISIONS.md](docs/DECISIONS.md) ADR-0007），
> 后者因为手表只导出 WAV（[ADR-0006](docs/DECISIONS.md)）。所以本应用**不含 LGPL 组件**。

> `0.vvm` 是**音源**。VOICEVOX 音声モデル利用規約允许「組み込んで再配布」——把音源打进 APK 分发是被许可的，
> 但必须保留条款原文，并在公开音频时署名 `VOICEVOX:角色名`（本应用默认音色为ずんだもん，即 `VOICEVOX:ずんだもん`）。
> 各角色的附加限制（政治、宗教、诽谤等）见条款原文，与本项目代码的 MIT 无关。

> 本应用**没有应用内许可页**（手机版有 `LicenseActivity`）。条款以本文件与 `docs/licenses/` 为准；
> APK 内的 `assets/licenses/voicevox_vvm_TERMS.txt` 由 `tools/fetch-assets.sh` 从上游一并拉入。

## 只在开发/构建时使用的组件

| 组件 | 许可 | 用途 |
| --- | --- | --- |
| Gradle / AGP / Kotlin 编译器 | Apache-2.0 | 构建 |
| Android SDK platform-34 / build-tools 34.0.0 | Android SDK 许可 | 编译、`aapt2` 校验 |
| `tools/fetch-assets.sh` 所用 curl/tar | 系统工具 | 拉资产 |

## 本项目的许可

代码采用 **MIT**，见 [LICENSE](LICENSE)。分发时请保留：

- `LICENSE`、`LICENSE-SCOPE.md`、`THIRD-PARTY-NOTICES.md`
- `docs/licenses/` 下五份条款原文
- APK 内 `assets/licenses/` 与 `assets/dict/COPYING`

上游若是通过 issue/PR 贡献的代码，默认按 MIT 合并；如不同意请在 PR 里提前说明。
