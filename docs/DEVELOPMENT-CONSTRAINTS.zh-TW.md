# 開發環境約束與驗證邊界

**繁體中文** · [簡體中文](DEVELOPMENT-CONSTRAINTS.md) · [English](DEVELOPMENT-CONSTRAINTS.en.md) · [日本語](DEVELOPMENT-CONSTRAINTS.ja.md) · [한국어](DEVELOPMENT-CONSTRAINTS.ko.md)

> 結構參考 [styisme/ai-development-guidelines](https://github.com/styisme/ai-development-guidelines) 的約束模板（CC BY 4.0），
> 勾選項按**本倉庫實際情況**填寫。目的是讓接手的人一眼看出：哪些結論有實測支撐，哪些只是編譯透過。

---

## 一、環境

- [x] JDK 17 + Android SDK 34（platform-34 / build-tools 34.0.0 / platform-tools），可離線編譯
- [x] Gradle 8.7 + AGP 8.5.2 + Kotlin 1.9.24，`gradle-wrapper` 入庫
- [ ] **無 KVM，跑不了 Android 模擬器**（2 核 / 3 GB 的雲構建機）
- [ ] 沒有真表可供開發期除錯，只靠使用者裝包反饋
- [ ] Android Lint 未接入（`lint.abortOnError = false`）
- [ ] 無單元測試（`app/src/test` 為空）；純函式（`ZhJa.stripTones`、`Wav.parse`、`TtsCompat`）適合補，但尚未補
- [x] CI：`.github/workflows/android.yml` 補 SDK 34 → 拉資產 → `assembleRelease` → **校驗 APK 結構**（`aapt2 dump badging` + 斷言 `0.vvm` 以 `Stored` 打包）→ 上傳產物

### 本機踩過的環境坑（復現就會用到）

| 現象 | 原因 | 做法 |
| --- | --- | --- |
| Gradle 拉依賴報 `SunCertPathBuilderException` | 出網被中間閘道器攔截，JDK cacerts 裡沒有它的自籤 CA | 匯出該 CA 後 `keytool -importcert` 到自定義 trustStore，用 `JAVA_TOOL_OPTIONS=-Djavax.net.ssl.trustStore=...` 跑 |
| `sdkmanager` 拉不到 manifest | 環境裡 `HTTP_PROXY` 是空串，`MalformedURLException` | 手動下 `platform-34-ext7_r03.zip` / `build-tools_r34-linux.zip` / `platform-tools_r37.0.4-linux.zip` 解壓；build-tools 目錄要手動改名成 `34.0.0` |
| `platform-34_r03.zip` 404 | 該檔名不存在 | 用 `platform-34-ext7_r03.zip` |
| GitHub Actions 在 `setup-android` 步失敗：`Failed to find package 'tools'` | 該 action 內部執行 `sdkmanager tools`，新版 cmdline-tools 已移除這個包 | 不用該 action，改為手動「缺哪個包補哪個」（見 workflow 的 *Ensure Android SDK 34*） |

---

## 二、驗證手段（按能證明什麼排序）

| 手段 | 能證明 | 不能證明 |
| --- | --- | --- |
| `gradle :app:assembleRelease` | 程式碼能編、資源能過 AAPT2、R8 不報缺失類 | 執行期行為 |
| `aapt2 dump badging` | 包名、versionCode/Name、minSdk、許可權清單 | 元件是否真的被系統呼叫 |
| `unzip -l` | 資產/`.so` 是否進包、`0.vvm` 是否為 store（不壓縮） | 解包邏輯是否正確 |
| `strings classes.dex \| grep <類名>` | 新類沒被 R8 裁掉（Activity/Service/Receiver 由 manifest 保活） | 類裡的邏輯對不對 |
| 使用者真機安裝 + 反饋 | 啟動、出聲、閃退與否 | 邊界情況 |

**明確不做的**：不再聲稱「已測試透過」。本倉庫沒有自動化測試，任何「驗證」都指上面某一項。

---

## 三、硬約束（改程式碼前先看這一節）

### 構建

- [x] `android.useAndroidX=false` —— vendored uikit 的前提。加任何 AndroidX 依賴前先看 [DECISIONS.md](DECISIONS.md) ADR-0007
- [x] `minSdk 26` / `targetSdk 34` / `compileSdk 34` —— Wear OS 3 的底線；用到 API 26+ 的類不必加版本判斷（除 `Build.VERSION.SDK_INT >= 29` 的 MediaStore 分支）
- [x] `androidResources.noCompress += "vvm"` —— 去掉它會讓 `Installer` 的「已解包」判斷失效，每次冷啟動重拷 59 MB
- [x] `packaging.jniLibs.useLegacyPackaging = true` —— `.so` 必須落到 `nativeLibraryDir`，core 用絕對路徑 dlopen ORT
- [x] `splits.abi` 由 `-Pwear.abis` 控制，預設 `arm64-v8a`
- [x] `applicationId = com.styisme.voicevoxwear` **不可改** —— 改了等於換一個應用，系統 TTS 引擎身份、已裝設定、已下載音源全部丟失
- [x] 版本號：語義化，`versionCode = 主*10000 + 次*100 + 修訂`（0.4.0 → 400）

### 程式碼

- [x] `Engine` 是程序級單例，**不要**再 new 第二個 `Synthesizer`
- [x] 任何 `synthesize` / `ensure` / `loadModel` / `removeModel` 都必須在後臺執行緒呼叫
- [x] 快取 key 必須覆蓋全部影響輸出的引數（現在 6 段），加引數要同步改 key
- [x] 篩 style 用黑名單（剔 `SING`/`SINGING_TEACHER`/`FRAME_DECODE`），**不要**寫 `== TALK`，見 ADR-0002a
- [x] uikit 裡只有單參構造的控制元件（如 `UikitProgressBar`）必須程式碼建立，不能進 XML
- [x] `MainActivity` 的 `buildUi()` 必須留在 `try/catch` 裡，異常走 `showFallback`
- [x] 介面構建失敗、引擎失敗、音色失效都各有回落路徑；新增入口要接進同一套狀態機

### 資源

- [x] `values` 是簡體中文（預設），另有 `values-en`、`values-ja`；三份 `strings.xml` 要同步加 key
- [x] **英文文案裡的撇號必須寫 `\'`**，否則 AAPT 報 `Invalid unicode escape sequence`
- [x] `resourceConfigurations = [zh, zh-rTW, ja, en, ko]`，加語言要同步改，否則資源被 R8 裁掉
- [x] 深色底色只在 `values-night`；使用者手動強開深色時不會切資源，靠 `BaseActivity` 補視窗底色

### 資產

- [x] `assets/{dict, models, zh}`、`jniLibs/`、`libs/*.aar` **不入庫**，由 `tools/fetch-assets.sh` 還原
- [x] 換內建音源/詞典要改 `Installer.BUNDLE_VERSION`，否則老使用者不會重新解包
- [x] 內建音源只放 `0.vvm`；`s*.vvm` 是歌聲庫，永遠不進包（ADR-0005）

---

## 四、責任邊界

- 倉庫裡的結論分三類，寫作時不要混：
  1. **實測**：帶具體數字或命令輸出（如「APK 86 MiB」「`unzip -l` 裡 `0.vvm` 是 store」）。
  2. **靜態推導**：讀原始碼/反編譯得出（如「`StyleType` 有 5 個取值」）。
  3. **未驗證**：明確寫「未在真表上驗證」。
- 音源相關的合規問題（角色使用限制）不是程式碼問題，見 [THIRD-PARTY-NOTICES.md](../THIRD-PARTY-NOTICES.md)。
- 釋出說明裡不寫「已測試」「穩定」，只寫改了什麼、怎麼驗的。
