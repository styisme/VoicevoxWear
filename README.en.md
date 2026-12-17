# VOICEVOX WEAR

**English** · [简体中文](README.md)

Offline text-to-speech for **Wear OS**, ported from the phone app [VoicevoxAndroid](https://github.com/styisme/VoicevoxAndroid).
Speech only — no singing. UI is built on [wear-uikit](https://github.com/styisme/wear-uikit).

- **Fully offline**: dictionary, voice model and ONNX Runtime ship inside the APK; inference runs on the watch CPU.
- **Cross-lingual**: Chinese is converted to katakana by Mandarin syllables (27k characters + 36k phrase readings), not by Japanese kanji reading.
- **Also a system TTS engine**: pick `VOICEVOX WEAR` under *Settings → Accessibility → Text-to-speech* and every app / notification read-aloud uses it.

Latest: **0.4.0** (`versionCode 400`), `VOICEVOX-WEAR-0.4.0-arm64-v8a.apk`, 86 MiB.

## Features

| Area | Detail |
| --- | --- |
| Speak | Type text → built-in ずんだもん speaks; tap again to stop |
| Preset phrases | Four chips on the first screen; long-press to edit (max 6) |
| Voice input | System recognizer; falls back to a toast when no recognizer exists |
| Share / select-to-speak | `ACTION_SEND` and `ACTION_PROCESS_TEXT` speak immediately |
| Save audio | Long-press **Speak** to write a WAV into `Music/VOICEVOX/` (MediaStore, no permission) |
| Delayed speak | 10 / 30 / 60 minutes later, via foreground service (survives screen-off) |
| Voices | All 4 characters / 10 talking styles of the bundled `0.vvm` are listed |
| User dictionary | Pin katakana readings for proper nouns; applied without restarting the engine |
| Parameters | Speed 0.5–2.0, pitch −0.15–0.15, intonation 0–2.0 |
| Battery saver | Single thread + 16 kHz output (takes effect on next launch) |
| Voice banks | 27 more banks downloadable from upstream releases; local `.vvm` import via SAF |
| System TTS | Reports ja / zh / en; rate & pitch follow system settings |
| Appearance | Dark mode (auto/light/dark), dynamic color (Android 12+), screen shape, chin padding |
| Languages | System / 简体中文 / English / 日本語, applied by recreating activities |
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
and cross-lingual conversion has exactly one entry point (UI, TTS and alarms all share it).

Full layering, threading, startup sequence, failure matrix and extension points: **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)** (Chinese).

## Docs

| Doc | Content |
| --- | --- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Layers, phone→wear mapping, threading, cold start, data flow, degradation, storage, packaging |
| [docs/API.md](docs/API.md) | Module interfaces: signatures, thread constraints, failure returns |
| [docs/DECISIONS.md](docs/DECISIONS.md) | ADRs (ARM64-only, style filtering bug, startup crash root cause, no Tile, no AndroidX…) |
| [docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md) | Environment pitfalls, what verification can and cannot prove, hard constraints |
| [docs/32bit.md](docs/32bit.md) | Why armeabi-v7a is impossible with these upstream artifacts |
| [CHANGELOG.md](CHANGELOG.md) | 0.1.0 → 0.4.0 |
| [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) | Bundled components and their terms |

## Build

```bash
tools/fetch-assets.sh          # dictionary + 0.vvm + onnxruntime + core AAR (not in git)
./gradlew :app:assembleRelease # JDK 17, Android SDK 34
# out: app/build/outputs/apk/release/app-arm64-v8a.apk
```

`0.vvm` is stored **uncompressed** (`noCompress`) on purpose: only then can `assets.openFd().length` be compared with the extracted
file to skip re-copying 59 MB on every cold start.

## Not done (on purpose)

- **Wear Tile** — needs `androidx.wear.tiles`; this project keeps `android.useAndroidX=false` for the vendored UI library.
- **Further size reduction** — 86 MiB is accepted for now.

## License

Code is **MIT** ([LICENSE](LICENSE)). Voice models, ONNX Runtime and the Open JTalk dictionary are *not* MIT — read
[LICENSE-SCOPE.md](LICENSE-SCOPE.md) before redistributing. When publishing generated audio, credit `VOICEVOX:ずんだもん`.
