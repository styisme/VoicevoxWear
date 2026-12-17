# 내부 API

**한국어** · [简体中文](API.md) · [繁體中文](API.zh-TW.md) · [English](API.en.md) · [日本語](API.ja.md)

여기서 다루는 것은 **모듈 사이의 인터페이스**입니다: 누가 누구를 호출할 수 있는지, 어느 스레드에서 돌아야 하는지, 실패하면 무엇을 반환하는지.
외부 프로토콜이 아닙니다 — 이 앱은 HTTP 를 제공하지 않습니다(휴대폰판에는 있고 시계판에는 없음, [DECISIONS.md](DECISIONS.md) ADR-0006).

읽는 순서 추천: `Engine` → `audio` → `tts` → 나머지.

---

## engine/Engine.kt

프로세스 내 유일한 합성기. 모든 호출자가 같은 모델과 같은 락을 공유합니다.

| 멤버 | 시그니처 | 스레드 | 설명 |
| --- | --- | --- | --- |
| `ensure` | `(Context, onProgress: (String, Int) -> Unit = {_,_->}) -> Unit` | **백그라운드 필수** | 준비될 때까지 블록. 이미 준비면 즉시 반환. `onProgress` 는 호출 스레드(메인이 아님)에서 오므로 호출자가 `ui.post` |
| `synthesize` | `(text: String, styleId: Int, speed: Float, pitch: Float, intonation: Float) -> ByteArray` | **백그라운드 필수** | WAV 바이트 반환. 미준비면 `IllegalStateException("엔진 미준비")` |
| `synthesize` | `(text, styleId, prefs: Prefs) -> ByteArray` | 동일 | `prefs` 의 세 파라미터를 쓰는 가장 흔한 오버로드 |
| `styles` / `visibleStyles` | `() -> List<Style>` | 임의 | 현재 동일: 로드된 모든 말하기 스타일(캐릭터명, 그다음 styleId 순) |
| `isReady` | `() -> Boolean` | 임의 | `synthesizer != null` |
| `loadModel` | `(File) -> Boolean` | 백그라운드 | 핫 로드. 실패 시 false, 반쯤 로드된 상태를 남기지 않음 |
| `removeModel` | `(File) -> Boolean` | 백그라운드 | 먼저 언로드 후 삭제. 내장 음원은 UI 가 막고 여기서는 판단하지 않음 |
| `applyUserDict` | `(Context) -> Boolean` | 백그라운드 | 사전 수정 후 `useUserDict` 를 그 자리에서 재장착. 엔진 재시작 **불필요** |
| `lastWav` | `() -> ByteArray?` | 임의 | 최근 합성 결과(내보내기용) |
| `isLowPower` | `() -> Boolean` | 임의 | 초기화 때 읽은 절전 모드 스냅샷 |
| `modelsDir` | `() -> File?` | 임의 | 음원 디렉터리, 초기화 전에는 null |
| `builtinModelNames` | `() -> Set<String>` | 임의 | 현재 항상 `{"0.vvm"}` |

`Style` 데이터 클래스: `styleId`, `character`, `name`, `model: File`, `builtin: Boolean`, `label = "캐릭터・style"`.

**불변식**

- 캐시 키는 출력에 영향을 주는 모든 파라미터를 덮어야 합니다: `styleId|speed|pitch|intonation|sampleRate|spoken`. 파라미터를 추가하면 같은 변경에서 키도 고칩니다.
- `sampleRate` 와 `lowPower` 는 `ensure()` 에서 한 번만 읽습니다. 절전 모드를 바꾸려면 앱 재시작이 필요합니다.
- `refreshStyles()` 는 `SING` / `SINGING_TEACHER` / `FRAME_DECODE` 만 제외합니다. **`STREAMING_TALK` 은 정상 말하기 스타일이라 걸러내면 안 됩니다**(0.17.1 `0.vvm` 의 10 개가 모두 이 타입이라 걸러내면 목록이 빕니다).

## engine/Installer.kt

| 멤버 | 설명 |
| --- | --- |
| `ensureInstalled(context, onProgress): Paths` | `assets/dict` 와 `assets/models/*.vvm` 을 `filesDir/voicevox/` 에 풀어놓음. `bundle.txt` 가 맞고 사전 디렉터리가 있으면 건너뜀 |
| `builtinModelNames(): Set<String>` | 내장 음원 이름. UI 가 이것으로 삭제를 막음 |
| `BUNDLE_VERSION = "0.17.1-w1"` | 내장 애셋을 바꾸면 반드시 이 값도 변경 |

복사는 `.part` + rename 이라 중단되어도 반쯤 된 파일이 완성품으로 쓰이지 않습니다.

## engine/Prefs.kt

`SharedPreferences("voicevox_wear")`. 모든 필드에 기본값과 범위 클램프가 있습니다.

| 필드 | 타입 | 기본 | 범위 |
| --- | --- | --- | --- |
| `styleId` | Int | `DEFAULT_STYLE`(3, ずんだもん ノーマル) | 임의, 사용 전 `ensureStyleAvailable`/TTS 가 검증 |
| `speed` | Float | 1.0 | 0.5 – 2.0 |
| `pitch` | Float | 0.0 | −0.15 – 0.15 |
| `intonation` | Float | 1.0 | 0 – 2.0 |
| `zhToJa` | Boolean | true | 교차 언어 스위치 |
| `lowPower` | Boolean | false | 단일 스레드 + 16 kHz, 다음 실행부터 |
| `lastText` | String | 빈 값 | 마지막으로 읽을 텍스트 |
| `phrases()` / `savePhrases()` | List<String> | `["我到了","稍等一下","好的"]` | 최대 6 개, JSON 저장 |
| `history()` / `pushHistory()` | List<String> | 빈 값 | 12 개, 맨 앞이 최신 |

JSON 파싱 실패는 항상 기본값으로 되돌아가고 예외를 던지지 않습니다.

## engine/UserDictStore.kt

`filesDir/user_dict.json`, 형식 `[{"surface","pronunciation","accent"}]`.

| 멤버 | 설명 |
| --- | --- |
| `list(context): List<Word>` | 읽기 실패 시 빈 목록 |
| `add(context, surface, pronunciation): Boolean` | **먼저 `UserDictWord(...)` 로 읽기를 검증**, 잘못되면 false. 같은 surface 는 덮어씀 |
| `remove(context, surface)` | 한 건 삭제 |
| `toCore(context): UserDict?` | 빈 표면 null(호출자는 붙이지 않음). 조립 실패도 null |

읽기는 가타카나여야 합니다. UI 의 2 단계 입력(낱말 → 읽기)이 이 제약을 위한 것입니다.

## zh/ZhJa.kt

중국어 → 가타카나 음소기. 순수 함수 + 지연 로드 표 하나.

| 멤버 | 설명 |
| --- | --- |
| `attach(context)` | `WearApp.onCreate` 에서 호출. 이후 `engine()` 이 설정과 assets 를 읽을 수 있음 |
| `engine(text): String` | **유일한 공개 입구**. 스위치 꺼짐, 한자 없음, 가나 포함, 표 로드 실패 → 원문 반환 |
| `shouldConvert(text)` | `hasHan && !hasKana` |
| `stripTones` / `pinyinToKana` / `hasHan` / `hasKana` / `isHan` | 테스트와 디버깅용 |

표: `assets/zh/chars.tsv`(2.7 만 자, `자\t병음`), `assets/zh/phrases.tsv`(3.6 만 어구, `어구\t병음 병음`).
어구 우선, 4 자 → 2 자 → 1 자로 후퇴하고 모두 없으면 원자를 OpenJTalk 에 넘깁니다.

**알려진 한계**: 단모음, `-n/-ng` 모두 `ン`, `e` 는 `オ` 열, 성조는 전혀 반영하지 않습니다. 음절 근사이며 목표는 「일본어 음원으로 중국어를 알아듣게」이지 표준 일본어 차용음이 아닙니다.

## audio/Wav.kt

VOICEVOX 가 만든 RIFF/PCM16 만 파싱합니다.

```kotlin
data class Info(sampleRate: Int, channels: Int, dataOffset: Int, dataLength: Int) {
    val durationMs: Long
}
fun parse(bytes: ByteArray): Info?   // WAV 아님 / fmt 또는 data 없음 → null
```

44 바이트 고정 헤더 대신 청크를 순회하므로 `fmt ` 확장(`cbSize`, `fact`)도 처리합니다.

## audio/Player.kt

| 멤버 | 설명 |
| --- | --- |
| `play(wav, onState: (Boolean) -> Unit = {})` | `stop()` 후 `AudioTrack`(스트림) 재생성, **메인 스레드에서 즉시 `onState(true)`**, 재생 스레드 종료/중단 시 `onState(false)` |
| `stop()` | 정지 플래그, pause/flush, 스레드 중단 |
| `isPlaying()` | 현재 소리 여부 |

종료 전에 버퍼 꼬리(`tailMs = 버퍼 길이 + 120 ms`)를 기다립니다. 아니면 마지막 음절이 잘립니다. `onState` 는 재생 스레드에서 올 수 있어 UI 는 `ui.post`.

## audio/Exporter.kt

`save(context, wav, baseName): String`, 사용자에게 보여줄 경로를 반환합니다.

- Android 10+: `MediaStore.Audio` 에 `Music/VOICEVOX/<name>.wav` 로 삽입, `IS_PENDING=1 → 쓰기 → 0`. **저장 권한 불필요**.
- Android 9 이하: `getExternalFilesDir(Music)` 에 기록(minSdk 26 이라 실제로는 26–28 이 이 분기).

실패는 예외를 던지고 호출자가 잡아 「저장 실패: 이유」를 표시합니다.

## net/VoicebankRepo.kt

| 멤버 | 설명 |
| --- | --- |
| `list(): List<Asset>` | `VOICEVOX/voicevox_vvm` 의 `0.17.1` 릴리스 애셋을 읽음. **`s*.vvm`(가창) 제외** |
| `download(asset, dest, onProgress: (Int) -> Unit)` | `.part` 에 쓰고 rename. 진행률은 바이트 |
| `Asset(name, size, url)` / `sizeText` | 목록 표시용 |

서명 검증은 하지 않습니다. 로드 시 core 가 meta 를 파싱하고, 깨진 패키지는 `loadVoiceModel` 단계에서 실패해 엔진을 죽이지 않습니다.

## tts/VoicevoxTtsService.kt

시스템 TTS 엔진(`TextToSpeechService`). 대외 계약:

| 콜백 | 동작 |
| --- | --- |
| `onGetVoices` | 언어마다 자리표시 voice 1 개(기본 음색 역조회용) + 스타일 × 3 언어마다 `voicevox-<styleId>-<suffix>` |
| `onGetDefaultVoiceNameFor` | 그 언어의 자리표시 이름 |
| `onIsValidVoiceName` / `onLoadVoice` | `voicevox-*` 형식이면서 styleId 가 현재 목록에 있을 때만 |
| `onIsLanguageAvailable` / `onLoadLanguage` | ja / zh / en. 국가 코드는 `TtsCompat.availability` 판정 |
| `onSynthesizeText` | **Binder 스레드에서 즉시 반환**, 합성은 단일 `worker` 스레드로 |
| `onStop` | `stopRequested=true; generation++`, 합성 중 청크는 다음 체크포인트에서 빠져나감 |

음색 우선순위: 시스템에서 선택한 voice > `Prefs.styleId` > 목록 첫 번째.
속도/음높이: 시스템 값을 앱 기준선에 곱/더함(`rate/100`, `log2(pitch/100)`), 둘 다 적용됩니다.
출력은 `callback.start(sampleRate, ENCODING_PCM_16BIT, channels)` → `audioAvailable(...)` 청크로 흐르고, 청크마다 `rangeStart` 로 자막 진행을 보고합니다.

**스레드 제약**: Binder 스레드에서 무거운 작업을 하지 마세요. 호출 측이 먼저 타임아웃해 「소리 없음」으로 판단합니다.

## tts/TtsCompat.kt

순수 함수 모음: `placeholderVoiceName` / `defaultVoiceName` / `styleIdOf` / `availability`. voice 이름 문자열 프로토콜을 여기 모아 UI 와 서비스가 따로 구현하지 않게 합니다.

## tts/TtsCheckDataActivity.kt

구형 `CHECK_TTS_DATA` 탐사에 응답(화웨이 EMUI / HarmonyOS 가 기본 엔진 지정 전에 물어봄). UI 없음(`Theme.NoDisplay`).

## alarm/

| 멤버 | 설명 |
| --- | --- |
| `AlarmScheduler.schedule(context, minutes, text)` | `RTC_WAKEUP`. 정확 알람 권한이 있으면 `setExactAndAllowWhileIdle`, 없으면 `setAndAllowWhileIdle` |
| `AlarmScheduler.cancel(context)` | 같은 `requestCode`(1001) 취소 |
| `AlarmReceiver` | `startForegroundService` 만 수행, 합성하지 않음 |
| `SpeakAlarmService` | 포그라운드 서비스(`mediaPlayback`): `startForeground` → 백그라운드에서 `ensure` + `synthesize` + `Player.play`, 재생 종료·예외·60 초 워치독 시 `stopSelf()` |

`alarm_speaking` 채널은 `IMPORTANCE_LOW`(울리지 않고 프로세스만 유지).

## ui/

| 클래스 | 역할 |
| --- | --- |
| `Locales` | 언어 상수 + `wrap(Context)`. Application 과 Activity 모두 호출 |
| `BaseActivity` | `attachBaseContext` 에서 언어 교체, `onCreate` 에서 창 배경 보정 |
| `MainActivity` | 상태 기계(`warming`/`synthesizing`/`lastError`), 문구 칩, 음성 입력, 내보내기, `ACTION_SEND`/`ACTION_PROCESS_TEXT`, `showFallback` |
| `SettingsActivity` | 음색, 세 파라미터, 교차 언어, 문구, 사전, 지연 읽기, 절전, 외형(테마/색상/모양/턱), 언어, 음원 입구, 정보 |
| `VoicesActivity` | 설치 목록(내장 삭제 불가), 원격 다운로드, SAF 가져오기 |
| `PhrasesActivity` | 문구 추가/삭제(최대 6) |
| `DictionaryActivity` | 2 단계 입력으로 추가, 길게 눌러 삭제. 변경 후 `Engine.applyUserDict` |

uikit 에서 쓰는 위젯: `UikitButton`, `UikitListItem`, `UikitSlider`, `UikitProgressBar`, `UikitPickerActivity`, `UikitFullInputActivity`, `UikitFullListActivity`, `UikitFullConfirmActivity`, `UikitFullTextActivity`, `UikitTheme`, `UikitUi`, `UikitConfig`, `WearHardwareUtils`.

> `UikitProgressBar` 는 **코드로만 생성**해야 합니다(인자 하나짜리 생성자). XML 에 두면 `setContentView` 에서 `InflateException`.
