# VOICEVOX WEAR

VOICEVOX 的 **Wear OS 手表端离线语音合成**应用。从手机版 [VoicevoxAndroid](https://github.com/styisme/VoicevoxAndroid) 把「文字 → 语音」这一条链路重新移植到圆屏手表上，界面全部站在自己的手表 UI 库 [wear-uikit](https://github.com/styisme/wear-uikit) 上。

- **只说话，不唱歌**：不走 `s0.vvm`（歌声库），也不做乐谱/音高编辑。
- **跨语种**：中文先按普通话音节转成片假名再合成（移植手机版 `ZhJa`，2.7 万单字 + 3.6 万词组读音表），不是日语汉字音读。
- **完全离线**：词典、模型、onnxruntime 都在 APK 里，推理在本机 CPU 上跑，不联网也能出声。
- **同时是系统 TTS 引擎**：装完后在「设置 → 无障碍 → 文字转语音」里选 `VoicevoxWear`，其它 App 和通知朗读就会用它。

## 现在能做什么

| 功能 | 说明 |
| --- | --- |
| 说话 | 输入文字 → 俊达萌出声；支持长文本（按句切块边合成边放） |
| 音色 | 内置 `0.vvm` 的 **4 个角色 10 个说话 style 全部列出**：ずんだもん ノーマル(3)/あまあま(1)/ツンツン(7)/セクシー(5)、四国めたん ノーマル(2)/あまあま(0)/ツンツン(6)/セクシー(4)、春日部つむぎ ノーマル(8)、雨晴はう ノーマル(10) |
| 跨语种 | 中文 → 片假名（可关）；日语原样走，纯英文/数字透传 |
| 参数 | 语速 0.5–2.0、音调 −0.15–0.15、抑扬 0–2.0 |
| 音源管理 | 另外 27 个音源包不内置，按需联网下载，装完即时可用、可删除 |
| 系统 TTS | 上报 ja / zh / en 三种语言；语速、音高随系统设置联动 |
| 最近说的 | 本地保存最近 12 条 |
| 外观 | 深色模式（跟随系统/浅色/深色）、自动取色（Android 12+ 跟随壁纸）、屏幕形状（自动/圆形/方形）、下巴留白 |
| 语言 | 跟随系统 / 简体中文 / English / 日本語，切换后整个应用即时重建 |
| 交互 | 圆屏双侧留白、滚动时子项缩放透视、旋转表冠滚动 |
| 常用短语 | 首屏四颗胶囊，点一下就念；点不了键盘也能说「我到了」 |
| 语音输入 | 调系统识别器，说完直接念（手表没装识别器只提示不可用） |
| 分享朗读 | 别的应用分享文本、或选中文字选「朗读」，进入即念 |
| 保存音频 | 长按「说话」把这次合成的 WAV 存进音乐库（`Music/VOICEVOX`） |
| 延时朗读 | 10 / 30 / 60 分钟后把当前这句念出来，走前台服务 |
| 用户词典 | 给专有名词钉死片假名读音，改完即时生效 |
| 本地音源 | 从「文件」里直接导入 `.vvm`，不用等联网 |
| 省电档 | 单线程推理 + 16kHz 输出，续航换一点细腻度 |
| 合成缓存 | 8 MB LRU，重复朗读同一句立即出声 |

## 更新日志

### 0.4.0

除「继续压体积」外，把上一版列出的功能全部落地：

- 常用短语胶囊（首屏点按即念、长按进编辑页，最多 6 条）
- 语音输入（`RecognizerIntent`，说完即念）
- 分享文字 / 选中文字「朗读」直接进应用就念（`ACTION_SEND` / `ACTION_PROCESS_TEXT`）
- 长按「说话」把 WAV 存到 `Music/VOICEVOX`（Android 10+ 走 MediaStore，无需权限）
- 延时朗读 10/30/60 分钟（AlarmManager + 前台服务，精确闹钟没权限时自动降级）
- 用户词典（词 → 片假名读音，增删即时挂到 OpenJTalk 上）
- 本地 `.vvm` 导入（SAF 选文件，拷进音源目录并热装载）
- 省电档（单线程 + 16kHz，下次启动生效）
- 8 MB LRU 合成缓存

### 0.3.0

圆屏双侧留白、自动取色、深色模式三档、屏幕形状/下巴留白、跟随系统/中/英/日多语言。

## 体积

Release 包（arm64-v8a，实测）**86 MiB / 90.5 MB**：

| 内容 | 大小 |
| --- | --- |
| Open JTalk 词典 `sys.dic` 等 | 103 MB（压缩后约 24 MB） |
| 内置音源 `0.vvm` | 59.3 MB |
| `libvoicevox_onnxruntime.so` | 15.3 MB |
| `libvoicevox_core_java_api.so` + `libc++_shared.so` | 5.4 MB |
| 代码 / 资源 / Gson | 约 3 MB |

首次启动会把词典和 `0.vvm` 从 APK 解到 `filesDir`（约 165 MB），所以设备上要留够空间；第二次启动直接复用。

## 关于 32 位

**当前只出 arm64-v8a（以及给模拟器的 x86_64），出不了 armeabi-v7a。** 这不是构建设置的问题：VOICEVOX 官方发布的 `voicevoxcore-android` 只有 `arm64-v8a` / `x86_64` 两套 `.so`，配套的 onnxruntime 产物也只有 `arm64` / `x64`，而 0.17.1 的模型容器又依赖 VOICEVOX 自建（未公开）的 ORT 分支才能读。完整推导和替代路线见 [docs/32bit.md](docs/32bit.md)。

如果你的表是 32 位 only，先用这条命令确认：

```bash
adb shell getprop ro.product.cpu.abilist
```

## 构建

```bash
# 1) 拉资产（词典 23.6MB + 0.vvm 59.3MB + onnxruntime 15.3MB + core AAR）
tools/fetch-assets.sh

# 2) 编译（JDK 17、Android SDK 34）
./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-arm64-v8a-release.apk
```

这两个目录不入库，靠脚本还原：`app/src/main/assets/{dict,models,licenses}`、`app/src/main/jniLibs/`、`app/libs/*.aar`。

签名走环境变量，没配就落到 debug 签名：

```bash
export NAS_KEYSTORE_PATH=/path/to/keystore.jks NAS_KEYSTORE_PASSWORD=… NAS_KEY_ALIAS=… NAS_KEY_PASSWORD=…
```

想换 ABI 组合：`./gradlew :app:assembleRelease -Pwear.abis=arm64-v8a,x86_64`（`armeabi-v7a` 需要你自备 `jniLibs/armeabi-v7a/libvoicevox_onnxruntime.so`，见 docs）。

## 和手机版的差异

| 项 | 手机版 | 这里 |
| --- | --- | --- |
| 唱歌（`s0.vvm` / 乐谱） | 有 | 不做 |
| 中文 → 假名音素器（`ZhJa.kt`，2.7 万字表） | 有 | 有（整份移植，词表 `assets/zh/*.tsv` 随包，开关在设置里） |
| 音源 | 全部内置 | 只内置 `0.vvm`（4 角色共享一份模型，删不掉省不了空间，全部展示），其余 27 个联网下载 |
| 界面 | 手机 Material | 圆屏滚动 + wear-uikit 组件（列表/滑块/确认/输入都用库里的全屏 Activity） |

## 目录

```
app/                       # 应用本体
  src/main/java/…/engine/  # Installer（资产解包）、Engine（core 封装）、Prefs
  src/main/java/…/tts/     # 系统 TTS 引擎（Service / 兼容判定 / CHECK_TTS_DATA）
  src/main/java/…/ui/      # 说话页、设置、音源管理
  src/main/java/…/audio/   # WAV 解析 + AudioTrack 播放
  src/main/java/…/net/     # 音源包下载（GitHub Release）
uikit/                     # 从 wear-uikit vendor 进来的 UI 库（源码内联，避免 AAR 版本冲突）
tools/fetch-assets.sh      # 资产还原
docs/32bit.md              # 为什么出不了 arm32
```

## 更新日志

**0.3.0**

- 设置里新增「外观」：深色模式三档、自动取色开关、屏幕形状、下巴留白。
- 设置里新增「语言」：跟随系统 / 简体中文 / English / 日本語，全量字符串三语化（`values`、`values-en`、`values-ja`）。
- 界面文案全部走资源，不再写死中文；关于页版本号读自包信息。
- 圆屏适配补强：表冠旋转滚动、圆屏/方块可手动纠正（自动识别读 `WindowInsets.isRound()`）。

**0.2.0**

- 修闪退：`UikitProgressBar` 只有 `Context` 构造函数，放在 XML 里 inflate 会抛 `InflateException` 直接崩；改成代码创建。界面构建另外包了一层兜底，异常时显示错误原文而不是闪退。
- 移植跨语种音素器 `ZhJa`（中文 → 片假名），设置里可关。
- 应用名改为 `VOICEVOX WEAR`，图标换成 VOICEVOX 官方绿色底板 + 白色 V。

**0.1.1**

- 内置 `0.vvm` 的 4 个角色 10 个说话 style 全部展示（0.17.1 的 style 类型是 `streaming_talk`，旧的 `== TALK` 过滤会把列表清空）。

## 第三方组件

- [VOICEVOX CORE](https://github.com/VOICEVOX/voicevox_core)（LGPL-3.0）与 [voicevox_onnxruntime](https://github.com/VOICEVOX/onnxruntime-builder)：推理引擎。
- [Open JTalk](https://github.com/r9y9/open_jtalk) 词典：日语文本分析。
- [voicevox_vvm](https://github.com/VOICEVOX/voicevox_vvm)：音源，各自的利用规约见 `assets/licenses/`（首次构建后生成）。
- 音源角色版权归各权利人，商用前请自行确认规约。
