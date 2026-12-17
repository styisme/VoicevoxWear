# AI 참여 고지

**한국어** · [简体中文](AI_DISCLOSURE.md) · [繁體中文](AI_DISCLOSURE.zh-TW.md) · [English](AI_DISCLOSURE.en.md) · [日本語](AI_DISCLOSURE.ja.md)

> 최종 갱신: 2026-12-17(버전 0.4.0). 참여 범위나 위험이 실질적으로 바뀌면 함께 갱신합니다.
> 환경과 검증 경계: [docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md) · 아키텍처: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

## 요점

이 프로젝트(VOICEVOX WEAR, VOICEVOX CORE 0.17.1 의 Wear OS 이식)는 대규모 언어 모델을 사용해 개발했습니다.
**코드는 거의 전부 AI 가 생성했고, 사람은 목표 정의·수용 판단·빌드 디버깅·릴리스 결정을 담당했습니다.**

「100% AI 생성」이라고 하지 않습니다. 버전 번호, 모든 용량 수치, 「이건 안 되니 저걸로」라는 판단은 사람이 책임집니다.

## AI 가 한 부분

- `app/src/main/java/com/styisme/voicevoxwear/**`: Kotlin(엔진 래퍼, 애셋 해제, 교차 언어 음소기 이식, 시스템 TTS 서비스, 다섯 화면, 알람 서비스)
- `app/src/main/res/**`: 레이아웃, 테마, 3 개 언어 문구 초안(중/영/일)
- `app/proguard-rules.pro`, `app/build.gradle.kts`, `tools/fetch-assets.sh`, `.github/workflows/android.yml`: 빌드와 CI 초안
- `docs/**`, `README*`, `CHANGELOG.md`: 구조와 초안

## 사람이 한 부분

- 목표와 경계: 말하기만(노래 없음), 둥근 화면, 오프라인, 시스템 TTS 신원 유지, 「용량 감축 외 전부」라는 취사선택
- 상류 사실 확인: 0.17.1 AAR 은 arm64/x64 만, ORT 에 Android armv7 없음, `StyleType` 실제 값, `.vvm` 안 `ras.bin` 의 암호화 컨테이너
- 빌드 디버깅: TLS 가로채기로 인한 `SunCertPathBuilderException`, `sdkmanager` 가 manifest 를 못 받음, AGP 의 `extractNativeLibs` 경고, AAPT 아포스트로피 이스케이프
- 수용: 크래시가 실제로 고쳐졌는지(0.2.0), 교차 언어가 올바른 단일 입구에 붙었는지, 크기가 수용 가능한지
- 릴리스: 버전 번호, 태그, 릴리스 노트, 직링크, 그리고 「미검증」 같은 표현의 신중함

## 알려진 한계(AI 생성과 무관한 현재의 엔지니어링 사정)

- 자동 테스트 없음, 에뮬레이터 없음(빌드 머신에 KVM 없음). 실행 시 동작은 실기기 피드백에만 의존
- 크래시 로그 저장 없음: 화면의 `showFallback` 으로만 확인 가능
- 32 비트 불가, 이유는 [docs/32bit.md](docs/32bit.md)
- Wear Tile 미구현, 이유는 [docs/DECISIONS.md](docs/DECISIONS.md) ADR-0007

## 출처와 귀속

VOICEVOX CORE, 음원, ONNX Runtime, Open JTalk 사전의 저작권과 조건은 각 권리자에게 있습니다.
[THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) 를 보세요. 이 파일은 **코드가 어떻게 작성되었는지**만 밝히며 상류 라이선스를 바꾸지 않습니다.
