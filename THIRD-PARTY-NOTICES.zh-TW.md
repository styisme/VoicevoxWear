# 第三方元件與許可

**繁體中文** · [简体中文](THIRD-PARTY-NOTICES.md) · [English](THIRD-PARTY-NOTICES.en.md) · [日本語](THIRD-PARTY-NOTICES.ja.md) · [한국어](THIRD-PARTY-NOTICES.ko.md)

本倉庫只包含**原始碼與 Gradle 依賴**。執行時需要的大塊二進位制（詞典、音源、onnxruntime、core AAR）由
`tools/fetch-assets.sh` 從上游官方 release 拉取，不進 git——單檔案接近或超過 GitHub 100 MB 上限，也便於跟隨上游版本。

許可邊界（哪部分是 MIT、哪部分不是）見 [LICENSE-SCOPE.md](LICENSE-SCOPE.md)，條款原文見 [`docs/licenses/`](docs/licenses/)。

## 隨 APK 分發的元件

| 元件 | 版本 | 許可 | 來源 |
| --- | --- | --- | --- |
| VOICEVOX CORE（`voicevoxcore-android`） | 0.17.1 | MIT（© 2021 Hiroshiba Kazuyuki） | `app/libs/voicevoxcore-android-0.17.1.aar`，[VOICEVOX/voicevox_core](https://github.com/VOICEVOX/voicevox_core) |
| voicevox_onnxruntime | 1.17.3 | **VOICEVOX ONNX Runtime 利用規約**（基於 MIT 的 ONNX Runtime，釋出版另附條款） | `app/src/main/jniLibs/arm64-v8a/libvoicevox_onnxruntime.so`，[VOICEVOX/onnxruntime-builder](https://github.com/VOICEVOX/onnxruntime-builder) |
| Open JTalk 詞典 | 1.11.1 | 修改 BSD 3 條款（© 2009 奈良先端科學技術大學院大學） | `app/src/main/assets/dict/`，包內自帶 `COPYING` |
| VOICEVOX 音源 `0.vvm` | 0.17.1 | VOICEVOX 音聲モデル利用規約 + 各角色條款 | [VOICEVOX/voicevox_vvm](https://github.com/VOICEVOX/voicevox_vvm) releases |
| ずん子系音源の利用規約（ずんだもん等） | 2026-12-06 取得 | 角色本體條款（SSS／ずん子企劃，日本法） | <https://zunko.jp/con_ongen_kiyaku.html> |
| Gson | 2.10.1 | Apache-2.0 | Maven Central |
| Kotlin 標準庫 | 1.9.24 | Apache-2.0 | Maven Central |
| wear-uikit（vendored） | 本倉庫 `:uikit` | MIT（作者同本專案維護者） | [styisme/wear-uikit](https://github.com/styisme/wear-uikit) |

> **和手機版的關鍵差別**：手錶版**沒有** AndroidX / Material Components，也**沒有** `jump3r`（MP3 編碼器）。
> 前者因為 vendored uikit 要求 `android.useAndroidX=false`（見 [docs/DECISIONS.md](docs/DECISIONS.md) ADR-0007），
> 後者因為手錶只匯出 WAV（[ADR-0006](docs/DECISIONS.md)）。所以本應用**不含 LGPL 元件**。

> `0.vvm` 是**音源**。VOICEVOX 音聲モデル利用規約允許「組み込んで再配布」——把音源打進 APK 分發是被許可的，
> 但必須保留條款原文，並在公開音訊時署名 `VOICEVOX:角色名`（本應用預設音色為ずんだもん，即 `VOICEVOX:ずんだもん`）。
> 各角色的附加限制（政治、宗教、誹謗等）見條款原文，與本專案程式碼的 MIT 無關。

> 本應用**沒有應用內許可頁**（手機版有 `LicenseActivity`）。條款以本檔案與 `docs/licenses/` 為準；
> APK 內的 `assets/licenses/voicevox_vvm_TERMS.txt` 由 `tools/fetch-assets.sh` 從上游一併拉入。

## 只在開發/構建時使用的元件

| 元件 | 許可 | 用途 |
| --- | --- | --- |
| Gradle / AGP / Kotlin 編譯器 | Apache-2.0 | 構建 |
| Android SDK platform-34 / build-tools 34.0.0 | Android SDK 許可 | 編譯、`aapt2` 校驗 |
| `tools/fetch-assets.sh` 所用 curl/tar | 系統工具 | 拉資產 |

## 本專案的許可

程式碼採用 **MIT**，見 [LICENSE](LICENSE)。分發時請保留：

- `LICENSE`、`LICENSE-SCOPE.md`、`THIRD-PARTY-NOTICES.md`
- `docs/licenses/` 下五份條款原文
- APK 內 `assets/licenses/` 與 `assets/dict/COPYING`

上游若是透過 issue/PR 貢獻的程式碼，預設按 MIT 合併；如不同意請在 PR 裡提前說明。
