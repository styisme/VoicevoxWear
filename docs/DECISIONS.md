# 决策记录（ADR）

**简体中文**

每个决定写清四件事：当时的前提、选了什么、付出了什么代价、被否决的替代方案。
这些不是事后包装——0.1.0 → 0.4.0 里每一版都踩过对应的坑，理由都带证据。

编号只增不改；推翻旧决定时新开一条并标注「取代 ADR-xxxx」。

---

## ADR-0001 只发 arm64-v8a

**状态**：已采纳（0.1.0 起）

**前提**：用户最初要求「不要只支持 arm64」，即需要 armeabi-v7a。

三条上游事实叠在一起，使 32 位本地推理在公开渠道不可实现：

1. `voicevoxcore-android-0.17.1.aar` 里只有 `jni/arm64-v8a/` 与 `jni/x86_64/`，没有 v7a 的 JNI glue。
2. `voicevox_onnxruntime` 的 Android 产物只有 `android-arm64` / `android-x64`；builder 里的 `armhf` 是 Linux ABI，Android 上 `dlopen` 不进去。
3. 0.17.1 的 `.vvm` 内 `ras.bin` 是加密/量化容器，只有 VOICEVOX 自建的 ORT 分支能读，第三方无法另起炉灶。

**决定**：只出 arm64-v8a（附带 x86_64 供模拟器/少数设备），`splits.abi` 由 `-Pwear.abis` 控制，留好 32 位的构建开关。安装成功这一事实也证明用户的手表是 64 位。

**代价**：32 位 only 的手表装不上（`INSTALL_FAILED_NO_MATCHING_ABIS`）。

**替代方案**：改用更老的 core 版本换 32 位支持 —— 否决，等于放弃现有音源格式与全部跨语种收益。完整推导见 [32bit.md](32bit.md)。

---

## ADR-0002 内置音源的全部说话 style 都展示

**状态**：已采纳（0.1.1 起）

**前提**：产品诉求是「只保留俊达萌的 style，其他全部联网下载」。

**发现**：`0.vvm` 解包后是 `manifest.json` + `metas.json` + 共享模型 `models/ras.bin`（55 MB）+ 各 style 的 `gfi/pd/pi`。删掉某个角色的 style 条目省不出有意义的体积，因为权重是共享的；而 `0.vvm` 实际包含 **4 个角色 10 个说话 style**。

**决定**：10 条全部列出，按角色分组、组内按 styleId 升序；删掉「显示内置其它角色」开关（既然都展示，开关没意义）。

**代价**：列表比「只要俊达萌」长；音量/听感差异需要用户自己试。

**替代方案**：真删 style 条目 —— 否决，改归档等于自造音源，且违反 TERMS 的「不得修改音源」口径。

### ADR-0002a（同一条决定的 bug 记录）

0.1.0 用 `style.type == StyleType.TALK` 过滤，结果列表是空的：0.17.1 里这批 style 的实际类型是 `STREAMING_TALK`。
`javap` 确认枚举共 5 个：`TALK / SINGING_TEACHER / FRAME_DECODE / SING / STREAMING_TALK`，反序列化按字符串（`talk/singing_teacher/frame_decode/sing/streaming_talk`）。

**现行判定**：只剔除 `SING`、`SINGING_TEACHER`、`FRAME_DECODE`，与手机版 `VoicevoxEngine.kt` 一致。
**教训**：用「白名单等于某值」的写法筛枚举，遇到新取值会静默清空；要用黑名单剔除明确不要的。

---

## ADR-0003 首屏用 XML，其余页面代码建；`UikitProgressBar` 不进 XML

**状态**：已采纳（0.2.0 修）

**前提**：0.1.1 一启动就闪退。根因不是引擎、不是权限，而是 `UikitProgressBar` 只有 `UikitProgressBar(Context)` 一个构造函数（uikit 是按「代码建 UI」设计的），放进 `activity_main.xml` 后 `setContentView` 直接抛 `InflateException`。

**决定**：

1. 首屏保留 XML（元素固定、可读性好），但把 `UikitProgressBar` 改成 `wheel.addView(UikitProgressBar(this))`。
2. 更重要的：`MainActivity.onCreate` 里 `buildUi()` 包一层 `try/catch`，异常时 `showFallback` 用纯 TextView 显示类名 + message。
3. 设置/音源/短语/词典四页全部代码建 UI——行数随状态变化，XML 反而更难维护。

**代价**：闪退从「应用直接消失」变成「一屏错误文字」，用户多了截图报障的机会；但**结构性错误仍在**，只是不再表现为闪退。

**替代方案**：给 uikit 补双参构造函数 —— 否决。vendored 库要保持与上游一致，改它会把「升级 uikit」变成合并冲突的日常。

---

## ADR-0004 跨语种只挂一个入口

**状态**：已采纳（0.2.0 起）

**前提**：中文要按普通话音节读出来（`银行` 读 yinhang，不是 `ぎんこう`），且界面、系统 TTS、闹钟三条路都要生效。

**决定**：`ZhJa.engine(text)` 唯一的调用点在 `Engine.synthesize()` 里，位于缓存 key 计算之前。

**后果**：

- 任何新增入口（分享、选中文字、未来的 Tile）自动获得跨语种，不可能漏。
- 缓存 key 用的是**转换后的文本**，所以同一句话在不同开关下不会互撞。
- 关掉开关时 `engine()` 立刻原样返回，无需重建引擎。

**替代方案**：各入口自己转 —— 否决，这正是容易漏、且漏了很难发现的做法。

---

## ADR-0005 不做唱歌

**状态**：已采纳（贯穿全部版本）

**决定**：不内置 `s0.vvm`，不做乐谱、音高曲线、`createSingFrameAudioQuery` 的任何界面，`VoicebankRepo.list()` 里也过滤掉 `s*.vvm`。

**理由**：手表的输入与屏幕都不支持「画音符」这类操作；唱歌需要 f0 曲线与更长上下文，CPU 与内存代价远超说话。用户也明确说过「不要求唱歌」。

**代价**：core 里唱歌相关的绑定方法仍在 APK 里（Java 侧），R8 会裁掉未引用的部分。

---

## ADR-0006 不做体积压缩（用户决定），不提供本地 HTTP API

**状态**：已采纳（0.4.0）

**背景**：0.4.0 之前列过一轮「还能加什么」，用户要求「除体积再压之外都要」。

**决定**：

1. 不再为体积做取舍（例如把词典改成按需下载、把 `0.vvm` 换更小音源）。当前 86 MiB 视为可接受。
2. 不移植手机版的 `LocalApiServer`。手表上没有客户端会连它，反而多一个需要保护的监听端口与线程。

**代价**：`noCompress` 的 `0.vvm` 让 APK 少了约 30 MB 压缩收益，但换来「第二次启动不重拷 59 MB」——这笔账在手表上是赚的。

**替代方案**：把 `.vvm` 压缩后按需解压 —— 否决，`openFd().length` 的「已解包」判断失效，且解压本身也要时间与双倍空间。

---

## ADR-0007 Wear Tile 暂缓

**状态**：暂缓（0.4.0 评估后决定）

**前提**：用户要求把建议清单「都要」，清单里包含 Wear Tile（表盘旁的快捷磁贴，一点即进）。

**事实**：

- Tile 没有 framework 实现，只能用 `androidx.wear.tiles`。
- 本工程为 vendored uikit 保持 `android.useAndroidX=false`（0.1.0 起）。开 AndroidX 要重新验证 uikit 的资源合并与依赖解析。
- 依赖树会带进 protolayout / protobuf-lite 等，包体约 +2 MB，与「越小越好」相背。
- 国内手表多为魔改 Wear，Tile 面板常常根本不存在，收益不确定。
- 本机无 KVM，跑不了模拟器，Tile 的渲染与点击无法在开发期验证。

**决定**：0.4.0 不做，在 README 与发布说明里如实写明原因，并留出「单独分支尝试、不动 main」的路径。

**若要做**：开分支 → `android.useAndroidX=true` → 加 `androidx.wear.tiles` → 写 `TileService` 与 preview → 至少在一台真表上验证磁贴出现且点击能进 `MainActivity`。

---

## ADR-0008 延时朗读用 AlarmManager + 前台服务

**状态**：已采纳（0.4.0）

**前提**：要能「10/30/60 分钟后把这句话念出来」，手表息屏后进程随时被冻结。

**决定**：`AlarmManager(RTC_WAKEUP)` → 广播 → `SpeakAlarmService`（`foregroundServiceType=mediaPlayback`）在通知保护下合成并播放；精确闹钟无权限时自动退回 `setAndAllowWhileIdle`；服务内 60 秒看门狗。

**代价**：需要 `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` / `POST_NOTIFICATIONS` / `SCHEDULE_EXACT_ALARM` 四项权限；通知栏会短暂出现一条低优先级通知。

**替代方案**：`WorkManager` —— 否决，最小间隔 15 分钟且不保证准时，做「10 分钟后提醒我」不合适；再引 AndroidX 也违反 ADR-0007 的同一约束。

---

## ADR-0009 不引 AndroidX、不引协程

**状态**：已采纳（贯穿）

**决定**：线程用裸 `Thread` 与单线程 `Executor`；异步结果一律 `Handler(Looper.getMainLooper()).post`。

**理由**：

- `android.useAndroidX=false` 是 vendored uikit 的前提，见 ADR-0007。
- 手表进程小，`kotlinx-coroutines` 带来的是几百 KB 与一套新的取消语义；本项目的并发只有「一次合成 + 一次播放」，串行队列已经够。

**代价**：没有结构化并发，任务取消靠手写 `generation` 计数器（TTS 里就是这么做的）；`Engine` 的锁与 UI 线程之间靠纪律而不是类型系统保证。

**替代方案**：引协程 —— 否决，收益小于「少一个依赖、少一类竞态」。

---

## ADR-0010 用户词典读音写盘前先校验

**状态**：已采纳（0.4.0）

**前提**：core 的 `UserDictWord(surface, pronunciation, accent)` 会校验读音格式（必须片假名），非法直接抛异常；而一份坏词典会让**整份** `UserDict` 加载失败。

**决定**：`UserDictStore.add()` 先用 `UserDictWord(...)` 试构造，非法就返回 false，UI 提示「添加失败」；`toCore()` 组装失败返回 null，调用方跳过挂载而不是崩。

**代价**：用户可能不理解「为什么这个词加不进去」；提示文案里写了「读音必须是片假名」。
