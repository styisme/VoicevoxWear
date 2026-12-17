# 架构

**简体中文**

> 英文速览见 [README.en.md](../README.en.md)；本文件只维护中文版。

本文说明 VOICEVOX WEAR 的整体结构：分了哪些层、依赖朝哪个方向走、一次「说话」在进程里经过哪些线程、失败时退到哪里。
它描述的是**当前代码**（0.5.0），不是设想；每条结论都能在源码里对上。

- 为什么没有 32 位：见 [32bit.md](32bit.md)
- 模块级接口签名：见 [API.md](API.md)
- 关键取舍的理由：见 [DECISIONS.md](DECISIONS.md)
- 开发环境与验证边界：见 [DEVELOPMENT-CONSTRAINTS.md](DEVELOPMENT-CONSTRAINTS.md)

---

## 一、设计目标

一句话：**在手表上把一段文字变成声音，全程不联网，并且这个应用同时是系统的 TTS 引擎。**

由此推出四条硬边界，后面所有结构都是这四条的结果：

| 边界 | 含义 | 结构后果 |
| --- | --- | --- |
| 只说话 | 不做 `s0.vvm` 歌声库、不做乐谱/音高编辑、不做多轨 | 没有乐谱模型、没有混音器，`Engine` 只暴露 `synthesize` |
| 完全离线 | 词典、音源、ONNX Runtime 全在 APK 里 | 大二进制走「解包 + marker」而不是每次读 assets |
| 手表形态 | 圆屏、1.5 英寸、CPU 弱、内存紧、电池小 | 单合成器实例、串行推理、8 MB 缓存上限、省电档 |
| 系统引擎身份 | 其它 App 和通知朗读都要能走它 | TTS 服务与界面**共用同一个 `Engine`**，不另建推理链路 |

---

## 二、模块与依赖方向

工程只有两个 Gradle 模块：

```
:app        全部业务代码（Kotlin）、资源、CI 配置
:uikit      vendored 的手表 UI 库（44 个 Java 类 + 45 个 vector 图标，来自 styisme/wear-uikit）
```

`:app` 内部按职责分包，依赖只能从上往下：

```
        ┌──────────────────────────────────────────────────────────┐
        │  ui/            Main / Settings / Voices / Phrases / Dict │  ← 交互层
        │  tts/           VoicevoxTtsService / TtsCompat / CheckData│  ← 系统集成层
        │  alarm/         Scheduler / Receiver / SpeakAlarmService  │
        └───────────────┬──────────────────────────────────────────┘
                        │  只调下面这三层，彼此之间不互相调
        ┌───────────────┴───────────┬──────────────┬───────────────┐
        │  engine/                  │  audio/      │  net/         │
        │  Engine  Installer        │  Wav Player  │  VoicebankRepo│
        │  Prefs   UserDictStore    │  Exporter    │               │
        └───────────────┬───────────┴──────────────┴───────────────┘
                        │
        ┌───────────────┴──────────────────────────────────────────┐
        │  zh/ZhJa          中文 → 片假名的音素器（读 assets/zh）    │
        │  voicevoxcore-android-0.17.1.aar（JNI: core + ORT）        │
        │  assets/{dict, models, zh, licenses}（运行期解包到 files） │
        └──────────────────────────────────────────────────────────┘
```

三条纪律：

1. **`engine` 不认识 UI**。`Engine.ensure(context) { 文本, 百分比 }` 只回调进度，谁显示、怎么显示由调用方决定；所以 TTS 服务可以无界面预热，闹钟服务可以静默合成。
2. **`audio` 不认识引擎**。`Player.play(wav)` 只吃 WAV 字节，`Exporter.save(...)` 只吃 WAV 字节；它们不知道声音是谁合成的。
3. **跨语种只有一处入口**。`ZhJa.engine(text)` 挂在 `Engine.synthesize()` 里面，界面、TTS、闹钟三条路都自动生效，不存在「某个入口忘了转」的可能。

### 与手机版（VoicevoxAndroid）的对应关系

手表版不是手机版的裁剪分支，而是同一套思路在另一套约束下的重写。概念映射：

| 手机版 | 手表版 | 变化原因 |
| --- | --- | --- |
| `VoicevoxRuntime` + `VoicevoxEngine`（两个类，分层管实例与调用） | `Engine`（一个 object） | 手表只有一个合成器、一份模型目录，拆两层没有收益 |
| `AssetInstaller`（多资产、多版本目录） | `Installer`（dict + 内置 vvm，一个 marker） | 资产固定就两份 |
| `VoicebankStore` / `VoicebankSource` / `VoicebankImporter` / `VoicebankNaming`（4 个类） | `net/VoicebankRepo`（1 个 object） | 不做命名规则、不做来源优先级；只有「release 列表 + 本地文件导入」两种来源 |
| `UserDict` + `UserDictActivity` | `UserDictStore`（存储 + 校验）+ `DictionaryActivity`（两步输入） | 手表屏幕放不下批量编辑，只能一条条加 |
| `ZhJa` + `ZhTone`（跨语种 + 声调） | `ZhJa`（去掉声调、去掉唱歌相关） | 只做说话，声调在音段近似里本就丢失 |
| `TtsService` + `TtsCompat` + `TtsPrefs` + `TtsSettingsActivity` | `VoicevoxTtsService` + `TtsCompat` + `TtsCheckDataActivity` | 手表不需要独立的 TTS 设置页，合并进主设置 |
| `RenderCache`（按项目/段落缓存） | `Engine` 内置 8 MB `LruCache` | 只有单句朗读，key 就是「参数 + 文本」 |
| `SentenceSplitter` / `LyricSplit` | `VoicevoxTtsService.splitForEngine`（私有） | 只有 TTS 需要切句，界面不切 |
| `WavMux` / `Mp3Writer` / `Mp3Writer`(jump3r) | `Wav.parse` + `Exporter`（只出 WAV） | 手表不做导出 MP3，省掉 LGPL 组件 |
| `CrashLog` / `LogStore` / `UpdateService` | 无 | 不做应用内日志中心与自更新（见 §8 技术债） |

---

## 三、进程与线程模型

单进程。没有 `android:process`，因为共享一个合成器是核心需求（重建一次要几秒并吃掉上百 MB）。

| 执行体 | 谁在跑 | 干什么 | 注意 |
| --- | --- | --- | --- |
| 主线程 | Activity / Service 回调 | 建界面、点按、进度回调 | **不做推理**，所有合成都在后台 |
| 一次性 `Thread` | `warmUp` / `speak` / `exportAudio` / 下载 / 导入 | 短任务，跑完即死 | 结果一律 `ui.post { }` 回主线程 |
| `worker`（单线程 `Executor`） | `VoicevoxTtsService` | 串行处理 TTS 合成请求 | 单线程本身就是「TTS 队列」：后到的请求排队，不会两条音频交错 |
| 播放线程 | `Player` 内部 | `AudioTrack.write` 流式写 PCM | 退出前等缓冲区尾巴放完（`tailMs = 缓冲时长 + 120ms`），否则最后一个音节被切 |
| 前台服务线程 | `SpeakAlarmService` | 闹钟到点后的合成 + 播放 | `startForeground` 先做，再起线程，保证 5 秒内不 ANR |
| `synchronized(lock)` | 所有合成路径 | 保护唯一的 `Synthesizer` | 见下 |

### 唯一锁的作用域

`Engine.lock` 只包住「真正碰 `Synthesizer` 的那一段」：

```
synthesize()
  ├─ ZhJa.engine(text)          ← 锁外（读词表、读偏好）
  ├─ cache.get(key)             ← 锁外，命中直接返回（大多数重复朗读走这里）
  └─ synchronized(lock)
        ├─ cache.get(key)       ← 双检：等锁期间别人可能已算好
        ├─ createAudioQuery → synthesis.perform()
        └─ cache.put / lastWav
```

为什么这样做：手表 CPU 只有两三个核，core 内部已经用了 1–2 线程；再让界面和 TTS 并发进 core 只会互相抢，且 `AudioQuery` 与模型状态不是线程安全的。串行的代价（排队几十毫秒到一两秒）远小于崩溃的代价。

---

## 四、冷启动时序

首次安装和之后每次启动走同一条路，区别只在 `Installer` 的第 2 步会不会真的拷文件。

```
WearApp.onCreate
 ├─ UikitConfig.init("voicevoxwear")      主题/动态色/形状偏好落到 SharedPreferences
 └─ ZhJa.attach(applicationContext)       跨语种词表要读 assets，先挂上下文

MainActivity.onCreate
 ├─ attachBaseContext → Locales.wrap      按用户选的语言换 Configuration
 ├─ window 底色                           手动深色时系统不会切 values-night，这里补
 ├─ try { buildUi() } catch { 显示错误原文 }   ← 闪退兜底，见 DECISIONS/ADR-0003
 │    ├─ setContentView(R.layout.activity_main)
 │    ├─ UikitUi.setupWheelScroll / applyRoundPadding / applyEntryAnimation
 │    ├─ WearHardwareUtils.bindRotaryEncoder(scroll)
 │    ├─ wheel.addView(UikitProgressBar(this))   ← 必须代码加，不能进 XML
 │    ├─ buildPhrases()                          ← 首屏常用短语胶囊
 │    ├─ tintPill(4 个次要按钮)                   ← 主次视觉
 │    ├─ handleTextIntent(intent)                ← 分享/选中文字进来即念
 │    └─ warmUp()                                ← 后台线程
 │
 └─ Thread: Engine.ensure(this, onProgress)
      ├─(1) Installer.ensureInstalled         marker 命中则秒过；否则拷 dict（约 103 MB）+ 0.vvm（59 MB）
      ├─(2) loadOnnxruntime                   nativeLibraryDir 绝对路径 dlopen，失败退回 soname
      ├─(3) OpenJtalk(dictDir) + useUserDict  用户词典在这里挂上
      ├─(4) Synthesizer.builder(线程数, CPU)   省电档 1 线程，否则核数/2 且限 1..2
      └─(5) 逐个 loadVoiceModel + refreshStyles 解析每个 .vvm 的 meta，剔掉唱歌类 style
```

进度百分比是给用户看的**心理进度**，不是等分：解包 0→60，音源 60→70，ORT 74，词典 80，合成器 84，装载音源 86→98，就绪 100。

要点：

- `Installer` 用 `bundle.txt` 记 `0.17.1-w1`。**改内置资产必须同时改这个常量**，否则老用户不会重新解包。
- `.vvm` 在 APK 里是 `noCompress` 存的，所以能用 `assets.openFd().length` 比对目标文件长度，长度相等就跳过拷贝——这是「第二次启动很快」的唯一原因。
- 引擎失败不会崩：`lastError` 写进状态栏，按钮仍可点（会再次尝试 `ensure`）。

---

## 五、一次「说话」的数据流

```
                   ┌──────────────────────── 文本来源 ────────────────────────┐
                   │ 输入框 / 历史 / 短语胶囊 / 语音识别结果 / ACTION_SEND       │
                   │ / ACTION_PROCESS_TEXT / 系统 TTS 的 onSynthesizeText        │
                   └───────────────────────────────┬──────────────────────────┘
                                                   ▼
                                        Prefs.lastText / pushHistory
                                                   ▼
   Engine.synthesize(text, styleId, speed, pitch, intonation)
      ├─ ZhJa.engine(text)              有汉字且无假名 → 按普通话音节转片假名；否则原样
      ├─ key = styleId|speed|pitch|intonation|sampleRate|spoken
      ├─ LruCache(8 MB) 命中 → 直接返回
      └─ synchronized → createAudioQuery → 设置
             speedScale / pitchScale / intonationScale / volumeScale=1.0
             outputSamplingRate = 24000（省电 16000）
           → synthesis(query, styleId).perform()  →  WAV 字节（PCM16）
                                                   │
              ┌────────────────────────────────────┼────────────────────────────────┐
              ▼                                    ▼                                ▼
      Player.play(wav)                   TtsService.streamPcm              Exporter.save(wav)
      AudioTrack 流式播放                callback.audioAvailable 分块       MediaStore → Music/VOICEVOX
      播完回调 → 按钮复位                  带 rangeStart 同步字幕进度          （Android 10+，无需权限）
```

三条出口都不改 WAV 内容，所以「说出来的」和「存下来的」永远是同一份字节；`Engine.lastWav` 保存最近一次结果，供长按导出与「保存刚才那句」使用。

### 文本切分

只有系统 TTS 需要切句：`splitForEngine(text, CHUNK_CHARS, MAX_CHUNKS)` 先按 `。！？!?；;\n，,` 断句，超长句子按字符硬切，再把短句合并到阈值内。目的不是「更好听」，而是**让调用方尽快拿到第一段音频**——手表上若等整段合成完，系统往往先判定超时。

界面路径不切：用户点一次就等一次，切了反而要处理多段衔接与打断。

---

## 六、状态机与降级路径

`MainActivity` 的界面只由三个变量决定，没有别的状态源：

| 变量 | 取值 | 界面表现 |
| --- | --- | --- |
| `warming` | true / false | 状态栏「准备中」/ 音色名，进度条可见性 |
| `synthesizing` | true / false | 主按钮显示「…」，点击被忽略 |
| `lastError` | null / 文本 | 状态栏显示 `engine_error` + 原因 |

降级矩阵（每条都在代码里存在，不是设计意图）：

| 失败点 | 行为 | 用户看到 |
| --- | --- | --- |
| 界面构建抛异常（如 uikit 控件与系统版本不兼容） | `showFallback(error)` 用纯 TextView 显示类名 + message | 一屏红字，可截图报障；不闪退 |
| 引擎初始化失败（资产损坏、ORT 加载失败） | `lastError` 记录，`synthesizing=false` | 状态栏错误，按钮可重试 |
| `Prefs.styleId` 指向已删音源 | `ensureStyleAvailable()` 回落到ずんだもん → 任一 style | 无感，自动纠正 |
| 系统 TTS 拿不到任何 style | `callback.error(ERROR_SYNTHESIS)` | 调用方收到合成失败 |
| 跨语种词表读失败 | `dictionary()` 返回 null → 原样返回文本 | 按日语读，不出错 |
| 用户词典某条读音非法 | 写盘前试构造 `UserDictWord` 失败 → 拒绝 | 「添加失败」提示 |
| 音源下载中断 | 先写 `.part`，失败删除；装载失败也删除 | 「下载失败」+ 原列表不变 |
| 本地 `.vvm` 导入失败 | 删掉拷进来的文件 | 「导入失败」 |
| 精确闹钟没授权（Android 12+） | 退回 `setAndAllowWhileIdle` | 到点可能晚几分钟，但一定响 |
| 闹钟服务里合成/播放卡住 | 60 秒看门狗 `stopSelf` | 通知消失，不常驻表盘 |
| 手表没有语音识别器 | `startActivityForResult` 抛异常被捕获 | 「没听清（可能不支持语音输入）」 |
| 导出失败（存储满等） | 捕获异常 | 「保存失败：原因」 |

---

## 七、UI 架构

### uikit 是约束，不是装饰

界面站在 vendored 的 `wear-uikit` 上，它带来四件在圆屏上很值钱的东西：

1. `UikitUi.applyRoundPadding` —— 按屏幕形状给内容加左右留白，圆屏上的文字不会被切角。
2. `UikitUi.setupWheelScroll` —— 滚动时子项缩放 + 透视，1.5 英寸屏幕上「现在选中的是哪个」一眼可见。
3. `WearHardwareUtils.bindRotaryEncoder` —— 表冠滚动。圆屏上手指滑动误触率高，表冠是最可靠的输入。
4. `UikitListItem` 三行结构（标题 + 副标题 + 箭头/开关）—— 设置类页面几乎不用写布局。

代价是两个真实限制，都已写进 [DEVELOPMENT-CONSTRAINTS.md](DEVELOPMENT-CONSTRAINTS.md)：

- 库是按「代码建 UI」设计的，**部分控件没有双参构造函数**，塞进 XML 会在 `setContentView` 阶段抛 `InflateException`。`UikitProgressBar` 就是这类，必须 `wheel.addView(...)`。
- 库不带 AndroidX，因此工程全局 `android.useAndroidX=false`。这直接决定了「Wear Tile 暂时做不了」（见 [DECISIONS.md](DECISIONS.md) ADR-0007）。

### 只有首屏用 XML

| 页面 | 构建方式 | 理由 |
| --- | --- | --- |
| `MainActivity` | `activity_main.xml` + 代码补两个控件 | 首屏元素固定（状态、预览、进度、短语行、5 个按钮），XML 更好读 |
| `SettingsActivity` / `VoicesActivity` / `PhrasesActivity` / `DictionaryActivity` | 纯代码（`ScrollView` + `LinearLayout` + `UikitListItem`） | 行数与内容随状态变化（已装音源、可下载列表、词条数），XML 反而更难维护 |

### 语言与深浅色

```
Locales.wrap(base)  ← Application 与每个 Activity 的 attachBaseContext 都调
   ├─ UikitConfig.getAppLang(): system / zh / en / ja
   ├─ Locale.setDefault + createConfigurationContext
   └─ 资源来自 values(zh) / values-en / values-ja，resourceConfigurations 只保留这三门
BaseActivity.onCreate
   └─ window.setBackgroundDrawable(BG_DARK / BG_LIGHT)   ← 手动深色时补底色
```

为什么 Application 也要 wrap：Service 里拼的通知文案、`Toast` 都走 `getString`，不 wrap 就会在「应用内选英文、系统是中文」时露出中文。为什么窗口底色要手动设：主题的深色只在 `values-night` 里，用户手动强开深色时系统资源不会切。

---

## 八、存储布局

```
filesDir/
├─ voicevox/
│  ├─ open_jtalk_dic/          103 MB，来自 assets/dict（解包一次）
│  ├─ models/0.vvm             59 MB（内置，不可删）
│  ├─ models/<其它>.vvm        联网下载或 SAF 导入，可删
│  └─ bundle.txt               "0.17.1-w1"，资产版本 marker
└─ user_dict.json              用户词典（surface/pronunciation/accent）

SharedPreferences
├─ voicevox_wear               Prefs：styleId/参数/zhToJa/lowPower/phrases/history/lastText
└─ voicevoxwear                uikit：主题模式、动态色、屏幕形状、下巴留白、界面语言

MediaStore（外部）
└─ Music/VOICEVOX/*.wav        长按「说话」导出
```

设计取舍：**音源放 `filesDir` 而不是外部存储**——外部存储可能被拔卡/被清理，而音源是引擎启动的硬依赖；`filesDir` 装不下的手表本来也跑不动这个应用。

---

## 九、打包与体积

| 手段 | 位置 | 作用 |
| --- | --- | --- |
| `noCompress += "vvm"` | `app/build.gradle.kts` | 保留真实长度，`openFd().length` 才能做「已解包」判断 |
| `useLegacyPackaging = true` | 同上 | `.so` 落到 `nativeLibraryDir`，core 用 dlopen 绝对路径加载 ORT |
| `splits.abi`（`-Pwear.abis`） | 同上 | 一个 ABI 一个包，不背别人的 `.so` |
| R8 + `shrinkResources` | 同上 | 剔除未用的 uikit 图标与 core 绑定方法 |
| `resourceConfigurations = [zh, zh-rTW, ja, en, ko]` | 同上 | 去掉 uikit 自带的其它语种资源 |
| 一份内置音源 | `tools/fetch-assets.sh`（`VVM_FILES`） | `0.vvm` 里 4 个角色共用同一套权重，删不掉 |
| 单一合成器 + 单份词典 | `Engine` / `Installer` | 运行期内存不翻倍 |

APK 组成（arm64，实测 86 MiB / 90.5 MB）：词典压缩后 ~24 MB、`0.vvm` 59.3 MB（不压缩）、ORT 15.3 MB、core + libc++ 5.4 MB、代码与资源 ~1 MB。

---

## 十、扩展点

### 加一个内置音源

1. `tools/fetch-assets.sh` 的 `VVM_FILES` 加文件名（会一并拉 `TERMS.txt`）。
2. `Installer.builtinModelNames()` 加同名条目（决定界面上是否「内置不可删」）。
3. `Installer.BUNDLE_VERSION` 改一个值（老用户才会重新解包）。
4. 体积会跟着涨，先确认这是你要的。

### 加一门界面语言

1. `app/src/main/res/values-<lang>/strings.xml`（**英文撇号写 `\'`**）。
2. `Locales` 加常量与 `localeOf` 分支；`SettingsActivity` 的 `REQ_LANG` 加选项。
3. `resourceConfigurations` 追加该语言，否则 R8 会把资源裁掉。
4. 若要系统 TTS 也报这门语言，改 `VoicevoxTtsService.LANGUAGES`。

### 加一个合成参数

`Prefs` 加字段 → `Engine.synthesize` 签名与缓存 key 同步加 → `SettingsActivity` 加滑条（注意缓存 key 忘了加会导致「改了参数没变化」的鬼故事）。

### 做 Wear Tile

需要 `androidx.wear.tiles`，前提是迁移到 `android.useAndroidX=true`。这不是加一行依赖的事：要验证 vendored uikit 与 AndroidX 的资源合并不冲突，且国内手表多为魔改 Wear，Tile 面板未必存在。当前结论与复现路径见 ADR-0007。

---

## 十一、已知技术债

按「会不会咬人」排序：

1. **没有自动化测试，也跑不了模拟器**（无 KVM）。所有结论来自编译 + APK 结构校验 + 用户真机反馈，回归风险靠「改动面小」控制。
2. **没有崩溃日志落盘**。闪退只能靠 `showFallback` 显示在界面上；`adb logcat` 之外没有第二次机会。
3. **多线程仍是裸 `Thread`**。`speak` / `export` / 下载各起一个，没有统一调度；如果将来加并发合成，需要先引入一个串行队列，否则会和 `Engine.lock` 打架。
4. **`Engine` 是进程级单例，且不可重置**。删音源、换采样率、改线程数都要重启应用才彻底生效（用户词典是唯一支持热挂载的）。
5. **`VoicesActivity` 的远程列表依赖 GitHub API**。无网或限流时只显示已装部分；这是刻意的（不做自有服务器），但对国内网络不友好。
6. **字符串与语言的手工同步**。三份 `strings.xml` 靠人肉对齐，没有自检脚本；漏 key 会在运行时回落成 `values` 的中文（不会崩，但会露出中文）。
