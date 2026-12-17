# 更新日誌

**繁體中文** · [简体中文](CHANGELOG.md) · [English](CHANGELOG.en.md) · [日本語](CHANGELOG.ja.md) · [한국어](CHANGELOG.ko.md)

版本號規則：語義化版本，`versionCode = 主*10000 + 次*100 + 修訂`（0.4.0 → 400）。
每個 tag 對應一個 GitHub Release，產物為 `VOICEVOX-WEAR-<version>-arm64-v8a.apk`。

---

## 0.5.0 — 2026-12-17

介面語言補齊到五種，和文件、Wiki 對齊。

**新增**

- 介面語言加入 **繁體中文** 與 **한국어**：設定 → 語言 共六項（跟隨系統 / 简体中文 / 繁體中文 / English / 日本語 / 한국어）
- 新增 `values-zh-rTW`、`values-ko`：104 個 key 五語齊平，沒有回落到英文的條目
- `Locales` 增加 `TW`（`Locale.TRADITIONAL_CHINESE`）與 `KO`（`Locale.KOREAN`）；Application 與 Activity 走同一套 `wrap()`，前景服務的通知文案同步切換
- `resourceConfigurations` 擴到 `[zh, zh-rTW, ja, en, ko]`，uikit 自帶的其它語種資源仍被裁掉

**說明**

- 繁體由 OpenCC（`s2twp`）從簡體機械轉換，術語與 Wiki 一致（設定 / 音源 / 說話）
- 韓語為人工翻譯；ずんだもん、VOICEVOX 等專名保留原文
- 系統語言設為 `zh-TW` 或 `ko` 的機器，安裝後預設就是對應語言
- 包體 86.4 MiB（+10 KB），`0.vvm` 仍以 `Stored` 打包

**已知限制**

- 切換語言仍靠重建 Activity
- 系統 TTS 的對外語言回報未改，仍是 ja / zh / en——音源只有日語模型，把韓語報給系統會讓別的 App 派來讀不了的內容

## 0.4.0 — 2026-12-17

除「繼續壓體積」外，把上一版列出的功能全部落地。

**新增**

- 常用短語膠囊：首屏四顆，點按即念；長按進編輯頁，最多 6 條（`PhrasesActivity`）
- 語音輸入：`RecognizerIntent` 調系統識別器，識別結果直接合成（手錶無識別器時提示不可用，不崩）
- 分享朗讀：`ACTION_SEND` / `ACTION_PROCESS_TEXT` 進入即念，不用再點一次
- 匯出 WAV：長按「說話」把這次合成寫入 `Music/VOICEVOX/`（Android 10+ 走 MediaStore，無儲存許可權）
- 延時朗讀：10 / 30 / 60 分鐘後朗讀當前文字；`AlarmManager` + 前臺服務，無精確鬧鐘許可權時自動降級
- 使用者詞典：給專有名詞釘死片假名讀音，寫盤前先用 core 校驗，改完熱掛載（`Engine.applyUserDict`）
- 本地音源匯入：SAF 選 `.vvm`，拷入音源目錄並熱裝載
- 省電檔：單執行緒推理 + 16 kHz 輸出（下次啟動生效）
- 合成快取：8 MB `LruCache`，key 覆蓋 styleId/速度/音調/抑揚/取樣率/轉換後文字

**結構變化**

- 新增包：`alarm/`（Scheduler / Receiver / SpeakAlarmService）
- 新增類：`ui/PhrasesActivity`、`ui/DictionaryActivity`、`audio/Exporter`、`engine/UserDictStore`
- `Engine` 接管快取、取樣率、執行緒數、使用者詞典、`lastWav`

**許可權**

- 新增 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK`、`POST_NOTIFICATIONS`、`SCHEDULE_EXACT_ALARM`
- 不申請 `RECORD_AUDIO`：語音輸入由識別器應用錄音

**體積**：86 MiB / 90.5 MB（與 0.3.0 持平）

**已知未做**：Wear Tile（需 AndroidX 遷移，見 [docs/DECISIONS.md](docs/DECISIONS.md) ADR-0007）；繼續壓體積（使用者明確排除）

---

## 0.3.0 — 2026-12-16

**新增**

- 圓屏最佳化：按螢幕形狀給內容加左右留白，圓屏不被切角
- 自動取色：Android 12+ 跟隨桌布；開關可控
- 深色模式三檔：跟隨系統 / 淺色 / 深色；手動深色時補視窗底色
- 多語言：跟隨系統 / 簡體中文 / English / 日本語，切換後整應用重建
- 螢幕形狀：自動 / 圓形 / 方形；下巴留白開關
- 錶冠滾動：三個頁面都接 `bindRotaryEncoder`

**結構變化**

- 新增 `ui/BaseActivity`（`attachBaseContext` 換 Locale + 視窗底色）與 `Locales`
- `WearApp.attachBaseContext` 同步 wrap，保證 Service 通知文案跟隨語言
- 全部文案資源化：`values`(zh) / `values-en` / `values-ja` 各 100 條

**體積**：86 MiB / 90.5 MB

---

## 0.2.0 — 2026-12-16

**修**

- **啟動閃退**：`UikitProgressBar` 只有單參構造，放進 XML 使 `setContentView` 拋 `InflateException`。改為程式碼 `wheel.addView(...)`，並給 `buildUi()` 包 `try/catch` + `showFallback`

**新增**

- 跨語種：移植手機版 `ZhJa`（cn2kana 音節表 + pypinyin 單字 2.7 萬 + 片語 3.6 萬），掛在 `Engine.synthesize` 入口，介面與系統 TTS 共用
- 應用更名 `VOICEVOX WEAR`；圖示改為 VOICEVOX 官方綠底白色 V（`ic_launcher_v.png` 432×432 + 五檔 mipmap + adaptive icon）

**體積**：86 MiB / 90.5 MB

---

## 0.1.1 — 2026-12-16

**修**

- style 列表為空：0.17.1 的 style 型別是 `STREAMING_TALK` 而非 `TALK`，原來的 `== TALK` 過濾清空了列表。改為黑名單剔除 `SING` / `SINGING_TEACHER` / `FRAME_DECODE`

**變更**

- 內建 `0.vvm` 的 10 個說話 style 全部列出（4 角色），按角色分組、組內按 styleId 升序
- 刪除「顯示內建其它角色」開關

**體積**：86 MiB

---

## 0.1.0 — 2026-12-16

首個版本。

- 文字 → 語音本地推理（VOICEVOX CORE 0.17.1 + voicevox_onnxruntime 1.17.3）
- 介面基於 vendored `wear-uikit`，圓屏留白 + 滾輪縮放 + 錶冠滾動
- 內建 `0.vvm` 與 Open JTalk 詞典，首次啟動解包到 `filesDir`
- 語速 / 音調 / 抑揚三引數
- 音源聯網下載（讀 `VOICEVOX/voicevox_vvm` release，過濾 `s*.vvm`）
- 系統 TTS 引擎身份，上報 ja / zh / en
- 最近 12 條歷史

**體積**：86 MiB，arm64-v8a
