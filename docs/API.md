# 内部 API

**简体中文** · [繁體中文](API.zh-TW.md) · [English](API.en.md) · [日本語](API.ja.md) · [한국어](API.ko.md)

这里写的是**模块之间的接口**：谁可以被谁调用、必须跑在哪个线程、失败时返回什么。
不是对外协议——本应用不提供 HTTP 服务（手机版有，手表版没有，见 [DECISIONS.md](DECISIONS.md) ADR-0006）。

阅读顺序建议：`Engine` → `audio` → `tts` → 其余。

---

## engine/Engine.kt

进程内唯一合成器。所有调用方共用同一份模型与同一个锁。

| 成员 | 签名 | 线程 | 说明 |
| --- | --- | --- | --- |
| `ensure` | `(Context, onProgress: (String, Int) -> Unit = {_,_->}) -> Unit` | **必须后台** | 阻塞直到就绪；已就绪立即返回；`onProgress` 在主线程之外的调用线程上回调，调用方自己 `ui.post` |
| `synthesize` | `(text: String, styleId: Int, speed: Float, pitch: Float, intonation: Float) -> ByteArray` | **必须后台** | 返回 WAV 字节；未就绪抛 `IllegalStateException("引擎尚未就绪")` |
| `synthesize` | `(text, styleId, prefs: Prefs) -> ByteArray` | 同上 | 取 `prefs` 的三个参数，最常用重载 |
| `styles` / `visibleStyles` | `() -> List<Style>` | 任意 | 当前等价：都返回已装载的全部说话 style（按角色名、再按 styleId 排序） |
| `isReady` | `() -> Boolean` | 任意 | `synthesizer != null` |
| `loadModel` | `(File) -> Boolean` | 后台 | 热装载；失败返回 false 且不留半装状态 |
| `removeModel` | `(File) -> Boolean` | 后台 | 先卸载再删文件；内置音源由 UI 拦住，这里不判断 |
| `applyUserDict` | `(Context) -> Boolean` | 后台 | 词典改完就地重挂 `useUserDict`，**不需要**重启引擎 |
| `lastWav` | `() -> ByteArray?` | 任意 | 最近一次合成结果，给导出用 |
| `isLowPower` | `() -> Boolean` | 任意 | 初始化时读取的省电档快照 |
| `modelsDir` | `() -> File?` | 任意 | 音源目录，未初始化时为 null |
| `builtinModelNames` | `() -> Set<String>` | 任意 | 目前恒为 `{"0.vvm"}` |

`Style` 数据类：`styleId`、`character`、`name`、`model: File`、`builtin: Boolean`，`label = "角色・style"`。

**不变量**

- 缓存 key 必须覆盖所有影响输出的参数：`styleId|speed|pitch|intonation|sampleRate|spoken`。加参数必须同步加进 key。
- `sampleRate` 与 `lowPower` 只在 `ensure()` 里读一次。改省电档要重启应用。
- `refreshStyles()` 只剔除 `SING` / `SINGING_TEACHER` / `FRAME_DECODE`；**`STREAMING_TALK` 是正常说话 style，不能过滤**（0.17.1 的 `0.vvm` 里 10 条全是这个类型，过滤了就空列表）。

## engine/Installer.kt

| 成员 | 说明 |
| --- | --- |
| `ensureInstalled(context, onProgress): Paths` | 把 `assets/dict` 与 `assets/models/*.vvm` 铺到 `filesDir/voicevox/`；`bundle.txt` 命中且词典目录存在则跳过 |
| `builtinModelNames(): Set<String>` | 内置音源文件名，UI 据此禁删 |
| `BUNDLE_VERSION = "0.17.1-w1"` | 换内置资产必须改这个值 |

拷贝用 `.part` + rename，中断不会留下半个文件被当成完整文件用。

## engine/Prefs.kt

`SharedPreferences("voicevox_wear")`。全部字段带默认值与范围钳制：

| 字段 | 类型 | 默认 | 范围 |
| --- | --- | --- | --- |
| `styleId` | Int | `DEFAULT_STYLE`（3，ずんだもん ノーマル） | 任意，使用前由 `ensureStyleAvailable`/TTS 校验 |
| `speed` | Float | 1.0 | 0.5 – 2.0 |
| `pitch` | Float | 0.0 | −0.15 – 0.15 |
| `intonation` | Float | 1.0 | 0 – 2.0 |
| `zhToJa` | Boolean | true | 跨语种开关 |
| `lowPower` | Boolean | false | 单线程 + 16 kHz，下次启动生效 |
| `lastText` | String | 空 | 最近一次要念的文本 |
| `phrases()` / `savePhrases()` | List<String> | `["我到了","稍等一下","好的"]` | 上限 6 条，JSON 存 |
| `history()` / `pushHistory()` | List<String> | 空 | 12 条，头部最新 |

JSON 解析失败一律回落默认值，不抛异常。

## engine/UserDictStore.kt

`filesDir/user_dict.json`，格式 `[{"surface","pronunciation","accent"}]`。

| 成员 | 说明 |
| --- | --- |
| `list(context): List<Word>` | 读失败返回空表 |
| `add(context, surface, pronunciation): Boolean` | **先用 `UserDictWord(...)` 试构造校验读音**，非法直接 false；同 surface 覆盖 |
| `remove(context, surface)` | 删一条 |
| `toCore(context): UserDict?` | 空表返回 null（调用方就不要挂载）；组装失败也返回 null |

读音必须是片假名。UI 的两步输入（先词、再读音）就是为了这个约束服务的。

## zh/ZhJa.kt

中文 → 片假名的音素器。纯函数 + 一份懒加载词表。

| 成员 | 说明 |
| --- | --- |
| `attach(context)` | `WearApp.onCreate` 调；之后 `engine()` 才能读偏好与 assets |
| `engine(text): String` | **唯一对外入口**。开关关、无汉字、含假名、词表读失败 → 原样返回 |
| `shouldConvert(text)` | `hasHan && !hasKana` |
| `stripTones` / `pinyinToKana` / `hasHan` / `hasKana` / `isHan` | 供测试与调试用 |

词表：`assets/zh/chars.tsv`（2.7 万单字，`字\t拼音`）、`assets/zh/phrases.tsv`（3.6 万词组，`词\t拼音 拼音`）。
词组优先、最长 4 字回退到 2 字、再回退单字；都查不到就保留原字交给 OpenJTalk。

**已知局限**：短元音、`-n/-ng` 都收 `ン`、`e` 归 `オ` 列、完全无声调。这是音段近似，目标是「日语音库能把中文念得听懂」，不是标准日语借音。

## audio/Wav.kt

只解析 VOICEVOX 产出的 RIFF/PCM16。

```kotlin
data class Info(sampleRate: Int, channels: Int, dataOffset: Int, dataLength: Int) {
    val durationMs: Long
}
fun parse(bytes: ByteArray): Info?   // 不是 WAV / 缺 fmt 或 data → null
```

按块遍历而不是硬编码 44 字节头，兼容 `fmt ` 的扩展字段（`cbSize`、`fact`）。

## audio/Player.kt

| 成员 | 说明 |
| --- | --- |
| `play(wav, onState: (Boolean) -> Unit = {})` | `stop()` 后重建 `AudioTrack`（流模式），**立刻在主线程回调 `onState(true)`**，播放线程结束/被打断时回调 `onState(false)` |
| `stop()` | 置停止位、pause/flush、中断线程 |
| `isPlaying()` | 当前是否有声音 |

播放结束前会等缓冲区尾巴放完（`tailMs = 缓冲时长 + 120 ms`），否则最后一个音节被切。`onState` 可能来自播放线程，UI 里要 `ui.post`。

## audio/Exporter.kt

`save(context, wav, baseName): String`，返回面向用户的路径。

- Android 10+：`MediaStore.Audio` 插入 `Music/VOICEVOX/<name>.wav`，`IS_PENDING=1 → 写入 → 0`，**不需要存储权限**。
- Android 9 及以下：写 `getExternalFilesDir(Music)`（本工程 minSdk 26，这条分支实际会命中 26–28）。

失败抛异常，调用方捕获后提示「保存失败：原因」。

## net/VoicebankRepo.kt

| 成员 | 说明 |
| --- | --- |
| `list(): List<Asset>` | 读 GitHub `VOICEVOX/voicevox_vvm` 的 `0.17.1` release 资产；**过滤 `s*.vvm`**（歌声库） |
| `download(asset, dest, onProgress: (Int) -> Unit)` | 先写 `.part` 再 rename；进度按字节 |
| `Asset(name, size, url)` / `sizeText` | 供列表显示 |

不校验签名：文件由 core 在装载时解析 meta，坏包在 `loadVoiceModel` 那步失败，不会把引擎带崩。

## tts/VoicevoxTtsService.kt

系统 TTS 引擎（`TextToSpeechService`）。对外契约：

| 回调 | 行为 |
| --- | --- |
| `onGetVoices` | 每门语言一条占位 voice（默认音色回查用）+ 每个 style × 3 门语言一条 `voicevox-<styleId>-<suffix>` |
| `onGetDefaultVoiceNameFor` | 返回该语言的占位名 |
| `onIsValidVoiceName` / `onLoadVoice` | 只认 `voicevox-*` 模式且 styleId 在当前列表内 |
| `onIsLanguageAvailable` / `onLoadLanguage` | ja / zh / en；国家码由 `TtsCompat.availability` 判定 |
| `onSynthesizeText` | **Binder 线程立刻返回**，合成丢给 `worker` 单线程执行 |
| `onStop` | `stopRequested=true; generation++`，正在合成的分块会在下一个检查点退出 |

音色优先级：系统里选中的 voice > `Prefs.styleId` > 列表第一个。
语速/音高：系统值乘/加在应用基线上（`rate/100` 与 `log2(pitch/100)`），两边都生效。
合成结果按 `callback.start(sampleRate, ENCODING_PCM_16BIT, channels)` → `audioAvailable(...)` 分块流出，并按块调 `rangeStart` 上报字幕进度。

**线程约束**：不要在 Binder 线程里做任何重活，否则调用方会先超时判「没声音」。

## tts/TtsCompat.kt

纯函数集合：`placeholderVoiceName` / `defaultVoiceName` / `styleIdOf` / `availability`。集中放「voice 名字的字符串协议」，避免 UI 与服务各写一份。

## tts/TtsCheckDataActivity.kt

应答老式 `CHECK_TTS_DATA` 探测（华为 EMUI / HarmonyOS 设首选引擎前会先问），无界面（`Theme.NoDisplay`）。

## alarm/

| 成员 | 说明 |
| --- | --- |
| `AlarmScheduler.schedule(context, minutes, text)` | `RTC_WAKEUP`；有精确闹钟权限用 `setExactAndAllowWhileIdle`，否则 `setAndAllowWhileIdle` |
| `AlarmScheduler.cancel(context)` | 取消同一个 `requestCode`（1001） |
| `AlarmReceiver` | 只负责 `startForegroundService`，不做合成 |
| `SpeakAlarmService` | 前台服务（`mediaPlayback`）：`startForeground` → 后台线程 `ensure` + `synthesize` + `Player.play`；播放结束、异常、或 60 秒看门狗触发时 `stopSelf()` |

`alarm_speaking` 通知渠道为 `IMPORTANCE_LOW`（不响铃，只是让进程活着）。

## ui/

| 类 | 职责 |
| --- | --- |
| `Locales` | 语言常量 + `wrap(Context)`；Application 与 Activity 都调 |
| `BaseActivity` | `attachBaseContext` 换语言、`onCreate` 补窗口底色 |
| `MainActivity` | 状态机（`warming`/`synthesizing`/`lastError`）、短语胶囊、语音输入、导出、`ACTION_SEND`/`ACTION_PROCESS_TEXT`、`showFallback` |
| `SettingsActivity` | 音色、三参数、跨语种、短语、词典、延时朗读、省电档、外观（主题/取色/形状/下巴）、语言、音源入口、关于 |
| `VoicesActivity` | 已装列表（内置禁删）、远程下载、SAF 导入 |
| `PhrasesActivity` | 短语增删（上限 6） |
| `DictionaryActivity` | 两步输入加词、长按删除；改完调 `Engine.applyUserDict` |

uikit 里被用到的控件：`UikitButton`、`UikitListItem`、`UikitSlider`、`UikitProgressBar`、`UikitPickerActivity`、`UikitFullInputActivity`、`UikitFullListActivity`、`UikitFullConfirmActivity`、`UikitFullTextActivity`、`UikitTheme`、`UikitUi`、`UikitConfig`、`WearHardwareUtils`。

> `UikitProgressBar` **只能代码创建**（只有单参构造），进 XML 会在 `setContentView` 抛 `InflateException`。
