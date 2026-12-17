# VOICEVOX WEAR

**English** · [简体中文](README.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

📖 Step-by-step guides live in the [Wiki](https://github.com/styisme/VoicevoxWear/wiki): install, usage, voices, settings, build, FAQ — in Chinese, English, Japanese and Korean.

Offline text-to-speech for **Wear OS**. The text → speech path of the phone app [VoicevoxAndroid](https://github.com/styisme/VoicevoxAndroid) re-ported to a round watch screen; the UI is built on [wear-uikit](https://github.com/styisme/wear-uikit).

[![release](https://img.shields.io/github/v/release/styisme/VoicevoxWear?label=release)](https://github.com/styisme/VoicevoxWear/releases)
[![license](https://img.shields.io/github/license/styisme/VoicevoxWear)](LICENSE)

Latest: **0.5.0** (`versionCode 500`), `VOICEVOX-WEAR-0.5.0-arm64-v8a.apk`, 86 MiB.

- **Speech only, no singing** — no `s0.vvm`, no score or pitch editing.
- **Cross-lingual** — Chinese is converted to katakana by Mandarin syllables (27k character + 36k phrase readings), not by Japanese kanji reading.
- **Fully offline** — dictionary, voice model and ONNX Runtime ship in the APK; inference runs on the watch CPU.
- **Also a system TTS engine** — pick `VOICEVOX WEAR` under *Settings → Accessibility → Text-to-speech* and other apps / notification read-aloud use it.

## What it does

| Area | Detail |
| --- | --- |
| Speak | Type text → ずんだもん speaks; tap again to stop |
| Preset phrases | Four chips on the first screen, tap to speak, long-press to edit (max 6) |
| Voice input | System recognizer; a toast when the watch has none |
| Share / select-to-speak | `ACTION_SEND` and `ACTION_PROCESS_TEXT` speak immediately |
| Save audio | Long-press **Speak** to write a WAV into `Music/VOICEVOX/` (MediaStore, no permission) |
| Delayed speak | 10 / 30 / 60 minutes later via foreground service (survives screen-off) |
| Voices | All 4 characters / 10 talking styles of the bundled `0.vvm` are listed |
| Cross-lingual | Chinese → katakana (toggle); Japanese passes through, ASCII/digits untouched |
| User dictionary | Pin katakana readings for proper nouns, applied without restarting the engine |
| Parameters | Speed 0.5–2.0, pitch −0.15–0.15, intonation 0–2.0 |
| Battery saver | Single thread + 16 kHz output (next launch) |
| Voice banks | 27 more banks downloadable from upstream releases; local `.vvm` import via SAF |
| System TTS | Reports ja / zh / en; rate and pitch follow system settings |
| Appearance | Dark mode (auto / light / dark), dynamic color (Android 12+), screen shape, chin padding |
| Languages | System / 简体中文 / 繁體中文 / English / 日本語 / 한국어, applied by recreating activities |
| Watch UX | Round-screen padding, wheel-scroll scaling, rotating-crown scrolling |

## Architecture in one picture

```
 ui/   Main · Settings · Voices · Phrases · Dictionary
 tts/  VoicevoxTtsService (system TTS engine identity)   alarm/ Scheduler · Receiver · Service
        └──────────────┬──────────────────────────────────────┘
                engine/  Engine (single synthesizer + 8 MB LRU cache) · Installer · Prefs · UserDictStore
                audio/   Wav · Player (AudioTrack streaming) · Exporter (MediaStore)
                net/     VoicebankRepo (GitHub releases)
                zh/      ZhJa (Chinese → katakana, hooked once inside Engine.synthesize)
                ↓
       voicevoxcore-android 0.17.1 (JNI) + voicevox_onnxruntime 1.17.3
       assets/{dict 103 MB, models/0.vvm 59 MB, zh tables} → extracted to filesDir on first launch
```

Three rules: the engine knows nothing about UI (progress callback only), audio knows nothing about the engine (WAV bytes only),
and cross-lingual conversion has exactly one entry point (UI, TTS and alarms share it).
Full layering, threading, startup sequence, failure matrix and extension points: **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)** (Chinese).

## Docs

| Doc | Content |
| --- | --- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Layers, phone→wear mapping, threading, cold start, data flow, degradation, storage, packaging |
| [docs/API.md](docs/API.md) | Module interfaces: signatures, thread constraints, failure returns |
| [docs/DECISIONS.md](docs/DECISIONS.md) | ADRs (ARM64-only, style filtering bug, startup crash root cause, no Tile, no AndroidX…) |
| [docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md) | Environment pitfalls, what verification can and cannot prove, hard constraints |
| [docs/32bit.md](docs/32bit.md) | Why armeabi-v7a is impossible with these upstream artifacts |
| [CHANGELOG.md](CHANGELOG.md) | 0.1.0 → 0.5.0 |
| [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) | Bundled components and their terms (`docs/licenses/` holds the originals) |
| [LICENSE-SCOPE.md](LICENSE-SCOPE.md) | Which parts are MIT and which are not |
| [AI_DISCLOSURE.md](AI_DISCLOSURE.md) | How much of the code is AI-generated, and what the human did |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Build, workflow, versioning, things not to do |

The six top-level documents plus `docs/API` and `docs/DEVELOPMENT-CONSTRAINTS` are available in five languages (`.en` / `.ja` / `.ko` / `.zh-TW`); the architecture and decision records are Chinese only.

## Size

Release (arm64-v8a, measured) **86 MiB / 90.5 MB**:

| Content | Size |
| --- | --- |
| Open JTalk dictionary (`sys.dic` etc.) | 103 MB (~24 MB compressed) |
| Bundled voice model `0.vvm` | 59.3 MB (**stored uncompressed**) |
| `libvoicevox_onnxruntime.so` | 15.3 MB |
| `libvoicevox_core_java_api.so` + `libc++_shared.so` | 5.4 MB |
| Code / resources / Gson | ~1 MB |

First launch extracts the dictionary and `0.vvm` into `filesDir` (~165 MB) — leave room on the watch. Later launches reuse them
(`bundle.txt` marker plus a file-length comparison). `0.vvm` is deliberately `noCompress`: only then does
`assets.openFd().length` exist, which is what lets us skip re-copying 59 MB on every cold start.

## 32-bit

**Only arm64-v8a is built.** Upstream `voicevoxcore-android` ships `arm64-v8a` / `x86_64` JNI only, `voicevox_onnxruntime` only has
`android-arm64` / `android-x64`, and the 0.17.1 model container needs VOICEVOX's own (unpublished) ORT branch. Details: [docs/32bit.md](docs/32bit.md).

```bash
adb shell getprop ro.product.cpu.abilist   # check the device ABI
```

## Build

```bash
tools/fetch-assets.sh          # dictionary + 0.vvm + onnxruntime + core AAR (not in git)
./gradlew :app:assembleRelease # JDK 17, Android SDK 34
# out: app/build/outputs/apk/release/app-arm64-v8a.apk
```

Not in git, restored by the script: `app/src/main/assets/{dict,models,licenses}`, `app/src/main/jniLibs/`, `app/libs/*.aar`.
Use `-Pwear.abis` for other ABIs (requires the matching `.so` in `jniLibs`).

### Signing

Released APKs are **debug-signed** (`CN=Android Debug`): the release keystore is not in the repository, so
`app/build.gradle.kts` uses the `NAS_*` environment variables when present and falls back to the debug key otherwise.

```bash
export NAS_KEYSTORE_PATH=/path/to/release.jks NAS_KEYSTORE_PASSWORD=... \
       NAS_KEY_ALIAS=... NAS_KEY_PASSWORD=...
```

⚠️ Changing the signer changes the app identity: devices with the old package must uninstall first, and **settings, user dictionary,
downloaded voice banks and the system TTS selection are lost**. That is why releases keep the same debug key until a reinstall is acceptable.

## Not done (on purpose)

- **Wear Tile** — needs `androidx.wear.tiles`; this project keeps `android.useAndroidX=false` for the vendored UI library. See [ADR-0007](docs/DECISIONS.md).
- **Further size reduction** — 86 MiB is accepted for now ([ADR-0006](docs/DECISIONS.md)).

## License

Code is **MIT** ([LICENSE](LICENSE)). Voice models, ONNX Runtime and the Open JTalk dictionary are *not* MIT — read
[LICENSE-SCOPE.md](LICENSE-SCOPE.md) and [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) before redistributing.
When publishing generated audio, credit `VOICEVOX:ずんだもん`.
