# 기여하기

**한국어** · [简体中文](CONTRIBUTING.md) · [繁體中文](CONTRIBUTING.zh-TW.md) · [English](CONTRIBUTING.en.md) · [日本語](CONTRIBUTING.ja.md)

1 인 저장소지만 절차를 적어 둡니다(다음 사람, 혹은 미래의 나를 위해).

## 환경

```bash
# JDK 17 + Android SDK 34 (platform-34 / build-tools 34.0.0)
tools/fetch-assets.sh            # 사전 + 0.vvm + onnxruntime + core AAR (git 미포함)
./gradlew :app:assembleRelease
# 산출물: app/build/outputs/apk/release/app-arm64-v8a-release.apk
```

환경 함정(TLS 가로채기, `sdkmanager` 실패, 에뮬레이터 없음)과 각 검증이 무엇을 증명하는지는
[docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md) 에 있습니다. **코드를 고치기 전에 3 절 「하드 제약」을 읽으세요** —
각 항목은 실제 사고(style 목록 비어 있음, 시작 크래시, 콜드 스타트마다 59 MB 재복사)에 대응합니다.

## 절차

1. 브랜치는 `main` 하나, 직접 커밋. 커밋 메시지는 중국어 한 줄로 무엇을 왜 바꿨는지.
2. `assembleRelease` 가 통과해야 하고, [검증 매트릭스](docs/DEVELOPMENT-CONSTRAINTS.md) 대로 확인해야 합니다.
3. 버전은 시맨틱 버전:
   - 버그 수정 → PATCH(0.4.1)
   - 기능 추가·문서 구조 변경 → MINOR(0.5.0)
   - 호환성 파괴(applicationId, 설정 저장 형식) → MAJOR
   - `versionCode = 주*10000 + 부*100 + 수`
4. 태그(`v0.4.0`) → GitHub Release 에 APK 첨부 → [CHANGELOG.md](CHANGELOG.md) 갱신.
5. 문서도 함께 갱신: 인터페이스는 [docs/API.md](docs/API.md), 구조는 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md),
   판단을 뒤집을 때는 **새** ADR 을 추가하고 옛 항목에 「ADR-xxxx 로 대체」를 적습니다.

## 하지 말 것

- `applicationId` 변경(다른 앱이 됩니다: 시스템 TTS 신원과 사용자 데이터가 사라짐)
- [ADR-0007 / ADR-0009](docs/DECISIONS.md) 를 읽지 않고 AndroidX 나 코루틴 추가
- `uikit/` 수정(상류 동봉본, 다음 동기화에서 충돌)
- `assets/`, `jniLibs/`, `libs/*.aar` 커밋
- 인자 하나짜리 uikit 위젯을 XML 에 두기(`InflateException`)
- Binder 스레드에서 합성(호출 측이 타임아웃)

## 커밋 메시지

```
0.4.0: 短语/语音输入/分享朗读/导出WAV/延时朗读/用户词典/本地音源导入/省电档/合成缓存
0.2.0: 修启动闪退（UikitProgressBar 移出 XML）+ 跨语种 + 改名换标
```

앞에 버전, 콜론 뒤에 범위. 버그 수정은 「修 xxx」로 시작합니다.

## 라이선스

제출은 MIT 로 병합하는 데 동의하는 것으로 봅니다([LICENSE](LICENSE)). 음원·사전·ONNX Runtime 을 건드리는 변경은 먼저
[LICENSE-SCOPE.md](LICENSE-SCOPE.md) 를 읽으세요 — 코드는 MIT, 음원은 MIT 가 아닙니다.
