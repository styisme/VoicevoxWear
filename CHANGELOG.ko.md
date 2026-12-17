# 변경 이력

**한국어** · [简体中文](CHANGELOG.md) · [繁體中文](CHANGELOG.zh-TW.md) · [English](CHANGELOG.en.md) · [日本語](CHANGELOG.ja.md)

버전 규칙: 시맨틱 버전, `versionCode = 주*10000 + 부*100 + 수`(0.4.0 → 400).
각 태그에는 `VOICEVOX-WEAR-<version>-arm64-v8a.apk` 가 첨부된 GitHub Release 가 있습니다.

## 0.5.0 — 2026-12-17

UI 언어를 다섯 개로 맞춰 문서·Wiki 와 정렬했습니다.

**추가**

- UI 에 **繁體中文** 과 **한국어** 추가: 설정 → 언어 가 여섯 항목(시스템 / 简体中文 / 繁體中文 / English / 日本語 / 한국어)
- `values-zh-rTW`, `values-ko` 신설. 104 개 key 가 다섯 언어에서 모두 채워졌고 영어로 되돌아가는 항목은 없습니다
- `Locales` 에 `TW`(`Locale.TRADITIONAL_CHINESE`)와 `KO`(`Locale.KOREAN`) 추가. Application 과 Activity 가 같은 `wrap()` 을 쓰므로 포그라운드 서비스 알림 문구도 함께 바뀝니다
- `resourceConfigurations` 를 `[zh, zh-rTW, ja, en, ko]` 로 확장. uikit 이 가진 다른 언어 리소스는 계속 잘라냅니다

**참고**

- 번체는 OpenCC(`s2twp`)로 간체에서 기계 변환했고 용어는 Wiki 와 맞췄습니다(設定 / 音源 / 說話)
- 한국어는 직접 번역했습니다. ずんだもん, VOICEVOX 같은 고유명사는 원문 유지
- 기기 언어가 `zh-TW` 또는 `ko` 이면 설치 직후부터 해당 언어로 표시됩니다
- 패키지 86.4 MiB(+10 KB), `0.vvm` 은 여전히 `Stored`

**알려진 한계**

- 언어 전환은 여전히 Activity 재생성으로 처리합니다
- 시스템 TTS 의 언어 보고는 ja / zh / en 그대로입니다. 음원이 일본어 모델뿐이라 한국어를 보고하면 다른 앱이 읽을 수 없는 텍스트를 보냅니다

## 0.4.0 — 2026-12-17

지난 요구 목록에서 「추가 용량 감축」을 뺀 전부를 구현.

**추가**

- 자주 쓰는 문구 칩: 첫 화면 4 개, 눌러서 읽기, 길게 눌러 편집, 최대 6 개(`PhrasesActivity`)
- 음성 입력: 시스템 음성 인식을 호출해 결과를 바로 읽음(인식 앱이 없으면 안내만)
- 공유 읽기: `ACTION_SEND` / `ACTION_PROCESS_TEXT` 로 들어오면 즉시 읽음
- WAV 저장: 「말하기」 길게 눌러 `Music/VOICEVOX/` 에 저장(Android 10+ MediaStore, 권한 불필요)
- 지연 읽기: 10 / 30 / 60 분 뒤. `AlarmManager` + 포그라운드 서비스, 정확 알람 권한이 없으면 자동 축소
- 사용자 사전: 가타카나 읽기를 고정. 저장 전 core 로 검증, `Engine.applyUserDict` 로 재시작 없이 반영
- 로컬 음원 가져오기: SAF 로 `.vvm` 선택, 음원 디렉터리에 복사 후 즉시 로드
- 절전 모드: 단일 스레드 + 16 kHz(다음 실행부터)
- 8 MB `LruCache`: 키는 styleId / 속도 / 음높이 / 억양 / 샘플레이트 / 변환된 텍스트

**구조**

- 새 패키지 `alarm/`(Scheduler / Receiver / SpeakAlarmService)
- 새 클래스: `ui/PhrasesActivity`, `ui/DictionaryActivity`, `audio/Exporter`, `engine/UserDictStore`
- `Engine` 이 캐시·샘플레이트·스레드 수·사용자 사전·`lastWav` 를 담당

**권한**

- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM` 추가
- `RECORD_AUDIO` 는 요청하지 않음(녹음은 인식 앱이 수행)

**크기**: 86 MiB / 90.5 MB(0.3.0 과 동일)

**미구현(알려진 것)**: Wear Tile(AndroidX 이전 필요, [ADR-0007](docs/DECISIONS.md)), 추가 용량 감축(제외)

## 0.3.0 — 2026-12-16

- 둥근 화면 여백 최적화(베젤에 글자가 잘리지 않음)
- 동적 색상(Android 12+, 켜고 끄기 가능)
- 다크 모드: 자동 / 라이트 / 다크, 수동 다크일 때 창 배경 보정
- UI 언어: 시스템 / 简体中文 / English / 日本語, 전환 시 액티비티 재생성
- 화면 모양(자동 / 원형 / 사각)과 턱 여백
- 세 화면 모두 크라운 회전 스크롤
- `ui/BaseActivity`(로케일 적용 + 배경색)와 `Locales` 추가, `WearApp.attachBaseContext` 도 동일 적용

## 0.2.0 — 2026-12-16

**수정**

- **시작 크래시**: `UikitProgressBar` 는 인자 하나짜리 생성자만 있어 XML 에 두면 `setContentView` 가 `InflateException` 을 던짐. 코드로 생성해 wheel 에 추가하고, `buildUi()` 를 `try/catch` 로 감싸 `showFallback` 표시

**추가**

- 교차 언어: 휴대폰판 `ZhJa` 이식(cn2kana 음절표 + pypinyin 단자 2.7만 + 어구 3.6만). `Engine.synthesize` 안 한 곳에 연결해 UI 와 시스템 TTS 가 공유
- 앱 이름 `VOICEVOX WEAR` 로 변경, 아이콘을 공식 초록 배경 흰 V 로 교체

## 0.1.1 — 2026-12-16

**수정**

- style 목록이 비어 있음: 0.17.1 의 type 은 `TALK` 이 아니라 `STREAMING_TALK` 이어서 `== TALK` 필터가 목록을 지웠음. `SING` / `SINGING_TEACHER` / `FRAME_DECODE` 만 제외하는 방식으로 변경

**변경**

- `0.vvm` 의 10 개 말하기 스타일(4 캐릭터) 전부 표시, 캐릭터별 그룹 + styleId 오름차순
- 「다른 내장 캐릭터 표시」 스위치 삭제

## 0.1.0 — 2026-12-16

첫 버전.

- 기기 내 텍스트→음성(VOICEVOX CORE 0.17.1 + voicevox_onnxruntime 1.17.3)
- 내장 `wear-uikit` 기반 UI(둥근 화면 여백, 스크롤 확대, 크라운 회전)
- `0.vvm` 과 Open JTalk 사전 내장, 첫 실행에서 `filesDir` 로 해제
- 속도 / 음높이 / 억양 파라미터
- 음원 온라인 다운로드(`VOICEVOX/voicevox_vvm` 릴리스, `s*.vvm` 제외)
- 시스템 TTS 엔진으로 ja / zh / en 보고
- 최근 12 개 기록 저장
