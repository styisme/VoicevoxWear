# Development environment constraints and verification boundaries

**English** · [简体中文](DEVELOPMENT-CONSTRAINTS.md) · [繁體中文](DEVELOPMENT-CONSTRAINTS.zh-TW.md) · [日本語](DEVELOPMENT-CONSTRAINTS.ja.md) · [한국어](DEVELOPMENT-CONSTRAINTS.ko.md)

> Structure follows the constraint template of [styisme/ai-development-guidelines](https://github.com/styisme/ai-development-guidelines) (CC BY 4.0),
> with the checkboxes filled in for **this repository's actual situation**. The point is that whoever takes over can see at a glance which conclusions
> have measurements behind them and which are only "it compiles".

---

## 1. Environment

- [x] JDK 17 + Android SDK 34 (platform-34 / build-tools 34.0.0 / platform-tools); builds offline
- [x] Gradle 8.7 + AGP 8.5.2 + Kotlin 1.9.24, `gradle-wrapper` committed
- [ ] **No KVM, so no Android emulator** (2 vCPU / 3 GB cloud build machine)
- [ ] No real watch for development-time debugging; only user feedback after installing
- [ ] Android Lint not wired in (`lint.abortOnError = false`)
- [ ] No unit tests (`app/src/test` is empty); pure functions (`ZhJa.stripTones`, `Wav.parse`, `TtsCompat`) are good candidates, not yet written
- [x] CI: `.github/workflows/android.yml` installs SDK 34 → fetches assets → `assembleRelease` → **verifies APK structure** (`aapt2 dump badging` + assert `0.vvm` is `Stored`) → uploads the artifact

### Environment traps hit here (reproducing them needs these)

| Symptom | Cause | Workaround |
| --- | --- | --- |
| Gradle fails fetching dependencies with `SunCertPathBuilderException` | Egress goes through an intercepting gateway whose self-signed CA is not in the JDK cacerts | Export the CA, `keytool -importcert` into a custom trustStore, run with `JAVA_TOOL_OPTIONS=-Djavax.net.ssl.trustStore=...` |
| `sdkmanager` cannot fetch the manifest | `HTTP_PROXY` is an empty string, causing `MalformedURLException` | Download `platform-34-ext7_r03.zip` / `build-tools_r34-linux.zip` / `platform-tools_r37.0.4-linux.zip` manually and unzip; rename the build-tools directory to `34.0.0` |
| `platform-34_r03.zip` returns 404 | That filename does not exist | Use `platform-34-ext7_r03.zip` |
| GitHub Actions fails at `setup-android`: `Failed to find package 'tools'` | The action runs `sdkmanager tools`, a package new cmdline-tools removed | Drop the action and install only what is missing (see *Ensure Android SDK 34* in the workflow) |

---

## 2. Verification means (ordered by what they can prove)

| Means | Proves | Does not prove |
| --- | --- | --- |
| `gradle :app:assembleRelease` | Code compiles, resources pass AAPT2, R8 reports no missing classes | Runtime behaviour |
| `aapt2 dump badging` | Package name, versionCode/Name, minSdk, permission list | That components are actually invoked by the system |
| `unzip -l` | Assets/`.so` are packaged, `0.vvm` is stored (uncompressed) | That extraction logic is correct |
| `strings classes.dex \| grep <class>` | A new class was not stripped by R8 (Activities/Services/Receivers are kept by the manifest) | Whether the logic inside is right |
| A user installing on a real watch + feedback | Launch, sound, crash or not | Edge cases |

**Explicitly not done**: claiming "tested". There are no automated tests here; any "verified" means one item from the table above.

---

## 3. Hard constraints (read this before changing code)

### Build

- [x] `android.useAndroidX=false` — required by the vendored uikit. Read ADR-0007 in [DECISIONS.md](DECISIONS.md) before adding any AndroidX dependency
- [x] `minSdk 26` / `targetSdk 34` / `compileSdk 34` — the Wear OS 3 floor; API 26+ classes need no version guard (except the `Build.VERSION.SDK_INT >= 29` MediaStore branch)
- [x] `androidResources.noCompress += "vvm"` — removing it breaks `Installer`'s "already extracted" check and re-copies 59 MB on every cold start
- [x] `packaging.jniLibs.useLegacyPackaging = true` — `.so` files must land in `nativeLibraryDir`; core dlopens ORT by absolute path
- [x] `splits.abi` is driven by `-Pwear.abis`, default `arm64-v8a`
- [x] `applicationId = com.styisme.voicevoxwear` **must not change** — it would be a different app, losing the system TTS engine identity, installed settings and downloaded voice banks
- [x] Versioning: semantic, `versionCode = major*10000 + minor*100 + patch` (0.4.0 → 400)

### Code

- [x] `Engine` is a process-wide singleton; do **not** construct a second `Synthesizer`
- [x] Every `synthesize` / `ensure` / `loadModel` / `removeModel` call must happen on a background thread
- [x] The cache key must cover every output-affecting parameter (currently 6 segments); adding a parameter means changing the key
- [x] Filter styles with a blacklist (drop `SING`/`SINGING_TEACHER`/`FRAME_DECODE`), **never** `== TALK`; see ADR-0002a
- [x] uikit widgets with single-argument constructors (e.g. `UikitProgressBar`) must be created in code, never in XML
- [x] `MainActivity.buildUi()` must stay inside `try/catch` with `showFallback` on exceptions
- [x] UI-build failure, engine failure and invalid voice each have a fallback path; new entry points must join the same state machine

### Resources

- [x] `values` is Simplified Chinese (default), with `values-en` and `values-ja`; all three `strings.xml` must gain keys together
- [x] **Apostrophes in English strings must be escaped as `\'`**, otherwise AAPT reports `Invalid unicode escape sequence`
- [x] `resourceConfigurations = [zh, zh-rTW, ja, en, ko]`; adding a language means updating it, or R8 strips the resources
- [x] Dark backgrounds live only in `values-night`; manually forcing dark mode does not switch resources, so `BaseActivity` patches the window background

### Assets

- [x] `assets/{dict, models, zh}`, `jniLibs/`, `libs/*.aar` are **not committed**; `tools/fetch-assets.sh` restores them
- [x] Changing bundled voice banks or the dictionary requires bumping `Installer.BUNDLE_VERSION`, or existing installs never re-extract
- [x] Only `0.vvm` is bundled; `s*.vvm` are singing banks and never ship (ADR-0005)

---

## 4. Responsibility boundaries

- Conclusions in this repo fall into three classes; do not mix them when writing:
  1. **Measured**: with a concrete number or command output (e.g. "APK 86 MiB", "`0.vvm` is stored in `unzip -l`").
  2. **Static inference**: from reading source/decompiled code (e.g. "`StyleType` has 5 values").
  3. **Unverified**: state "not verified on a real watch" explicitly.
- Voice-model compliance (per-character usage restrictions) is not a code issue; see [THIRD-PARTY-NOTICES.md](../THIRD-PARTY-NOTICES.md).
- Release notes never say "tested" or "stable"; they say what changed and how it was verified.
