# AI 參與宣告

**繁體中文** · [简体中文](AI_DISCLOSURE.md) · [English](AI_DISCLOSURE.en.md) · [日本語](AI_DISCLOSURE.ja.md) · [한국어](AI_DISCLOSURE.ko.md)

> 最後更新：2026-12-17（版本 0.4.0）。參與範圍或風險發生實質變化時同步更新本檔案。
> 環境與驗證邊界：[docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md)｜架構：[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

## 核心表述

本專案（VOICEVOX WEAR，VOICEVOX CORE 0.17.1 的 Wear OS 移植）在開發過程中使用了大型語言模型。
**程式碼幾乎全部由 AI 生成；人負責目標定義、驗收判斷、構建排錯、釋出決策。**

不說「100% AI 生成」：每個版本號、每條體積數字、每次「這樣不行換那樣」的判斷，都由人承擔。

## AI 參與的部分

- `app/src/main/java/com/styisme/voicevoxwear/**`：Kotlin 程式碼（引擎封裝、資產解包、跨語種音素器移植、系統 TTS 服務、五個頁面、鬧鐘服務）
- `app/src/main/res/**`：佈局、主題、三語文案初稿（簡中 / 英 / 日）
- `app/proguard-rules.pro`、`app/build.gradle.kts`、`tools/fetch-assets.sh`、`.github/workflows/android.yml`：構建與 CI 初稿
- `docs/**`、`README*`、`CHANGELOG.md` 的結構與初稿

## 人做的部分

- 目標與邊界：只做說話不做唱歌、圓屏、離線、保留系統 TTS 身份、「除壓體積外都要」的取捨
- 上游事實核查：0.17.1 的 AAR 只有 arm64/x64、ORT 無 Android armv7、`StyleType` 實際取值、`.vvm` 內 `ras.bin` 的加密容器
- 構建排錯：TLS 攔截導致 `SunCertPathBuilderException`、`sdkmanager` 拉不到 manifest、AGP 的 `extractNativeLibs` 警告、AAPT 的撇號轉義
- 驗收：閃退是否真被修掉（0.2.0）、跨語種是否掛在正確入口、包體是否可接受
- 釋出：版本號、tag、Release 說明、直鏈交付，以及「未驗證」這類表述的分寸

## 已知限制（與 AI 生成無關，屬於工程現狀）

- 無自動化測試、無模擬器（構建機無 KVM），執行期行為只靠使用者真機反饋
- 無崩潰日誌落盤：閃退資訊只能靠介面上的 `showFallback` 展示
- 32 位不可行，原因見 [docs/32bit.md](docs/32bit.md)
- Wear Tile 未實現，原因見 [docs/DECISIONS.md](docs/DECISIONS.md) ADR-0007

## 引用與來源

VOICEVOX CORE、音源、ONNX Runtime、Open JTalk 詞典的版權與條款歸各自權利人，見 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。
本檔案只宣告**程式碼是怎麼寫出來的**，不改變任何上游許可。
