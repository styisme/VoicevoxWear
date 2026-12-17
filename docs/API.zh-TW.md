# 內部 API

**繁體中文** · [簡體中文](API.md) · [English](API.en.md) · [日本語](API.ja.md) · [한국어](API.ko.md)

這裡寫的是**模組之間的介面**：誰可以被誰呼叫、必須跑在哪個執行緒、失敗時返回什麼。
不是對外協議——本應用不提供 HTTP 服務（手機版有，手錶版沒有，見 [DECISIONS.md](DECISIONS.md) ADR-0006）。

閱讀順序建議：`Engine` → `audio` → `tts` → 其餘。

---

## engine/Engine.kt

程序內唯一合成器。所有呼叫方共用同一份模型與同一個鎖。

| 成員 | 簽名 | 執行緒 | 說明 |
| --- | --- | --- | --- |
| `ensure` | `(Context, onProgress: (String, Int) -> Unit = {_,_->}) -> Unit` | **必須後臺** | 阻塞直到就緒；已就緒立即返回；`onProgress` 在主執行緒之外的呼叫執行緒上回撥，呼叫方自己 `ui.post` |
| `synthesize` | `(text: String, styleId: Int, speed: Float, pitch: Float, intonation: Float) -> ByteArray` | **必須後臺** | 返回 WAV 位元組；未就緒拋 `IllegalStateException("引擎尚未就緒")` |
| `synthesize` | `(text, styleId, prefs: Prefs) -> ByteArray` | 同上 | 取 `prefs` 的三個引數，最常用過載 |
| `styles` / `visibleStyles` | `() -> List<Style>` | 任意 | 當前等價：都返回已裝載的全部說話 style（按角色名、再按 styleId 排序） |
| `isReady` | `() -> Boolean` | 任意 | `synthesizer != null` |
| `loadModel` | `(File) -> Boolean` | 後臺 | 熱裝載；失敗返回 false 且不留半裝狀態 |
| `removeModel` | `(File) -> Boolean` | 後臺 | 先解除安裝再刪檔案；內建音源由 UI 攔住，這裡不判斷 |
| `applyUserDict` | `(Context) -> Boolean` | 後臺 | 詞典改完就地重掛 `useUserDict`，**不需要**重啟引擎 |
| `lastWav` | `() -> ByteArray?` | 任意 | 最近一次合成結果，給匯出用 |
| `isLowPower` | `() -> Boolean` | 任意 | 初始化時讀取的省電檔快照 |
| `modelsDir` | `() -> File?` | 任意 | 音源目錄，未初始化時為 null |
| `builtinModelNames` | `() -> Set<String>` | 任意 | 目前恆為 `{"0.vvm"}` |

`Style` 資料類：`styleId`、`character`、`name`、`model: File`、`builtin: Boolean`，`label = "角色・style"`。

**不變數**

- 快取 key 必須覆蓋所有影響輸出的引數：`styleId|speed|pitch|intonation|sampleRate|spoken`。加引數必須同步加進 key。
- `sampleRate` 與 `lowPower` 只在 `ensure()` 裡讀一次。改省電檔要重啟應用。
- `refreshStyles()` 只剔除 `SING` / `SINGING_TEACHER` / `FRAME_DECODE`；**`STREAMING_TALK` 是正常說話 style，不能過濾**（0.17.1 的 `0.vvm` 裡 10 條全是這個型別，過濾了就空列表）。

## engine/Installer.kt

| 成員 | 說明 |
| --- | --- |
| `ensureInstalled(context, onProgress): Paths` | 把 `assets/dict` 與 `assets/models/*.vvm` 鋪到 `filesDir/voicevox/`；`bundle.txt` 命中且詞典目錄存在則跳過 |
| `builtinModelNames(): Set<String>` | 內建音原始檔名，UI 據此禁刪 |
| `BUNDLE_VERSION = "0.17.1-w1"` | 換內建資產必須改這個值 |

複製用 `.part` + rename，中斷不會留下半個檔案被當成完整檔案用。

## engine/Prefs.kt

`SharedPreferences("voicevox_wear")`。全部欄位帶預設值與範圍鉗制：

| 欄位 | 型別 | 預設 | 範圍 |
| --- | --- | --- | --- |
| `styleId` | Int | `DEFAULT_STYLE`（3，ずんだもん ノーマル） | 任意，使用前由 `ensureStyleAvailable`/TTS 校驗 |
| `speed` | Float | 1.0 | 0.5 – 2.0 |
| `pitch` | Float | 0.0 | −0.15 – 0.15 |
| `intonation` | Float | 1.0 | 0 – 2.0 |
| `zhToJa` | Boolean | true | 跨語種開關 |
| `lowPower` | Boolean | false | 單執行緒 + 16 kHz，下次啟動生效 |
| `lastText` | String | 空 | 最近一次要念的文字 |
| `phrases()` / `savePhrases()` | List<String> | `["我到了","稍等一下","好的"]` | 上限 6 條，JSON 存 |
| `history()` / `pushHistory()` | List<String> | 空 | 12 條，頭部最新 |

JSON 解析失敗一律回落預設值，不拋異常。

## engine/UserDictStore.kt

`filesDir/user_dict.json`，格式 `[{"surface","pronunciation","accent"}]`。

| 成員 | 說明 |
| --- | --- |
| `list(context): List<Word>` | 讀失敗返回空表 |
| `add(context, surface, pronunciation): Boolean` | **先用 `UserDictWord(...)` 試構造校驗讀音**，非法直接 false；同 surface 覆蓋 |
| `remove(context, surface)` | 刪一條 |
| `toCore(context): UserDict?` | 空表返回 null（呼叫方就不要掛載）；組裝失敗也返回 null |

讀音必須是片假名。UI 的兩步輸入（先詞、再讀音）就是為了這個約束服務的。

## zh/ZhJa.kt

中文 → 片假名的音素器。純函式 + 一份懶載入詞表。

| 成員 | 說明 |
| --- | --- |
| `attach(context)` | `WearApp.onCreate` 調；之後 `engine()` 才能讀偏好與 assets |
| `engine(text): String` | **唯一對外入口**。開關關、無漢字、含假名、詞表讀失敗 → 原樣返回 |
| `shouldConvert(text)` | `hasHan && !hasKana` |
| `stripTones` / `pinyinToKana` / `hasHan` / `hasKana` / `isHan` | 供測試與除錯用 |

詞表：`assets/zh/chars.tsv`（2.7 萬單字，`字\t拼音`）、`assets/zh/phrases.tsv`（3.6 萬片語，`詞\t拼音 拼音`）。
片語優先、最長 4 字回退到 2 字、再回退單字；都查不到就保留原字交給 OpenJTalk。

**已知侷限**：短母音、`-n/-ng` 都收 `ン`、`e` 歸 `オ` 列、完全無聲調。這是音段近似，目標是「日語音庫能把中文念得聽懂」，不是標準日語借音。

## audio/Wav.kt

只解析 VOICEVOX 產出的 RIFF/PCM16。

```kotlin
data class Info(sampleRate: Int, channels: Int, dataOffset: Int, dataLength: Int) {
    val durationMs: Long
}
fun parse(bytes: ByteArray): Info?   // 不是 WAV / 缺 fmt 或 data → null
```

按塊遍歷而不是硬編碼 44 位元組頭，相容 `fmt ` 的擴充套件欄位（`cbSize`、`fact`）。

## audio/Player.kt

| 成員 | 說明 |
| --- | --- |
| `play(wav, onState: (Boolean) -> Unit = {})` | `stop()` 後重建 `AudioTrack`（流模式），**立刻在主執行緒回撥 `onState(true)`**，播放執行緒結束/被打斷時回撥 `onState(false)` |
| `stop()` | 置停止位、pause/flush、中斷執行緒 |
| `isPlaying()` | 當前是否有聲音 |

播放結束前會等緩衝區尾巴放完（`tailMs = 緩衝時長 + 120 ms`），否則最後一個音節被切。`onState` 可能來自播放執行緒，UI 裡要 `ui.post`。

## audio/Exporter.kt

`save(context, wav, baseName): String`，返回面向使用者的路徑。

- Android 10+：`MediaStore.Audio` 插入 `Music/VOICEVOX/<name>.wav`，`IS_PENDING=1 → 寫入 → 0`，**不需要儲存許可權**。
- Android 9 及以下：寫 `getExternalFilesDir(Music)`（本工程 minSdk 26，這條分支實際會命中 26–28）。

失敗拋異常，呼叫方捕獲後提示「儲存失敗：原因」。

## net/VoicebankRepo.kt

| 成員 | 說明 |
| --- | --- |
| `list(): List<Asset>` | 讀 GitHub `VOICEVOX/voicevox_vvm` 的 `0.17.1` release 資產；**過濾 `s*.vvm`**（歌聲庫） |
| `download(asset, dest, onProgress: (Int) -> Unit)` | 先寫 `.part` 再 rename；進度按位元組 |
| `Asset(name, size, url)` / `sizeText` | 供列表顯示 |

不校驗簽名：檔案由 core 在裝載時解析 meta，壞包在 `loadVoiceModel` 那步失敗，不會把引擎帶崩。

## tts/VoicevoxTtsService.kt

系統 TTS 引擎（`TextToSpeechService`）。對外契約：

| 回撥 | 行為 |
| --- | --- |
| `onGetVoices` | 每門語言一條佔位 voice（預設音色回查用）+ 每個 style × 3 門語言一條 `voicevox-<styleId>-<suffix>` |
| `onGetDefaultVoiceNameFor` | 返回該語言的佔位名 |
| `onIsValidVoiceName` / `onLoadVoice` | 只認 `voicevox-*` 模式且 styleId 在當前列表內 |
| `onIsLanguageAvailable` / `onLoadLanguage` | ja / zh / en；國家碼由 `TtsCompat.availability` 判定 |
| `onSynthesizeText` | **Binder 執行緒立刻返回**，合成丟給 `worker` 單執行緒執行 |
| `onStop` | `stopRequested=true; generation++`，正在合成的分塊會在下一個檢查點退出 |

音色優先順序：系統裡選中的 voice > `Prefs.styleId` > 列表第一個。
語速/音高：系統值乘/加在應用基線上（`rate/100` 與 `log2(pitch/100)`），兩邊都生效。
合成結果按 `callback.start(sampleRate, ENCODING_PCM_16BIT, channels)` → `audioAvailable(...)` 分塊流出，並按塊調 `rangeStart` 上報字幕進度。

**執行緒約束**：不要在 Binder 執行緒裡做任何重活，否則呼叫方會先超時判「沒聲音」。

## tts/TtsCompat.kt

純函式集合：`placeholderVoiceName` / `defaultVoiceName` / `styleIdOf` / `availability`。集中放「voice 名字的字串協議」，避免 UI 與服務各寫一份。

## tts/TtsCheckDataActivity.kt

應答老式 `CHECK_TTS_DATA` 探測（華為 EMUI / HarmonyOS 設首選引擎前會先問），無介面（`Theme.NoDisplay`）。

## alarm/

| 成員 | 說明 |
| --- | --- |
| `AlarmScheduler.schedule(context, minutes, text)` | `RTC_WAKEUP`；有精確鬧鐘許可權用 `setExactAndAllowWhileIdle`，否則 `setAndAllowWhileIdle` |
| `AlarmScheduler.cancel(context)` | 取消同一個 `requestCode`（1001） |
| `AlarmReceiver` | 只負責 `startForegroundService`，不做合成 |
| `SpeakAlarmService` | 前臺服務（`mediaPlayback`）：`startForeground` → 後臺執行緒 `ensure` + `synthesize` + `Player.play`；播放結束、異常、或 60 秒看門狗觸發時 `stopSelf()` |

`alarm_speaking` 通知渠道為 `IMPORTANCE_LOW`（不響鈴，只是讓程序活著）。

## ui/

| 類 | 職責 |
| --- | --- |
| `Locales` | 語言常量 + `wrap(Context)`；Application 與 Activity 都調 |
| `BaseActivity` | `attachBaseContext` 換語言、`onCreate` 補視窗底色 |
| `MainActivity` | 狀態機（`warming`/`synthesizing`/`lastError`）、短語膠囊、語音輸入、匯出、`ACTION_SEND`/`ACTION_PROCESS_TEXT`、`showFallback` |
| `SettingsActivity` | 音色、三引數、跨語種、短語、詞典、延時朗讀、省電檔、外觀（主題/取色/形狀/下巴）、語言、音源入口、關於 |
| `VoicesActivity` | 已裝列表（內建禁刪）、遠端下載、SAF 匯入 |
| `PhrasesActivity` | 短語增刪（上限 6） |
| `DictionaryActivity` | 兩步輸入加詞、長按刪除；改完調 `Engine.applyUserDict` |

uikit 裡被用到的控制元件：`UikitButton`、`UikitListItem`、`UikitSlider`、`UikitProgressBar`、`UikitPickerActivity`、`UikitFullInputActivity`、`UikitFullListActivity`、`UikitFullConfirmActivity`、`UikitFullTextActivity`、`UikitTheme`、`UikitUi`、`UikitConfig`、`WearHardwareUtils`。

> `UikitProgressBar` **只能程式碼建立**（只有單參構造），進 XML 會在 `setContentView` 拋 `InflateException`。
