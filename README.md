# VOICEVOX WEAR

**简体中文** · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

📖 上手文档在 [Wiki](https://github.com/styisme/VoicevoxWear/wiki)：安装、使用、音源、设置、构建、常见问题，简中 / 繁中 / English / 日本語 / 한국어 五语。

VOICEVOX 的 **Wear OS 手表端离线语音合成**应用。从手机版 [VoicevoxAndroid](https://github.com/styisme/VoicevoxAndroid) 把「文字 → 语音」这一条链路重新移植到圆屏手表上，界面站在自己的手表 UI 库 [wear-uikit](https://github.com/styisme/wear-uikit) 上。

- **只说话，不唱歌**：不走 `s0.vvm`（歌声库），不做乐谱/音高编辑。
- **跨语种**：中文先按普通话音节转成片假名再合成（移植手机版 `ZhJa`，2.7 万单字 + 3.6 万词组读音表），不是日语汉字音读。
- **完全离线**：词典、音源、onnxruntime 都在 APK 里，推理在本机 CPU 上跑，不联网也能出声。
- **同时是系统 TTS 引擎**：装完后在「设置 → 无障碍 → 文字转语音」里选 `VOICEVOX WEAR`，其它 App 和通知朗读就会用它。

[![release](https://img.shields.io/github/v/release/styisme/VoicevoxWear?label=release)](https://github.com/styisme/VoicevoxWear/releases)
[![license](https://img.shields.io/github/license/styisme/VoicevoxWear)](LICENSE)

当前版本 **0.5.0**（`versionCode 500`），产物 `VOICEVOX-WEAR-0.5.0-arm64-v8a.apk`，86 MiB。

## 现在能做什么

| 功能 | 说明 |
| --- | --- |
| 说话 | 输入文字 → 俊达萌出声；合成后立即播放，再点一次是停止 |
| 常用短语 | 首屏四颗胶囊，点一下即念；长按进编辑页（最多 6 条） |
| 语音输入 | 调系统识别器，说完直接念；手表没有识别器时只提示不可用 |
| 分享朗读 | 其它应用分享文本、或选中文字点「朗读」，进入应用即念 |
| 保存音频 | 长按「说话」把这次合成的 WAV 存进 `Music/VOICEVOX/` |
| 延时朗读 | 10 / 30 / 60 分钟后把当前这句念出来（前台服务，息屏也念得完） |
| 音色 | 内置 `0.vvm` 的 **4 个角色 10 个说话 style 全部列出**：ずんだもん ノーマル(3)/あまあま(1)/ツンツン(7)/セクシー(5)、四国めたん ノーマル(2)/あまあま(0)/ツンツン(6)/セクシー(4)、春日部つむぎ ノーマル(8)、雨晴はう ノーマル(10) |
| 跨语种 | 中文 → 片假名（可关）；日语原样走，纯英文/数字透传 |
| 用户词典 | 给专有名词钉死片假名读音，改完即时生效 |
| 参数 | 语速 0.5–2.0、音调 −0.15–0.15、抑扬 0–2.0 |
| 省电档 | 单线程推理 + 16 kHz 输出（下次启动生效） |
| 音源管理 | 另外 27 个音源包不内置，按需联网下载；也可从「文件」导入本地 `.vvm` |
| 系统 TTS | 上报 ja / zh / en 三种语言；语速、音高随系统设置联动 |
| 最近说的 | 本地保存最近 12 条 |
| 外观 | 深色模式（跟随系统/浅色/深色）、自动取色（Android 12+ 跟随壁纸）、屏幕形状（自动/圆形/方形）、下巴留白 |
| 语言 | 跟随系统 / 简体中文 / 繁體中文 / English / 日本語 / 한국어，切换后整个应用即时重建 |
| 交互 | 圆屏双侧留白、滚动时子项缩放透视、旋转表冠滚动 |

## 架构一图

```
 ui/   Main · Settings · Voices · Phrases · Dictionary
 tts/  VoicevoxTtsService（系统 TTS 引擎身份）   alarm/ Scheduler · Receiver · SpeakAlarmService
        └──────────────┬──────────────────────────────────────┘
                engine/  Engine（唯一合成器 + 8MB 缓存）· Installer · Prefs · UserDictStore
                audio/   Wav · Player（AudioTrack 流式）· Exporter（MediaStore）
                net/     VoicebankRepo（GitHub release）
                zh/      ZhJa（中文 → 片假名，唯一入口挂在 Engine.synthesize）
                ↓
       voicevoxcore-android 0.17.1（JNI）+ voicevox_onnxruntime 1.17.3
       assets/{dict 103MB, models/0.vvm 59MB, zh 词表} → 首次启动解包到 filesDir
```

三条设计纪律：`engine` 不认识 UI（靠进度回调）、`audio` 不认识引擎（只吃 WAV 字节）、跨语种只有一处入口（界面 / TTS / 闹钟共用）。
完整分层、线程模型、启动时序、降级矩阵与扩展点见 **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**。

## 文档

| 文档 | 内容 |
| --- | --- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 分层与依赖方向、与手机版的映射、线程模型、冷启动时序、合成数据流、状态机与降级、存储布局、打包策略、扩展点、技术债 |
| [docs/API.md](docs/API.md) | 模块级接口：签名、线程约束、失败返回、不变量 |
| [docs/DECISIONS.md](docs/DECISIONS.md) | 决策记录（ADR）：ARM64-only、style 全展示与 `STREAMING_TALK` bug、闪退根因、跨语种单入口、不做唱歌 / 不做压体积、Tile 暂缓、闹钟方案、不引 AndroidX |
| [docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md) | 环境坑、验证矩阵（能证明什么 / 不能证明什么）、硬约束清单、责任边界 |
| [docs/32bit.md](docs/32bit.md) | 为什么做不出 armeabi-v7a |
| [CHANGELOG.md](CHANGELOG.md) | 0.1.0 → 0.5.0 |
| [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) | 随包组件与条款（`docs/licenses/` 为原文） |
| [LICENSE-SCOPE.md](LICENSE-SCOPE.md) | 哪些是 MIT、哪些不是 |
| [AI_DISCLOSURE.md](AI_DISCLOSURE.md) | AI 参与范围与人的职责 |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 构建、改动流程、版本号规则、不要做的事 |

顶层六份文档与 `docs/API`、`docs/DEVELOPMENT-CONSTRAINTS` 都有五语版本（`.en` / `.ja` / `.ko` / `.zh-TW` 后缀）；架构与决策文档只有中文。

## 体积

Release 包（arm64-v8a，实测）**86 MiB / 90.5 MB**：

| 内容 | 大小 |
| --- | --- |
| Open JTalk 词典 `sys.dic` 等 | 103 MB（压缩后约 24 MB） |
| 内置音源 `0.vvm` | 59.3 MB（**不压缩**，见下） |
| `libvoicevox_onnxruntime.so` | 15.3 MB |
| `libvoicevox_core_java_api.so` + `libc++_shared.so` | 5.4 MB |
| 代码 / 资源 / Gson | 约 1 MB |

首次启动会把词典和 `0.vvm` 从 APK 解到 `filesDir`（约 165 MB），设备上要留够空间；第二次启动直接复用（`bundle.txt` marker + 文件长度比对）。`0.vvm` 用 `noCompress` 存是刻意的：只有不压缩才能拿到真实长度做「已解包」判断，否则每次冷启动都要重拷 59 MB。

## 关于 32 位

**当前只出 arm64-v8a。** 不是构建设置的问题：VOICEVOX 官方 `voicevoxcore-android` 只有 `arm64-v8a` / `x86_64` 两套 `.so`，配套 onnxruntime 也只有 `android-arm64` / `android-x64`，而 0.17.1 的模型容器依赖 VOICEVOX 自建（未公开）的 ORT 分支。完整推导见 [docs/32bit.md](docs/32bit.md)。

```bash
adb shell getprop ro.product.cpu.abilist   # 确认设备 ABI
```

## 构建

```bash
# 1) 拉资产（词典 23.6MB + 0.vvm 59.3MB + onnxruntime 15.3MB + core AAR）
tools/fetch-assets.sh

# 2) 编译（JDK 17、Android SDK 34）
./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-arm64-v8a-release.apk
```

不入库、靠脚本还原的目录：`app/src/main/assets/{dict,models,licenses}`、`app/src/main/jniLibs/`、`app/libs/*.aar`。
只出别的 ABI 时用 `-Pwear.abis`（前提是 jniLibs 里有对应的 `.so`）。

### 签名

发布出来的 APK 是 **debug 签名**（`CN=Android Debug`）。原因很简单：正式 keystore 不入库，构建环境里没有它，
`app/build.gradle.kts` 就按「有 `NAS_*` 环境变量用正式签名、没有就退回 debug」处理。

想用自己的签名，配好四个环境变量再构建：

```bash
export NAS_KEYSTORE_PATH=/path/to/release.jks NAS_KEYSTORE_PASSWORD=... \
       NAS_KEY_ALIAS=... NAS_KEY_PASSWORD=...
```

⚠️ 换签名等于换应用身份：已安装旧包的设备必须先卸载，**设置、用户词典、已下载的音源、系统 TTS 引擎选择都会丢**。
所以本仓库的 release 一直沿用同一把 debug key 做过渡，等愿意承担一次重装再切正式签名。

## 已知未做

- **Wear Tile**：需要 `androidx.wear.tiles`，与 vendored uikit 的 `android.useAndroidX=false` 冲突，且国内手表多为魔改 Wear。理由与做法见 [ADR-0007](docs/DECISIONS.md)。
- **继续压体积**：当前 86 MiB 视为可接受（[ADR-0006](docs/DECISIONS.md)）。

## 许可

代码 **MIT**（[LICENSE](LICENSE)）。音源、ONNX Runtime、词典各有条款，不是 MIT —— 分发或公开生成音频前请读 [LICENSE-SCOPE.md](LICENSE-SCOPE.md) 与 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。公开发布合成音频时署名 `VOICEVOX:ずんだもん`。
