# Internal API

**English** · [简体中文](API.md) · [繁體中文](API.zh-TW.md) · [日本語](API.ja.md) · [한국어](API.ko.md)

This documents **interfaces between modules**: who may call whom, which thread it must run on, and what a failure returns.
It is not an external protocol — this app serves no HTTP API (the phone app has one, the watch app does not; see ADR-0006 in [DECISIONS.md](DECISIONS.md)).

Suggested reading order: `Engine` → `audio` → `tts` → the rest.

---

## engine/Engine.kt

The single synthesizer in the process. All callers share one model and one lock.

| Member | Signature | Thread | Notes |
| --- | --- | --- | --- |
| `ensure` | `(Context, onProgress: (String, Int) -> Unit = {_,_->}) -> Unit` | **background required** | Blocks until ready; returns at once if already ready; `onProgress` fires on the calling thread (not main), so callers must `ui.post` |
| `synthesize` | `(text: String, styleId: Int, speed: Float, pitch: Float, intonation: Float) -> ByteArray` | **background required** | Returns WAV bytes; throws `IllegalStateException("engine not ready")` when not ready |
| `synthesize` | `(text, styleId, prefs: Prefs) -> ByteArray` | same | Takes the three parameters from `prefs`; the common overload |
| `styles` / `visibleStyles` | `() -> List<Style>` | any | Currently equivalent: all loaded talking styles (sorted by character, then styleId) |
| `isReady` | `() -> Boolean` | any | `synthesizer != null` |
| `loadModel` | `(File) -> Boolean` | background | Hot load; returns false on failure leaving no half-loaded state |
| `removeModel` | `(File) -> Boolean` | background | Unloads then deletes; the built-in bank is blocked by the UI, not here |
| `applyUserDict` | `(Context) -> Boolean` | background | Re-attaches `useUserDict` in place after edits; **no** engine restart |
| `lastWav` | `() -> ByteArray?` | any | Result of the latest synthesis, for export |
| `isLowPower` | `() -> Boolean` | any | Snapshot of battery saver read at init |
| `modelsDir` | `() -> File?` | any | Voice bank directory; null before init |
| `builtinModelNames` | `() -> Set<String>` | any | Currently always `{"0.vvm"}` |

`Style` data class: `styleId`, `character`, `name`, `model: File`, `builtin: Boolean`, `label = "character・style"`.

**Invariants**

- The cache key must cover every parameter that affects output: `styleId|speed|pitch|intonation|sampleRate|spoken`. A new parameter must be added to the key in the same change.
- `sampleRate` and `lowPower` are read once in `ensure()`. Changing battery saver requires an app restart.
- `refreshStyles()` only drops `SING` / `SINGING_TEACHER` / `FRAME_DECODE`; **`STREAMING_TALK` is a normal talking style and must not be filtered** (all 10 entries in 0.17.1's `0.vvm` are that type; filtering gives an empty list).

## engine/Installer.kt

| Member | Notes |
| --- | --- |
| `ensureInstalled(context, onProgress): Paths` | Copies `assets/dict` and `assets/models/*.vvm` into `filesDir/voicevox/`; skips when `bundle.txt` matches and the dictionary directory exists |
| `builtinModelNames(): Set<String>` | Built-in bank names; the UI uses them to forbid deletion |
| `BUNDLE_VERSION = "0.17.1-w1"` | Must change whenever bundled assets change |

Copies use `.part` + rename, so an interruption never leaves a half file treated as complete.

## engine/Prefs.kt

`SharedPreferences("voicevox_wear")`. Every field has a default and range clamping:

| Field | Type | Default | Range |
| --- | --- | --- | --- |
| `styleId` | Int | `DEFAULT_STYLE` (3, ずんだもん ノーマル) | any; validated by `ensureStyleAvailable` / TTS before use |
| `speed` | Float | 1.0 | 0.5 – 2.0 |
| `pitch` | Float | 0.0 | −0.15 – 0.15 |
| `intonation` | Float | 1.0 | 0 – 2.0 |
| `zhToJa` | Boolean | true | Cross-lingual switch |
| `lowPower` | Boolean | false | Single thread + 16 kHz, effective on next launch |
| `lastText` | String | empty | Last text to speak |
| `phrases()` / `savePhrases()` | List<String> | `["我到了","稍等一下","好的"]` | Max 6, stored as JSON |
| `history()` / `pushHistory()` | List<String> | empty | 12 entries, newest first |

JSON parse failures always fall back to defaults; no exceptions escape.

## engine/UserDictStore.kt

`filesDir/user_dict.json`, format `[{"surface","pronunciation","accent"}]`.

| Member | Notes |
| --- | --- |
| `list(context): List<Word>` | Returns an empty list on read failure |
| `add(context, surface, pronunciation): Boolean` | **Validates the reading by constructing `UserDictWord(...)` first**; invalid returns false; same surface overwrites |
| `remove(context, surface)` | Deletes one entry |
| `toCore(context): UserDict?` | Returns null for an empty table (callers then skip attaching); returns null if assembly fails |

Readings must be katakana. The two-step UI input (word, then reading) exists to serve that constraint.

## zh/ZhJa.kt

Chinese → katakana phonemizer. Pure functions plus one lazily loaded table.

| Member | Notes |
| --- | --- |
| `attach(context)` | Called from `WearApp.onCreate`; `engine()` can read prefs and assets only afterwards |
| `engine(text): String` | **The only public entry.** Returns input unchanged when the switch is off, there is no Han character, kana are present, or the table fails to load |
| `shouldConvert(text)` | `hasHan && !hasKana` |
| `stripTones` / `pinyinToKana` / `hasHan` / `hasKana` / `isHan` | For tests and debugging |

Tables: `assets/zh/chars.tsv` (27k single characters, `char\tpinyin`), `assets/zh/phrases.tsv` (36k phrases, `word\tpinyin pinyin`).
Phrases first, falling back from 4 characters to 2 then to a single character; if nothing matches the original character goes to Open JTalk.

**Known limits**: short vowels collapsed, `-n/-ng` both become `ン`, `e` lands in the `オ` column, no tones at all. This is a segmental approximation — the goal is "a Japanese voice bank makes Chinese intelligible", not standard Japanese loan phonology.

## audio/Wav.kt

Parses only RIFF/PCM16 produced by VOICEVOX.

```kotlin
data class Info(sampleRate: Int, channels: Int, dataOffset: Int, dataLength: Int) {
    val durationMs: Long
}
fun parse(bytes: ByteArray): Info?   // not WAV / missing fmt or data → null
```

Walks chunks instead of hard-coding a 44-byte header, so `fmt ` extensions (`cbSize`, `fact`) are tolerated.

## audio/Player.kt

| Member | Notes |
| --- | --- |
| `play(wav, onState: (Boolean) -> Unit = {})` | Rebuilds `AudioTrack` (streaming mode) after `stop()`; calls `onState(true)` **immediately on the main thread**; calls `onState(false)` when the playback thread finishes or is interrupted |
| `stop()` | Sets the stop flag, pause/flush, interrupts the thread |
| `isPlaying()` | Whether sound is playing now |

Before finishing it waits for the buffer tail (`tailMs = buffer duration + 120 ms`), otherwise the last syllable is cut. `onState` may come from the playback thread, so UI must `ui.post`.

## audio/Exporter.kt

`save(context, wav, baseName): String`, returning a user-facing path.

- Android 10+: inserts into `MediaStore.Audio` as `Music/VOICEVOX/<name>.wav` with `IS_PENDING=1 → write → 0`; **no storage permission needed**.
- Android 9 and below: writes to `getExternalFilesDir(Music)` (minSdk is 26 here, so the branch really covers 26–28).

Failures throw; callers catch and show "save failed: reason".

## net/VoicebankRepo.kt

| Member | Notes |
| --- | --- |
| `list(): List<Asset>` | Reads assets of the `0.17.1` release of `VOICEVOX/voicevox_vvm`; **filters `s*.vvm`** (singing banks) |
| `download(asset, dest, onProgress: (Int) -> Unit)` | Writes `.part` then renames; progress in bytes |
| `Asset(name, size, url)` / `sizeText` | For list display |

No signature check: core parses meta at load time, and a bad package fails at `loadVoiceModel` without taking the engine down.

## tts/VoicevoxTtsService.kt

The system TTS engine (`TextToSpeechService`). Contract:

| Callback | Behaviour |
| --- | --- |
| `onGetVoices` | One placeholder voice per language (used for default lookup) + one `voicevox-<styleId>-<suffix>` per style × 3 languages |
| `onGetDefaultVoiceNameFor` | Returns the placeholder name of that language |
| `onIsValidVoiceName` / `onLoadVoice` | Accepts only the `voicevox-*` pattern with a styleId in the current list |
| `onIsLanguageAvailable` / `onLoadLanguage` | ja / zh / en; country codes judged by `TtsCompat.availability` |
| `onSynthesizeText` | **Returns on the Binder thread immediately**; synthesis is queued to a single `worker` thread |
| `onStop` | `stopRequested=true; generation++`; the chunk being synthesised exits at the next checkpoint |

Voice priority: voice selected in the system > `Prefs.styleId` > first in the list.
Rate/pitch: system values are multiplied/added onto the app baseline (`rate/100` and `log2(pitch/100)`), so both apply.
Output flows as `callback.start(sampleRate, ENCODING_PCM_16BIT, channels)` → `audioAvailable(...)` in chunks, reporting `rangeStart` per chunk for subtitles.

**Thread constraint**: never do heavy work on the Binder thread, or the caller times out first and decides "no sound".

## tts/TtsCompat.kt

Pure functions: `placeholderVoiceName` / `defaultVoiceName` / `styleIdOf` / `availability`. The string protocol for voice names lives here so UI and service cannot drift.

## tts/TtsCheckDataActivity.kt

Answers the legacy `CHECK_TTS_DATA` probe (Huawei EMUI / HarmonyOS asks before letting you pick a preferred engine). No UI (`Theme.NoDisplay`).

## alarm/

| Member | Notes |
| --- | --- |
| `AlarmScheduler.schedule(context, minutes, text)` | `RTC_WAKEUP`; uses `setExactAndAllowWhileIdle` with exact-alarm permission, otherwise `setAndAllowWhileIdle` |
| `AlarmScheduler.cancel(context)` | Cancels the same `requestCode` (1001) |
| `AlarmReceiver` | Only calls `startForegroundService`, never synthesises |
| `SpeakAlarmService` | Foreground service (`mediaPlayback`): `startForeground` → background thread `ensure` + `synthesize` + `Player.play`; `stopSelf()` when playback ends, on error, or when the 60-second watchdog fires |

The `alarm_speaking` channel is `IMPORTANCE_LOW` (silent; it only keeps the process alive).

## ui/

| Class | Responsibility |
| --- | --- |
| `Locales` | Language constants + `wrap(Context)`; called by both Application and Activities |
| `BaseActivity` | Swaps language in `attachBaseContext`, patches window background in `onCreate` |
| `MainActivity` | State machine (`warming`/`synthesizing`/`lastError`), phrase chips, voice input, export, `ACTION_SEND`/`ACTION_PROCESS_TEXT`, `showFallback` |
| `SettingsActivity` | Voice, three parameters, cross-lingual, phrases, dictionary, delayed speak, battery saver, appearance (theme/colour/shape/chin), language, voice-bank entry, about |
| `VoicesActivity` | Installed list (built-in undeletable), remote download, SAF import |
| `PhrasesActivity` | Add/remove phrases (max 6) |
| `DictionaryActivity` | Two-step add, long-press delete; calls `Engine.applyUserDict` afterwards |

uikit widgets in use: `UikitButton`, `UikitListItem`, `UikitSlider`, `UikitProgressBar`, `UikitPickerActivity`, `UikitFullInputActivity`, `UikitFullListActivity`, `UikitFullConfirmActivity`, `UikitFullTextActivity`, `UikitTheme`, `UikitUi`, `UikitConfig`, `WearHardwareUtils`.

> `UikitProgressBar` **must be created in code** (single-argument constructor); in XML it throws `InflateException` from `setContentView`.
