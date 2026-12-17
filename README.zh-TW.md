# VOICEVOX WEAR

**繁體中文** · [简体中文](README.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

📖 上手文件在 [Wiki](https://github.com/styisme/VoicevoxWear/wiki)：安裝、使用、音源、設定、建置、常見問題，簡中 / 繁中 / English / 日本語 / 한국어 五語。

VOICEVOX 的 **Wear OS 手錶端離線語音合成**應用。從手機版 [VoicevoxAndroid](https://github.com/styisme/VoicevoxAndroid) 把「文字 → 語音」這一條鏈路重新移植到圓屏手錶上，介面站在自己的手錶 UI 庫 [wear-uikit](https://github.com/styisme/wear-uikit) 上。

- **只說話，不唱歌**：不走 `s0.vvm`（歌聲庫），不做樂譜/音高編輯。
- **跨語種**：中文先按普通話音節轉成片假名再合成（移植手機版 `ZhJa`，2.7 萬單字 + 3.6 萬片語讀音表），不是日語漢字音讀。
- **完全離線**：詞典、音源、onnxruntime 都在 APK 裡，推理在本機 CPU 上跑，不聯網也能出聲。
- **同時是系統 TTS 引擎**：裝完後在「設定 → 無障礙 → 文字轉語音」裡選 `VOICEVOX WEAR`，其它 App 和通知朗讀就會用它。

[![release](https://img.shields.io/github/v/release/styisme/VoicevoxWear?label=release)](https://github.com/styisme/VoicevoxWear/releases)
[![license](https://img.shields.io/github/license/styisme/VoicevoxWear)](LICENSE)

當前版本 **0.5.0**（`versionCode 500`），產物 `VOICEVOX-WEAR-0.5.0-arm64-v8a.apk`，86 MiB。

## 現在能做什麼

| 功能 | 說明 |
| --- | --- |
| 說話 | 輸入文字 → 俊達萌出聲；合成後立即播放，再點一次是停止 |
| 常用短語 | 首屏四顆膠囊，點一下即念；長按進編輯頁（最多 6 條） |
| 語音輸入 | 調系統識別器，說完直接念；手錶沒有識別器時只提示不可用 |
| 分享朗讀 | 其它應用分享文字、或選中文字點「朗讀」，進入應用即念 |
| 儲存音訊 | 長按「說話」把這次合成的 WAV 存進 `Music/VOICEVOX/` |
| 延時朗讀 | 10 / 30 / 60 分鐘後把當前這句念出來（前臺服務，息屏也念得完） |
| 音色 | 內建 `0.vvm` 的 **4 個角色 10 個說話 style 全部列出**：ずんだもん ノーマル(3)/あまあま(1)/ツンツン(7)/セクシー(5)、四國めたん ノーマル(2)/あまあま(0)/ツンツン(6)/セクシー(4)、春日部つむぎ ノーマル(8)、雨晴はう ノーマル(10) |
| 跨語種 | 中文 → 片假名（可關）；日語原樣走，純英文/數字透傳 |
| 使用者詞典 | 給專有名詞釘死片假名讀音，改完即時生效 |
| 引數 | 語速 0.5–2.0、音調 −0.15–0.15、抑揚 0–2.0 |
| 省電檔 | 單執行緒推理 + 16 kHz 輸出（下次啟動生效） |
| 音源管理 | 另外 27 個音源包不內建，按需聯網下載；也可從「檔案」匯入本地 `.vvm` |
| 系統 TTS | 上報 ja / zh / en 三種語言；語速、音高隨系統設定聯動 |
| 最近說的 | 本地儲存最近 12 條 |
| 外觀 | 深色模式（跟隨系統/淺色/深色）、自動取色（Android 12+ 跟隨桌布）、螢幕形狀（自動/圓形/方形）、下巴留白 |
| 語言 | 跟隨系統 / 簡體中文 / English / 日本語，切換後整個應用即時重建 |
| 互動 | 圓屏雙側留白、滾動時子項縮放透視、旋轉錶冠滾動 |

## 架構一圖

```
 ui/   Main · Settings · Voices · Phrases · Dictionary
 tts/  VoicevoxTtsService（系統 TTS 引擎身份）   alarm/ Scheduler · Receiver · SpeakAlarmService
        └──────────────┬──────────────────────────────────────┘
                engine/  Engine（唯一合成器 + 8MB 快取）· Installer · Prefs · UserDictStore
                audio/   Wav · Player（AudioTrack 流式）· Exporter（MediaStore）
                net/     VoicebankRepo（GitHub release）
                zh/      ZhJa（中文 → 片假名，唯一入口掛在 Engine.synthesize）
                ↓
       voicevoxcore-android 0.17.1（JNI）+ voicevox_onnxruntime 1.17.3
       assets/{dict 103MB, models/0.vvm 59MB, zh 詞表} → 首次啟動解包到 filesDir
```

三條設計紀律：`engine` 不認識 UI（靠進度回撥）、`audio` 不認識引擎（只吃 WAV 位元組）、跨語種只有一處入口（介面 / TTS / 鬧鐘共用）。
完整分層、執行緒模型、啟動時序、降級矩陣與擴充套件點見 **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**。

## 文件

| 文件 | 內容 |
| --- | --- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 分層與依賴方向、與手機版的對映、執行緒模型、冷啟動時序、合成資料流、狀態機與降級、儲存佈局、打包策略、擴充套件點、技術債 |
| [docs/API.md](docs/API.md) | 模組級介面：簽名、執行緒約束、失敗返回、不變數 |
| [docs/DECISIONS.md](docs/DECISIONS.md) | 決策記錄（ADR）：ARM64-only、style 全展示與 `STREAMING_TALK` bug、閃退根因、跨語種單入口、不做唱歌 / 不做壓體積、Tile 暫緩、鬧鐘方案、不引 AndroidX |
| [docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md) | 環境坑、驗證矩陣（能證明什麼 / 不能證明什麼）、硬約束清單、責任邊界 |
| [docs/32bit.md](docs/32bit.md) | 為什麼做不出 armeabi-v7a |
| [CHANGELOG.md](CHANGELOG.md) | 0.1.0 → 0.5.0 |
| [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) | 隨包元件與條款（`docs/licenses/` 為原文） |
| [LICENSE-SCOPE.md](LICENSE-SCOPE.md) | 哪些是 MIT、哪些不是 |
| [AI_DISCLOSURE.md](AI_DISCLOSURE.md) | AI 參與範圍與人的職責 |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 構建、改動流程、版本號規則、不要做的事 |

頂層六份文件與 `docs/API`、`docs/DEVELOPMENT-CONSTRAINTS` 都有五語版本（`.en` / `.ja` / `.ko` / `.zh-TW` 後綴）；架構與決策文件只有中文。

## 體積

Release 包（arm64-v8a，實測）**86 MiB / 90.5 MB**：

| 內容 | 大小 |
| --- | --- |
| Open JTalk 詞典 `sys.dic` 等 | 103 MB（壓縮後約 24 MB） |
| 內建音源 `0.vvm` | 59.3 MB（**不壓縮**，見下） |
| `libvoicevox_onnxruntime.so` | 15.3 MB |
| `libvoicevox_core_java_api.so` + `libc++_shared.so` | 5.4 MB |
| 程式碼 / 資源 / Gson | 約 1 MB |

首次啟動會把詞典和 `0.vvm` 從 APK 解到 `filesDir`（約 165 MB），裝置上要留夠空間；第二次啟動直接複用（`bundle.txt` marker + 檔案長度比對）。`0.vvm` 用 `noCompress` 存是刻意的：只有不壓縮才能拿到真實長度做「已解包」判斷，否則每次冷啟動都要重拷 59 MB。

## 關於 32 位

**當前只出 arm64-v8a。** 不是構建設定的問題：VOICEVOX 官方 `voicevoxcore-android` 只有 `arm64-v8a` / `x86_64` 兩套 `.so`，配套 onnxruntime 也只有 `android-arm64` / `android-x64`，而 0.17.1 的模型容器依賴 VOICEVOX 自建（未公開）的 ORT 分支。完整推導見 [docs/32bit.md](docs/32bit.md)。

```bash
adb shell getprop ro.product.cpu.abilist   # 確認裝置 ABI
```

## 構建

```bash
# 1) 拉資產（詞典 23.6MB + 0.vvm 59.3MB + onnxruntime 15.3MB + core AAR）
tools/fetch-assets.sh

# 2) 編譯（JDK 17、Android SDK 34）
./gradlew :app:assembleRelease
# 產物：app/build/outputs/apk/release/app-arm64-v8a-release.apk
```

不入庫、靠指令碼還原的目錄：`app/src/main/assets/{dict,models,licenses}`、`app/src/main/jniLibs/`、`app/libs/*.aar`。
只出別的 ABI 時用 `-Pwear.abis`（前提是 jniLibs 裡有對應的 `.so`）。

### 簽名

釋出出來的 APK 是 **debug 簽名**（`CN=Android Debug`）。原因很簡單：正式 keystore 不入庫，構建環境裡沒有它，
`app/build.gradle.kts` 就按「有 `NAS_*` 環境變數用正式簽名、沒有就退回 debug」處理。

想用自己的簽名，配好四個環境變數再構建：

```bash
export NAS_KEYSTORE_PATH=/path/to/release.jks NAS_KEYSTORE_PASSWORD=... \
       NAS_KEY_ALIAS=... NAS_KEY_PASSWORD=...
```

⚠️ 換籤名等於換應用身份：已安裝舊包的裝置必須先解除安裝，**設定、使用者詞典、已下載的音源、系統 TTS 引擎選擇都會丟**。
所以本倉庫的 release 一直沿用同一把 debug key 做過渡，等願意承擔一次重灌再切正式簽名。

## 已知未做

- **Wear Tile**：需要 `androidx.wear.tiles`，與 vendored uikit 的 `android.useAndroidX=false` 衝突，且國內手錶多為魔改 Wear。理由與做法見 [ADR-0007](docs/DECISIONS.md)。
- **繼續壓體積**：當前 86 MiB 視為可接受（[ADR-0006](docs/DECISIONS.md)）。

## 許可

程式碼 **MIT**（[LICENSE](LICENSE)）。音源、ONNX Runtime、詞典各有條款，不是 MIT —— 分發或公開生成音訊前請讀 [LICENSE-SCOPE.md](LICENSE-SCOPE.md) 與 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。公開發布合成音訊時署名 `VOICEVOX:ずんだもん`。
