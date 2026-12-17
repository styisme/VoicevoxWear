# 条款原文

**简体中文**

这里放的是随包组件与音源的**条款原文**，逐字取自上游，未做修改。效力以原文为准。
对每个组件的归属与是否可再分发的结论，见 [../../LICENSE-SCOPE.md](../../LICENSE-SCOPE.md) 与 [../../THIRD-PARTY-NOTICES.md](../../THIRD-PARTY-NOTICES.md)。

| 文件 | 对应组件 | 上游出处 |
| --- | --- | --- |
| `VOICEVOX-CORE-MIT.txt` | VOICEVOX CORE 0.17.1 | [VOICEVOX/voicevox_core](https://github.com/VOICEVOX/voicevox_core) |
| `VOICEVOX-ONNXRUNTIME-TERMS.txt` | voicevox_onnxruntime 1.17.3 | [VOICEVOX/onnxruntime-builder](https://github.com/VOICEVOX/onnxruntime-builder) |
| `OPEN-JTALK-DIC-COPYING.txt` | Open JTalk 词典 1.11.1 | 随词典分发（`assets/dict/COPYING`） |
| `VOICEVOX-VOICE-MODEL-TERMS.txt` | VOICEVOX 音声モデル利用規約（`0.vvm`） | [VOICEVOX/voicevox_vvm](https://github.com/VOICEVOX/voicevox_vvm) release 内的 `TERMS.txt` |
| `ZUNKO-VOICE-TERMS.txt` | ずんだもん等ずん子系角色的本体条款 | <https://zunko.jp/con_ongen_kiyaku.html>（2026-12-06 取得） |

两点提醒：

1. `0.vvm` 允许「組み込んで再配布」，但**公开音频必须署名**（如 `VOICEVOX:ずんだもん`），且角色条款里的禁止用途（政治、宗教、诽谤、真人相似等）始终有效。
2. `voicevox_vvm_TERMS.txt` 里每个角色节只写「详细请看 zunko.jp」并给链接，所以 `ZUNKO-VOICE-TERMS.txt` 也一并随仓库，否则等于只给了目录没给条文。

APK 内同样会带一份 `assets/licenses/voicevox_vvm_TERMS.txt`，由 `tools/fetch-assets.sh` 从上游拉取。
