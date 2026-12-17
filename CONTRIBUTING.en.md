# Contributing

**English** · [简体中文](CONTRIBUTING.md) · [繁體中文](CONTRIBUTING.zh-TW.md) · [日本語](CONTRIBUTING.ja.md) · [한국어](CONTRIBUTING.ko.md)

Single-maintainer repository, but the workflow is written down so the next person (or future me) does not have to guess.

## Environment

```bash
# JDK 17 + Android SDK 34 (platform-34 / build-tools 34.0.0)
tools/fetch-assets.sh            # dictionary + 0.vvm + onnxruntime + core AAR (not in git)
./gradlew :app:assembleRelease
# out: app/build/outputs/apk/release/app-arm64-v8a-release.apk
```

Environment pitfalls (TLS interception, failing `sdkmanager`, no emulator) and what each verification step can prove are in
[docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md). **Read section 3, "hard constraints", before changing code** —
every item there maps to a real incident (empty style list, startup crash, 59 MB re-copy on every cold start).

## Workflow

1. Single branch `main`, direct commits. Commit messages in Chinese, one line: what changed and why.
2. `assembleRelease` must pass, and the change must be checked against the [verification matrix](docs/DEVELOPMENT-CONSTRAINTS.md).
3. Versioning follows semantic versioning:
   - bug fix → PATCH (0.4.1)
   - new feature / documentation structure → MINOR (0.5.0)
   - breaking change (applicationId, settings storage format) → MAJOR
   - `versionCode = major*10000 + minor*100 + patch`
4. Tag (`v0.4.0`) → GitHub Release with the APK → update [CHANGELOG.md](CHANGELOG.md).
5. Keep docs in sync: interface changes go to [docs/API.md](docs/API.md), structural changes to [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md),
   and a reversed decision gets a **new** ADR while the old one is marked "superseded by ADR-xxxx".

## Do not

- change `applicationId` (that is a different app: system TTS identity and user data are lost)
- add AndroidX or coroutines without reading [ADR-0007 / ADR-0009](docs/DECISIONS.md)
- edit `uikit/` (vendored upstream copy; changes will conflict on the next sync)
- commit `assets/`, `jniLibs/`, `libs/*.aar`
- put single-argument uikit widgets in XML (`InflateException`)
- synthesize on a Binder thread (the TTS caller times out)

## Commit messages

```
0.4.0: 短语/语音输入/分享朗读/导出WAV/延时朗读/用户词典/本地音源导入/省电档/合成缓存
0.2.0: 修启动闪退（UikitProgressBar 移出 XML）+ 跨语种 + 改名换标
```

Prefix with the version, then the scope; bug-fix commits start with "修 xxx" (fixed …).

## License

By submitting you agree to merge under MIT (see [LICENSE](LICENSE)). For anything touching voice models, dictionaries or ONNX Runtime,
read [LICENSE-SCOPE.md](LICENSE-SCOPE.md) first — the code is MIT, the voice models are not.
