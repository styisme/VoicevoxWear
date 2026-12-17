# AI 参与声明

**简体中文** · [繁體中文](AI_DISCLOSURE.zh-TW.md) · [English](AI_DISCLOSURE.en.md) · [日本語](AI_DISCLOSURE.ja.md) · [한국어](AI_DISCLOSURE.ko.md)

> 最后更新：2026-12-17（版本 0.4.0）。参与范围或风险发生实质变化时同步更新本文件。
> 环境与验证边界：[docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md)｜架构：[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

## 核心表述

本项目（VOICEVOX WEAR，VOICEVOX CORE 0.17.1 的 Wear OS 移植）在开发过程中使用了大型语言模型。
**代码几乎全部由 AI 生成；人负责目标定义、验收判断、构建排错、发布决策。**

不说「100% AI 生成」：每个版本号、每条体积数字、每次「这样不行换那样」的判断，都由人承担。

## AI 参与的部分

- `app/src/main/java/com/styisme/voicevoxwear/**`：Kotlin 代码（引擎封装、资产解包、跨语种音素器移植、系统 TTS 服务、五个页面、闹钟服务）
- `app/src/main/res/**`：布局、主题、三语文案初稿（简中 / 英 / 日）
- `app/proguard-rules.pro`、`app/build.gradle.kts`、`tools/fetch-assets.sh`、`.github/workflows/android.yml`：构建与 CI 初稿
- `docs/**`、`README*`、`CHANGELOG.md` 的结构与初稿

## 人做的部分

- 目标与边界：只做说话不做唱歌、圆屏、离线、保留系统 TTS 身份、「除压体积外都要」的取舍
- 上游事实核查：0.17.1 的 AAR 只有 arm64/x64、ORT 无 Android armv7、`StyleType` 实际取值、`.vvm` 内 `ras.bin` 的加密容器
- 构建排错：TLS 拦截导致 `SunCertPathBuilderException`、`sdkmanager` 拉不到 manifest、AGP 的 `extractNativeLibs` 警告、AAPT 的撇号转义
- 验收：闪退是否真被修掉（0.2.0）、跨语种是否挂在正确入口、包体是否可接受
- 发布：版本号、tag、Release 说明、直链交付，以及「未验证」这类表述的分寸

## 已知限制（与 AI 生成无关，属于工程现状）

- 无自动化测试、无模拟器（构建机无 KVM），运行期行为只靠使用者真机反馈
- 无崩溃日志落盘：闪退信息只能靠界面上的 `showFallback` 展示
- 32 位不可行，原因见 [docs/32bit.md](docs/32bit.md)
- Wear Tile 未实现，原因见 [docs/DECISIONS.md](docs/DECISIONS.md) ADR-0007

## 引用与来源

VOICEVOX CORE、音源、ONNX Runtime、Open JTalk 词典的版权与条款归各自权利人，见 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。
本文件只声明**代码是怎么写出来的**，不改变任何上游许可。
