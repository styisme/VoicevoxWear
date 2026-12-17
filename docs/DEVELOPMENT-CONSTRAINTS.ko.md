# 개발 환경 제약과 검증 경계

**한국어** · [简体中文](DEVELOPMENT-CONSTRAINTS.md) · [繁體中文](DEVELOPMENT-CONSTRAINTS.zh-TW.md) · [English](DEVELOPMENT-CONSTRAINTS.en.md) · [日本語](DEVELOPMENT-CONSTRAINTS.ja.md)

> 구조는 [styisme/ai-development-guidelines](https://github.com/styisme/ai-development-guidelines) 의 제약 템플릿(CC BY 4.0)을 따르고,
> 체크 항목은 **이 저장소의 실제 상황**으로 채웠습니다. 인수하는 사람이 어떤 결론에 실측이 있고 어떤 것이 「컴파일만 통과」인지 한눈에 보게 하려는 것입니다.

---

## 1. 환경

- [x] JDK 17 + Android SDK 34(platform-34 / build-tools 34.0.0 / platform-tools), 오프라인 빌드 가능
- [x] Gradle 8.7 + AGP 8.5.2 + Kotlin 1.9.24, `gradle-wrapper` 저장소 포함
- [ ] **KVM 이 없어 Android 에뮬레이터 실행 불가**(2 코어 / 3 GB 클라우드 빌드 머신)
- [ ] 개발 중 쓸 실제 시계가 없어 사용자 설치 후 피드백에만 의존
- [ ] Android Lint 미연결(`lint.abortOnError = false`)
- [ ] 단위 테스트 없음(`app/src/test` 비어 있음). 순수 함수(`ZhJa.stripTones`, `Wav.parse`, `TtsCompat`)는 추가하기 좋지만 아직 없음
- [x] CI: `.github/workflows/android.yml` 이 SDK 34 설치 → 애셋 받기 → `assembleRelease` → **APK 구조 검증**(`aapt2 dump badging` + `0.vvm` 이 `Stored` 인지 단언) → 산출물 업로드

### 여기서 겪은 환경 함정(재현에 필요)

| 증상 | 원인 | 대응 |
| --- | --- | --- |
| Gradle 의존성 다운로드 시 `SunCertPathBuilderException` | 외부 통신이 중간 게이트웨이에서 가로채이고 그 자체 서명 CA 가 JDK cacerts 에 없음 | CA 를 내보내 `keytool -importcert` 로 전용 trustStore 에 넣고 `JAVA_TOOL_OPTIONS=-Djavax.net.ssl.trustStore=...` 로 실행 |
| `sdkmanager` 가 manifest 를 못 가져옴 | 환경의 `HTTP_PROXY` 가 빈 문자열이라 `MalformedURLException` | `platform-34-ext7_r03.zip` / `build-tools_r34-linux.zip` / `platform-tools_r37.0.4-linux.zip` 을 직접 받아 압축 해제, build-tools 디렉터리는 `34.0.0` 으로 이름 변경 |
| `platform-34_r03.zip` 이 404 | 그 파일명은 존재하지 않음 | `platform-34-ext7_r03.zip` 사용 |
| GitHub Actions 가 `setup-android` 에서 실패: `Failed to find package 'tools'` | 이 action 이 `sdkmanager tools` 를 실행하는데 새 cmdline-tools 가 해당 패키지를 삭제 | action 을 빼고 「빠진 것만 설치」로 변경(workflow 의 *Ensure Android SDK 34*) |

---

## 2. 검증 수단(무엇을 증명하는지 순)

| 수단 | 증명하는 것 | 증명하지 못하는 것 |
| --- | --- | --- |
| `gradle :app:assembleRelease` | 코드 컴파일, 리소스가 AAPT2 통과, R8 이 누락 클래스 미보고 | 실행 시 동작 |
| `aapt2 dump badging` | 패키지명, versionCode/Name, minSdk, 권한 목록 | 컴포넌트가 실제로 시스템에서 호출되는지 |
| `unzip -l` | 애셋/`.so` 포함 여부, `0.vvm` 이 store(비압축)인지 | 해제 로직이 올바른지 |
| `strings classes.dex \| grep <클래스명>` | 새 클래스가 R8 에서 잘리지 않았는지(Activity/Service/Receiver 는 manifest 가 유지) | 내부 로직이 맞는지 |
| 사용자가 실기기에 설치 후 피드백 | 실행, 소리, 크래시 여부 | 경계 상황 |

**명확히 하지 않는 것**: 「테스트 통과」라고 말하지 않습니다. 이 저장소에 자동 테스트는 없고, 어떤 「검증」도 위 항목 하나를 뜻합니다.

---

## 3. 하드 제약(코드를 고치기 전에 이 절)

### 빌드

- [x] `android.useAndroidX=false` — 동봉 uikit 의 전제. AndroidX 의존성을 추가하기 전에 [DECISIONS.md](DECISIONS.md) ADR-0007 을 읽기
- [x] `minSdk 26` / `targetSdk 34` / `compileSdk 34` — Wear OS 3 의 하한. API 26+ 클래스는 버전 분기가 필요 없음(`Build.VERSION.SDK_INT >= 29` MediaStore 분기 제외)
- [x] `androidResources.noCompress += "vvm"` — 빼면 `Installer` 의 「해제 완료」 판정이 깨져 콜드 스타트마다 59 MB 를 다시 복사
- [x] `packaging.jniLibs.useLegacyPackaging = true` — `.so` 는 `nativeLibraryDir` 에 있어야 하고 core 는 절대 경로로 ORT 를 dlopen
- [x] `splits.abi` 는 `-Pwear.abis` 로 제어, 기본 `arm64-v8a`
- [x] `applicationId = com.styisme.voicevoxwear` 는 **변경 금지** — 다른 앱이 되어 시스템 TTS 신원, 기존 설정, 내려받은 음원이 모두 사라짐
- [x] 버전: 시맨틱, `versionCode = 주*10000 + 부*100 + 수`(0.4.0 → 400)

### 코드

- [x] `Engine` 은 프로세스 유일 싱글턴. 두 번째 `Synthesizer` 를 **만들지 않기**
- [x] `synthesize` / `ensure` / `loadModel` / `removeModel` 은 반드시 백그라운드 스레드에서 호출
- [x] 캐시 키는 출력에 영향을 주는 모든 파라미터(현재 6 단)를 덮기. 파라미터를 추가하면 키도 함께 변경
- [x] style 필터는 블랙리스트(`SING`/`SINGING_TEACHER`/`FRAME_DECODE` 제외). **`== TALK` 로 쓰지 않기**(ADR-0002a)
- [x] 인자 하나짜리 생성자만 가진 uikit 위젯(`UikitProgressBar` 등)은 코드로 생성하고 XML 에 두지 않기
- [x] `MainActivity` 의 `buildUi()` 는 `try/catch` 안에 두고 예외는 `showFallback` 으로
- [x] UI 구성 실패·엔진 실패·음색 무효는 각각 축소 경로가 있음. 새 입구도 같은 상태 기계에 연결

### 리소스

- [x] `values` 는 중국어 간체(기본), `values-en`, `values-ja` 추가. 세 `strings.xml` 에 키를 함께 추가
- [x] **영어 문구의 아포스트로피는 `\'` 로 쓸 것**. 아니면 AAPT 가 `Invalid unicode escape sequence` 를 냄
- [x] `resourceConfigurations = [zh, zh-rTW, ja, en, ko]`. 언어를 추가하면 여기도 고쳐야 R8 이 리소스를 지우지 않음
- [x] 어두운 배경색은 `values-night` 에만. 수동으로 다크를 강제하면 리소스가 바뀌지 않으므로 `BaseActivity` 가 창 배경을 보정

### 애셋

- [x] `assets/{dict, models, zh}`, `jniLibs/`, `libs/*.aar` 는 **커밋하지 않음**. `tools/fetch-assets.sh` 가 복원
- [x] 내장 음원이나 사전을 바꾸면 `Installer.BUNDLE_VERSION` 을 올리기. 아니면 기존 사용자가 다시 풀지 않음
- [x] 내장은 `0.vvm` 만. `s*.vvm` 은 가창용이라 절대 포함하지 않음(ADR-0005)

---

## 4. 책임 경계

- 저장소의 결론은 세 종류이고, 쓸 때 섞지 않습니다:
  1. **실측**: 구체적 수치나 명령 출력을 동반(예 「APK 86 MiB」, 「`unzip -l` 에서 `0.vvm` 은 store」).
  2. **정적 추론**: 소스/디컴파일을 읽고 얻은 것(예 「`StyleType` 은 5 개 값」).
  3. **미검증**: 「실기기에서 미검증」이라고 명시.
- 음원 컴플라이언스(캐릭터 사용 제한)는 코드 문제가 아닙니다. [THIRD-PARTY-NOTICES.md](../THIRD-PARTY-NOTICES.md) 참고.
- 릴리스 노트에 「테스트 완료」「안정」이라 쓰지 않고, 무엇을 바꾸고 어떻게 검증했는지만 씁니다.
