# VOICEVOX WEAR

**한국어** · [简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md)

📖 사용 안내는 [Wiki](https://github.com/styisme/VoicevoxWear/wiki) 에 있습니다: 설치, 사용, 음원, 설정, 빌드, FAQ — 중/영/일/한 5 개 언어.

VOICEVOX 의 **Wear OS 오프라인 음성 합성** 앱. 휴대폰판 [VoicevoxAndroid](https://github.com/styisme/VoicevoxAndroid) 의 「텍스트 → 음성」 경로를 둥근 시계 화면으로 옮긴 것이며, UI 는 직접 만든 [wear-uikit](https://github.com/styisme/wear-uikit) 위에 올라가 있습니다.

[![release](https://img.shields.io/github/v/release/styisme/VoicevoxWear?label=release)](https://github.com/styisme/VoicevoxWear/releases)
[![license](https://img.shields.io/github/license/styisme/VoicevoxWear)](LICENSE)

최신 **0.5.0** (`versionCode 500`), `VOICEVOX-WEAR-0.5.0-arm64-v8a.apk`, 86 MiB.

- **말하기만, 노래는 안 함** — `s0.vvm`(가창 모델)을 쓰지 않고, 악보·음높이 편집도 없습니다.
- **교차 언어** — 중국어는 보통화 음절로 가타카나로 변환(단자 2.7만 + 어구 3.6만 읽기 표). 일본어 한자음 읽기가 아닙니다.
- **완전 오프라인** — 사전·음원·onnxruntime 이 APK 안에 있고 추론은 시계 CPU 에서 실행됩니다.
- **시스템 TTS 엔진 겸용** — 설정 → 접근성 → 텍스트 음성 변환에서 `VOICEVOX WEAR` 를 고르면 다른 앱과 알림 읽기도 이 목소리를 씁니다.

## 할 수 있는 것

| 항목 | 내용 |
| --- | --- |
| 말하기 | 텍스트 입력 → ずんだもん 이 읽음. 다시 누르면 정지 |
| 자주 쓰는 문구 | 첫 화면 칩 4개. 누르면 읽고, 길게 누르면 편집(최대 6개) |
| 음성 입력 | 시스템 음성 인식 호출. 인식 앱이 없는 시계에서는 안내만 표시 |
| 공유·선택 텍스트 | `ACTION_SEND` / `ACTION_PROCESS_TEXT` 로 받으면 즉시 읽음 |
| 음성 저장 | 「말하기」를 길게 눌러 `Music/VOICEVOX/` 에 WAV 저장(MediaStore, 권한 불필요) |
| 지연 읽기 | 10 / 30 / 60 분 뒤 읽기(포그라운드 서비스, 화면 꺼져도 동작) |
| 목소리 | 내장 `0.vvm` 의 4 캐릭터 / 10 말하기 스타일 전부 표시 |
| 교차 언어 | 중국어 → 가타카나(끄기 가능). 일본어는 그대로, 영문·숫자도 그대로 |
| 사용자 사전 | 고유명사 읽기를 가타카나로 고정. 엔진 재시작 없이 반영 |
| 파라미터 | 속도 0.5–2.0, 음높이 −0.15–0.15, 억양 0–2.0 |
| 절전 모드 | 단일 스레드 + 16 kHz 출력(다음 실행부터 적용) |
| 음원 관리 | 나머지 27 개 음원은 필요할 때 다운로드. 로컬 `.vvm` 은 SAF 로 가져오기 |
| 시스템 TTS | ja / zh / en 보고. 속도·음높이는 시스템 설정을 따름 |
| 외형 | 다크 모드(자동/라이트/다크), 동적 색상(Android 12+), 화면 모양, 턱 여백 |
| 언어 | 시스템 / 简体中文 / 繁體中文 / English / 日本語 / 한국어. 전환 시 액티비티 재생성 |
| 시계 조작 | 둥근 화면 좌우 여백, 스크롤 시 확대·축소, 크라운 회전 스크롤 |

## 구조 한 장

```
 ui/   Main · Settings · Voices · Phrases · Dictionary
 tts/  VoicevoxTtsService (시스템 TTS 엔진)   alarm/ Scheduler · Receiver · Service
        └──────────────┬──────────────────────────────────────┘
                engine/  Engine (유일한 합성기 + 8 MB LRU 캐시) · Installer · Prefs · UserDictStore
                audio/   Wav · Player (AudioTrack 스트리밍) · Exporter (MediaStore)
                net/     VoicebankRepo (GitHub 릴리스)
                zh/      ZhJa (중국어→가타카나, Engine.synthesize 안 한 곳)
                ↓
       voicevoxcore-android 0.17.1 (JNI) + voicevox_onnxruntime 1.17.3
       assets/{dict 103 MB, models/0.vvm 59 MB, zh 표} → 첫 실행 때 filesDir 로 해제
```

세 가지 규율: engine 은 UI 를 모르고(진행 콜백만), audio 는 엔진을 모르며(WAV 바이트만),
교차 언어 변환의 입구는 한 곳뿐입니다(UI·TTS·알람이 공유).
자세한 계층·스레드·시작 순서·실패 시 축소·확장 지점은 **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**(중국어).

## 문서

| 문서 | 내용 |
| --- | --- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 계층과 의존 방향, 휴대폰판 대응, 스레드, 시작 순서, 데이터 흐름, 축소 경로, 저장소, 패키징 |
| [docs/API.md](docs/API.md) | 모듈 인터페이스: 시그니처, 스레드 제약, 실패 반환 |
| [docs/DECISIONS.md](docs/DECISIONS.md) | ADR(ARM64 전용, style 필터 버그, 시작 크래시 원인, Tile 보류, AndroidX 미도입…) |
| [docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md) | 환경 함정, 검증이 증명할 수 있는 것과 없는 것, 하드 제약 |
| [docs/32bit.md](docs/32bit.md) | armeabi-v7a 를 만들 수 없는 이유 |
| [CHANGELOG.md](CHANGELOG.md) | 0.1.0 → 0.5.0 |
| [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) | 동봉 구성 요소와 약관(원문은 `docs/licenses/`) |
| [LICENSE-SCOPE.md](LICENSE-SCOPE.md) | MIT 인 부분과 아닌 부분 |
| [AI_DISCLOSURE.md](AI_DISCLOSURE.md) | AI 가 작성한 범위와 사람이 맡은 범위 |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 빌드, 변경 절차, 버전 규칙, 하지 말 것 |

최상위 여섯 문서와 `docs/API`, `docs/DEVELOPMENT-CONSTRAINTS` 는 5 개 언어판이 있습니다(`.en` / `.ja` / `.ko` / `.zh-TW`). 아키텍처와 결정 기록은 중국어만 제공합니다.

## 크기

릴리스(arm64-v8a, 실측) **86 MiB / 90.5 MB**:

| 내용 | 크기 |
| --- | --- |
| Open JTalk 사전(`sys.dic` 등) | 103 MB(압축 후 약 24 MB) |
| 내장 음원 `0.vvm` | 59.3 MB(**비압축 저장**) |
| `libvoicevox_onnxruntime.so` | 15.3 MB |
| `libvoicevox_core_java_api.so` + `libc++_shared.so` | 5.4 MB |
| 코드·리소스·Gson | 약 1 MB |

첫 실행에서 사전과 `0.vvm` 을 `filesDir` 로 풀어놓습니다(약 165 MB). 시계 저장 공간을 확보하세요.
두 번째부터는 `bundle.txt` 마커와 파일 길이 비교로 재사용합니다. `0.vvm` 을 `noCompress` 로 두는 이유는
`assets.openFd().length` 를 얻기 위해서이고, 이것이 없으면 콜드 스타트마다 59 MB 를 다시 복사해야 합니다.

## 32 비트

**arm64-v8a 만 배포합니다.** 상류 `voicevoxcore-android` 에는 `arm64-v8a` / `x86_64` JNI 만 있고,
`voicevox_onnxruntime` 도 `android-arm64` / `android-x64` 뿐이며, 0.17.1 모델 컨테이너는 VOICEVOX 자체(비공개) ORT 브랜치를
필요로 합니다. 경위는 [docs/32bit.md](docs/32bit.md).

```bash
adb shell getprop ro.product.cpu.abilist   # 기기 ABI 확인
```

## 빌드

```bash
tools/fetch-assets.sh          # 사전 + 0.vvm + onnxruntime + core AAR (git 미포함)
./gradlew :app:assembleRelease # JDK 17, Android SDK 34
# 산출물: app/build/outputs/apk/release/app-arm64-v8a.apk
```

git 에 넣지 않고 스크립트로 복원하는 경로: `app/src/main/assets/{dict,models,licenses}`, `app/src/main/jniLibs/`, `app/libs/*.aar`.
다른 ABI 는 `-Pwear.abis`(`jniLibs` 에 해당 `.so` 필요).

### 서명

배포 APK 는 **debug 서명**(`CN=Android Debug`)입니다. 릴리스 keystore 는 저장소에 두지 않고,
`NAS_*` 환경 변수가 있으면 정식 서명, 없으면 debug 키로 대체합니다.

```bash
export NAS_KEYSTORE_PATH=/path/to/release.jks NAS_KEYSTORE_PASSWORD=... \
       NAS_KEY_ALIAS=... NAS_KEY_PASSWORD=...
```

⚠️ 서명을 바꾸면 앱 신원이 바뀝니다: 기존 패키지가 설치된 기기는 먼저 삭제해야 하고,
**설정·사용자 사전·내려받은 음원·시스템 TTS 선택이 사라집니다**. 그래서 재설치를 감수할 때까지 같은 debug 키를 유지합니다.

## 의도적으로 하지 않은 것

- **Wear Tile** — `androidx.wear.tiles` 가 필요하고, 내장 UI 라이브러리 때문에 `android.useAndroidX=false` 를 유지합니다. [ADR-0007](docs/DECISIONS.md) 참고.
- **추가 용량 감축** — 86 MiB 를 허용 범위로 봅니다([ADR-0006](docs/DECISIONS.md)).

## 라이선스

코드는 **MIT**([LICENSE](LICENSE)). 음원·ONNX Runtime·Open JTalk 사전은 MIT 가 아닙니다.
재배포 전에 [LICENSE-SCOPE.md](LICENSE-SCOPE.md) 와 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) 를 읽어 주세요.
생성 음성을 공개할 때는 `VOICEVOX:ずんだもん` 으로 크레딧하세요.
