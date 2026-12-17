# Changelog

**English** · [简体中文](CHANGELOG.md) · [繁體中文](CHANGELOG.zh-TW.md) · [日本語](CHANGELOG.ja.md) · [한국어](CHANGELOG.ko.md)

Versioning: semantic, `versionCode = major*10000 + minor*100 + patch` (0.4.0 → 400).
Every tag has a GitHub Release with `VOICEVOX-WEAR-<version>-arm64-v8a.apk`.

## 0.5.0 — 2026-12-17

UI languages filled out to five, matching the docs and the wiki.

**Added**

- **繁體中文** and **한국어** in the UI: Settings → Language now has six entries (System / 简体中文 / 繁體中文 / English / 日本語 / 한국어)
- New `values-zh-rTW` and `values-ko`: all 104 keys present in five languages, no entries falling back to English
- `Locales` gains `TW` (`Locale.TRADITIONAL_CHINESE`) and `KO` (`Locale.KOREAN`); Application and Activities share the same `wrap()`, so foreground-service notification text follows too
- `resourceConfigurations` widened to `[zh, zh-rTW, ja, en, ko]`; other locales still shipped by uikit stay stripped

**Notes**

- Traditional Chinese is machine-converted from Simplified with OpenCC (`s2twp`); terminology matches the wiki (設定 / 音源 / 說話)
- Korean is hand-translated; proper nouns such as ずんだもん and VOICEVOX stay as-is
- A device set to `zh-TW` or `ko` starts in that language right after install
- Package size 86.4 MiB (+10 KB), `0.vvm` still packaged as `Stored`

**Known limits**

- Switching language still rebuilds the activity
- The system TTS language report is unchanged (ja / zh / en) — voice banks are Japanese models only, so advertising Korean would make other apps send text this engine cannot read

## 0.4.0 — 2026-12-17

Everything from the previous wishlist except "compress the APK further".

**Added**

- Preset phrase chips: four on the first screen, tap to speak, long-press to edit; up to 6 (`PhrasesActivity`)
- Voice input through the system recognizer; result is spoken immediately (a toast when no recognizer exists)
- Share-to-speak: `ACTION_SEND` / `ACTION_PROCESS_TEXT` speak on entry
- Save WAV: long-press **Speak** writes into `Music/VOICEVOX/` (MediaStore on Android 10+, no storage permission)
- Delayed speak: 10 / 30 / 60 minutes; `AlarmManager` + foreground service, falls back to inexact alarms without permission
- User dictionary: pin katakana readings; validated by core before saving, hot-attached via `Engine.applyUserDict`
- Local voice bank import: pick a `.vvm` with SAF, copy into the model dir and load it hot
- Battery saver: single thread + 16 kHz output (next launch)
- 8 MB `LruCache` for synthesis results, key covers styleId/speed/pitch/intonation/sampleRate/converted text

**Structure**

- New package `alarm/` (Scheduler / Receiver / SpeakAlarmService)
- New classes: `ui/PhrasesActivity`, `ui/DictionaryActivity`, `audio/Exporter`, `engine/UserDictStore`
- `Engine` now owns the cache, sample rate, thread count, user dictionary and `lastWav`

**Permissions**

- Added `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`
- No `RECORD_AUDIO`: the recognizer app does the recording

**Size**: 86 MiB / 90.5 MB (same as 0.3.0)

**Known missing**: Wear Tile (needs AndroidX, [ADR-0007](docs/DECISIONS.md)); further size reduction (excluded by the user)

## 0.3.0 — 2026-12-16

- Round-screen padding so content is not clipped by the bezel
- Dynamic color (Android 12+, toggleable)
- Dark mode: auto / light / dark, with window background fixed manually in dark mode
- UI languages: system / 简体中文 / English / 日本語, applied by recreating activities
- Screen shape (auto / round / square) and chin padding
- Rotating-crown scrolling on all three pages
- `ui/BaseActivity` (locale wrap + window background) and `Locales`; `WearApp.attachBaseContext` wraps too so service text follows the language
- All strings moved to resources: `values` (zh) / `values-en` / `values-ja`, 100 entries each

## 0.2.0 — 2026-12-16

**Fixed**

- **Startup crash**: `UikitProgressBar` only has a single-argument constructor; putting it in XML made `setContentView` throw `InflateException`. Now created in code and added to the wheel, and `buildUi()` is wrapped in `try/catch` with `showFallback`

**Added**

- Cross-lingual: ported `ZhJa` (cn2kana syllable table + 27k pypinyin characters + 36k phrases), hooked inside `Engine.synthesize` so both UI and system TTS use it
- Renamed to `VOICEVOX WEAR`; icon changed to the official green V (432×432 PNG + five mipmap densities + adaptive icon)

## 0.1.1 — 2026-12-16

**Fixed**

- Empty style list: 0.17.1 uses `STREAMING_TALK`, not `TALK`, so the old `== TALK` filter wiped the list. Now a blacklist: drop `SING` / `SINGING_TEACHER` / `FRAME_DECODE`

**Changed**

- All 10 talking styles of `0.vvm` (4 characters) are listed, grouped by character and sorted by styleId
- Removed the "show other built-in characters" switch

## 0.1.0 — 2026-12-16

First release.

- Text → speech fully on-device (VOICEVOX CORE 0.17.1 + voicevox_onnxruntime 1.17.3)
- UI on the vendored `wear-uikit`: round padding, wheel-scroll scaling, crown scrolling
- Bundled `0.vvm` and the Open JTalk dictionary, extracted to `filesDir` on first launch
- Speed / pitch / intonation parameters
- Online voice bank download from `VOICEVOX/voicevox_vvm` releases (filtering `s*.vvm`)
- System TTS engine identity reporting ja / zh / en
- Last 12 utterances kept on device
