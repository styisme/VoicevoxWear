# 參與開發

**繁體中文** · [简体中文](CONTRIBUTING.md) · [English](CONTRIBUTING.en.md) · [日本語](CONTRIBUTING.ja.md) · [한국어](CONTRIBUTING.ko.md)

單人維護的小倉庫，但流程寫清楚，別人（或未來的自己）接手時不用重新猜。

## 環境

```bash
# JDK 17 + Android SDK 34（platform-34 / build-tools 34.0.0）
tools/fetch-assets.sh            # 詞典 + 0.vvm + onnxruntime + core AAR（不進 git）
./gradlew :app:assembleRelease
# 產物：app/build/outputs/apk/release/app-arm64-v8a-release.apk
```

環境坑（TLS 攔截、`sdkmanager` 失敗、無模擬器）與驗證手段見
[docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md)。**改程式碼前請先讀第三節「硬約束」**——
其中每一條都對應一次真實事故（列表清空、啟動閃退、每次冷啟動重拷 59 MB）。

## 改動流程

1. 單分支 `main`，直接提交。提交資訊用中文，一句話說明改了什麼、為什麼。
2. 改完必須能 `assembleRelease` 透過，並按 [驗證矩陣](docs/DEVELOPMENT-CONSTRAINTS.md)自查。
3. 版本號按語義化：
   - 修 bug → 升 PATCH（0.4.1）
   - 加功能 / 改文件結構 → 升 MINOR（0.5.0）
   - 破壞相容（改 `applicationId`、改設定儲存格式）→ 才升 MAJOR
   - `versionCode = 主*10000 + 次*100 + 修訂`
4. 打 tag（`v0.4.0`）→ GitHub Release 上傳 APK → 更新 [CHANGELOG.md](CHANGELOG.md)。
5. 文件與程式碼同步改：改了模組介面更新 [docs/API.md](docs/API.md)，改了結構更新 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)，
   推翻舊取捨**新開**一條 ADR 並在舊條目寫「被 ADR-xxxx 取代」。

## 不要做的事

- 不要改 `applicationId`（等於換應用，系統 TTS 引擎身份與使用者資料全丟）
- 不要引入 AndroidX 或協程，先看 [ADR-0007 / ADR-0009](docs/DECISIONS.md)
- 不要改 `uikit/`（vendored 上游副本，改動會在下次同步時衝突）
- 不要把 `assets/`、`jniLibs/`、`libs/*.aar` 提交進 git
- 不要在 XML 裡放 uikit 的單參構造控制元件（會 `InflateException`）
- 不要在 Binder 執行緒裡做合成（系統 TTS 呼叫方會超時）

## 提交資訊

```
0.4.0: 短語/語音輸入/分享朗讀/匯出WAV/延時朗讀/使用者詞典/本地音源匯入/省電檔/合成快取
0.2.0: 修啟動閃退（UikitProgressBar 移出 XML）+ 跨語種 + 改名換標
```

字首用版本號，冒號後寫範圍；修 bug 的提交先寫「修 xxx」，再寫附加內容。

## 許可

提交即同意以 MIT 合併（見 [LICENSE](LICENSE)）。涉及音源、詞典、ONNX Runtime 的改動請先讀
[LICENSE-SCOPE.md](LICENSE-SCOPE.md)——程式碼是 MIT，音源不是。
