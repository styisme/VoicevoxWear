# 서드파티 구성 요소와 라이선스

**한국어** · [简体中文](THIRD-PARTY-NOTICES.md) · [繁體中文](THIRD-PARTY-NOTICES.zh-TW.md) · [English](THIRD-PARTY-NOTICES.en.md) · [日本語](THIRD-PARTY-NOTICES.ja.md)

이 저장소에는 **소스 코드와 Gradle 의존성만** 있습니다. 실행에 필요한 큰 바이너리(사전, 음원, onnxruntime, core AAR)는
`tools/fetch-assets.sh` 가 상류 공식 릴리스에서 받아오며 git 에 넣지 않습니다 — 파일 하나가 GitHub 100 MB 한도에 가깝거나 넘고,
상류 버전을 따라가기도 쉬워집니다.

라이선스 경계(어디가 MIT 이고 어디가 아닌지)는 [LICENSE-SCOPE.md](LICENSE-SCOPE.md), 약관 원문은 [`docs/licenses/`](docs/licenses/) 에 있습니다.

## APK 에 포함되는 것

| 구성 요소 | 버전 | 라이선스 | 출처 |
| --- | --- | --- | --- |
| VOICEVOX CORE(`voicevoxcore-android`) | 0.17.1 | MIT(© 2021 Hiroshiba Kazuyuki) | `app/libs/voicevoxcore-android-0.17.1.aar`, [VOICEVOX/voicevox_core](https://github.com/VOICEVOX/voicevox_core) |
| voicevox_onnxruntime | 1.17.3 | **VOICEVOX ONNX Runtime 이용약관**(MIT 기반 ONNX Runtime + VOICEVOX 판 추가 조항) | `app/src/main/jniLibs/arm64-v8a/libvoicevox_onnxruntime.so`, [VOICEVOX/onnxruntime-builder](https://github.com/VOICEVOX/onnxruntime-builder) |
| Open JTalk 사전 | 1.11.1 | 수정 BSD 3 조항(© 2009 나라 선단 과학기술대학원대학) | `app/src/main/assets/dict/`, `COPYING` 동봉 |
| VOICEVOX 음원 `0.vvm` | 0.17.1 | VOICEVOX 음성 모델 이용약관 + 캐릭터별 약관 | [VOICEVOX/voicevox_vvm](https://github.com/VOICEVOX/voicevox_vvm) 릴리스 |
| 즌코 계열 음원 약관(ずんだもん 등) | 2026-12-06 취득 | 캐릭터 본체 약관(SSS / 즌코 프로젝트, 일본법) | <https://zunko.jp/con_ongen_kiyaku.html> |
| Gson | 2.10.1 | Apache-2.0 | Maven Central |
| Kotlin 표준 라이브러리 | 1.9.24 | Apache-2.0 | Maven Central |
| wear-uikit(동봉) | 이 저장소의 `:uikit` | MIT(저자 동일) | [styisme/wear-uikit](https://github.com/styisme/wear-uikit) |

> **휴대폰판과의 핵심 차이**: 시계판에는 AndroidX / Material Components 가 **없고**, `jump3r`(MP3 인코더)도 **없습니다**.
> 전자는 동봉 uikit 이 `android.useAndroidX=false` 를 요구하기 때문이고([docs/DECISIONS.md](docs/DECISIONS.md) ADR-0007),
> 후자는 시계가 WAV 만 내보내기 때문입니다([ADR-0006](docs/DECISIONS.md)). 따라서 이 앱에는 **LGPL 구성 요소가 없습니다**.

> `0.vvm` 은 **음원**입니다. VOICEVOX 음성 모델 이용약관은 「내장해 재배포」를 허용하므로 APK 에 넣는 것은 허용됩니다.
> 다만 약관을 보존하고, 음성을 공개할 때 `VOICEVOX:캐릭터명` 으로 크레딧해야 합니다(기본 음색은 ずんだもん이므로 `VOICEVOX:ずんだもん`).
> 캐릭터별 추가 제한(정치·종교·비방 등)은 약관에 있으며 이 프로젝트 코드의 MIT 와 무관합니다.

> 이 앱에는 **앱 내 라이선스 화면이 없습니다**(휴대폰판에는 `LicenseActivity` 가 있음). 이 파일과 `docs/licenses/` 가 기준이며,
> APK 안의 `assets/licenses/voicevox_vvm_TERMS.txt` 는 `tools/fetch-assets.sh` 가 상류에서 가져옵니다.

## 개발·빌드 시에만 쓰는 것

| 구성 요소 | 라이선스 | 용도 |
| --- | --- | --- |
| Gradle / AGP / Kotlin 컴파일러 | Apache-2.0 | 빌드 |
| Android SDK platform-34 / build-tools 34.0.0 | Android SDK 라이선스 | 컴파일, `aapt2` 검증 |
| `tools/fetch-assets.sh` 의 curl / tar | 시스템 도구 | 애셋 취득 |

## 이 프로젝트의 라이선스

코드는 **MIT**, [LICENSE](LICENSE) 참조. 배포 시 다음을 남기세요.

- `LICENSE`, `LICENSE-SCOPE.md`, `THIRD-PARTY-NOTICES.md`
- `docs/licenses/` 의 약관 5 종
- APK 안의 `assets/licenses/` 와 `assets/dict/COPYING`

issue/PR 기여는 기본적으로 MIT 로 병합합니다. 다르면 PR 에서 먼저 밝혀 주세요.
