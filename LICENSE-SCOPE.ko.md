# 라이선스 범위

**한국어** · [简体中文](LICENSE-SCOPE.md) · [繁體中文](LICENSE-SCOPE.zh-TW.md) · [English](LICENSE-SCOPE.en.md) · [日本語](LICENSE-SCOPE.ja.md)

이 저장소는 부분마다 조건이 달라 「MIT」 한 마디로 정리할 수 없습니다. 항목별로 봅니다.

| 부분 | 위치 | 조건 | 상업적 이용 |
| --- | --- | --- | --- |
| 앱 코드(Kotlin / res / tools) | `app/src/**`, `tools/**` | **MIT**(이 저장소의 [LICENSE](LICENSE)) | 가능 |
| 동봉 UI 라이브러리 | `uikit/**` | **MIT**(상류 [styisme/wear-uikit](https://github.com/styisme/wear-uikit)) | 가능 |
| VOICEVOX CORE 바인딩 | `app/libs/voicevoxcore-android-0.17.1.aar` | **MIT**(© Hiroshiba Kazuyuki) | 가능 |
| voicevox_onnxruntime | `app/src/main/jniLibs/**` | **VOICEVOX ONNX Runtime 이용약관** | 약관 참조 |
| Open JTalk 사전 | `app/src/main/assets/dict/**` | **수정 BSD 3 조항**(NAIST) | 가능, 저작권·면책 고지 유지 |
| 음원 `0.vvm` | `app/src/main/assets/models/**` | **VOICEVOX 음성 모델 이용약관** + 캐릭터 약관(ずんだもん 등은 zunko.jp) | 약관 참조 |
| 생성된 오디오 | 실행 산출물 | 사용자에게 귀속. 단 **공개 시** `VOICEVOX:캐릭터명` 크레딧 필요 | 약관 참조 |

## 헷갈리기 쉬운 세 가지

1. **코드 MIT ≠ 음원 자유 사용.** 음원은 「내장해 재배포」가 허용된 자산일 뿐 MIT 가 아닙니다. 캐릭터 제한(정치·종교·비방·실제 인물 유사 등)은 항상 유효하며 이 저장소의 코드 라이선스와 무관합니다.
2. **`voicevox_onnxruntime` 은 순수 MIT 가 아닙니다.** MIT 인 ONNX Runtime 을 기반으로 하지만 VOICEVOX 배포본에는 자체 약관이 붙습니다. 원문은 [`docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt`](docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt).
3. **사전은 별도 저작권이 있습니다.** Open JTalk 사전은 나라 선단 과학기술대학원대학의 성과이며 `COPYING` 을 함께 배포해야 합니다(`tools/fetch-assets.sh` 가 `assets/dict/` 에 넣습니다).

## 배포 시 남길 파일

```
LICENSE
LICENSE-SCOPE.md
THIRD-PARTY-NOTICES.md
docs/licenses/VOICEVOX-CORE-MIT.txt
docs/licenses/VOICEVOX-ONNXRUNTIME-TERMS.txt
docs/licenses/OPEN-JTALK-DIC-COPYING.txt
docs/licenses/VOICEVOX-VOICE-MODEL-TERMS.txt
docs/licenses/ZUNKO-VOICE-TERMS.txt
```
