# 更新日志

**简体中文** · [繁體中文](CHANGELOG.zh-TW.md) · [English](CHANGELOG.en.md) · [日本語](CHANGELOG.ja.md) · [한국어](CHANGELOG.ko.md)

版本号规则：语义化版本，`versionCode = 主*10000 + 次*100 + 修订`（0.4.0 → 400）。
每个 tag 对应一个 GitHub Release，产物为 `VOICEVOX-WEAR-<version>-arm64-v8a.apk`。

---

## 0.5.0 — 2026-12-17

界面语言补齐到五种，和文档、Wiki 对齐。

**新增**

- 界面语言加入 **繁體中文** 与 **한국어**：设置 → 语言 共六项（跟随系统 / 简体中文 / 繁體中文 / English / 日本語 / 한국어）
- 新增 `values-zh-rTW`、`values-ko`：104 个 key 五语齐平，没有回落到英文的条目
- `Locales` 增加 `TW`（`Locale.TRADITIONAL_CHINESE`）与 `KO`（`Locale.KOREAN`）；Application 与 Activity 走同一套 `wrap()`，前台服务的通知文案同步切换
- `resourceConfigurations` 扩到 `[zh, zh-rTW, ja, en, ko]`，uikit 自带的其它语种资源仍被裁掉

**说明**

- 繁体由 OpenCC（`s2twp`）从简体机械转换，术语与 Wiki 一致（設定 / 音源 / 說話）
- 韩语为人工翻译；ずんだもん、VOICEVOX 等专名保留原文
- 系统语言设为 `zh-TW` 或 `ko` 的机器，安装后默认就是对应语言
- 包体 86.4 MiB（+10 KB），`0.vvm` 仍以 `Stored` 打包

**已知限制**

- 切换语言仍靠重建 Activity
- 系统 TTS 的对外语言上报未改，仍是 ja / zh / en——音源只有日语模型，把韩语报给系统会让别的 App 派来读不了的内容

## 0.4.0 — 2026-12-17

除「继续压体积」外，把上一版列出的功能全部落地。

**新增**

- 常用短语胶囊：首屏四颗，点按即念；长按进编辑页，最多 6 条（`PhrasesActivity`）
- 语音输入：`RecognizerIntent` 调系统识别器，识别结果直接合成（手表无识别器时提示不可用，不崩）
- 分享朗读：`ACTION_SEND` / `ACTION_PROCESS_TEXT` 进入即念，不用再点一次
- 导出 WAV：长按「说话」把这次合成写入 `Music/VOICEVOX/`（Android 10+ 走 MediaStore，无存储权限）
- 延时朗读：10 / 30 / 60 分钟后朗读当前文本；`AlarmManager` + 前台服务，无精确闹钟权限时自动降级
- 用户词典：给专有名词钉死片假名读音，写盘前先用 core 校验，改完热挂载（`Engine.applyUserDict`）
- 本地音源导入：SAF 选 `.vvm`，拷入音源目录并热装载
- 省电档：单线程推理 + 16 kHz 输出（下次启动生效）
- 合成缓存：8 MB `LruCache`，key 覆盖 styleId/速度/音调/抑扬/采样率/转换后文本

**结构变化**

- 新增包：`alarm/`（Scheduler / Receiver / SpeakAlarmService）
- 新增类：`ui/PhrasesActivity`、`ui/DictionaryActivity`、`audio/Exporter`、`engine/UserDictStore`
- `Engine` 接管缓存、采样率、线程数、用户词典、`lastWav`

**权限**

- 新增 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK`、`POST_NOTIFICATIONS`、`SCHEDULE_EXACT_ALARM`
- 不申请 `RECORD_AUDIO`：语音输入由识别器应用录音

**体积**：86 MiB / 90.5 MB（与 0.3.0 持平）

**已知未做**：Wear Tile（需 AndroidX 迁移，见 [docs/DECISIONS.md](docs/DECISIONS.md) ADR-0007）；继续压体积（用户明确排除）

---

## 0.3.0 — 2026-12-16

**新增**

- 圆屏优化：按屏幕形状给内容加左右留白，圆屏不被切角
- 自动取色：Android 12+ 跟随壁纸；开关可控
- 深色模式三档：跟随系统 / 浅色 / 深色；手动深色时补窗口底色
- 多语言：跟随系统 / 简体中文 / English / 日本語，切换后整应用重建
- 屏幕形状：自动 / 圆形 / 方形；下巴留白开关
- 表冠滚动：三个页面都接 `bindRotaryEncoder`

**结构变化**

- 新增 `ui/BaseActivity`（`attachBaseContext` 换 Locale + 窗口底色）与 `Locales`
- `WearApp.attachBaseContext` 同步 wrap，保证 Service 通知文案跟随语言
- 全部文案资源化：`values`(zh) / `values-en` / `values-ja` 各 100 条

**体积**：86 MiB / 90.5 MB

---

## 0.2.0 — 2026-12-16

**修**

- **启动闪退**：`UikitProgressBar` 只有单参构造，放进 XML 使 `setContentView` 抛 `InflateException`。改为代码 `wheel.addView(...)`，并给 `buildUi()` 包 `try/catch` + `showFallback`

**新增**

- 跨语种：移植手机版 `ZhJa`（cn2kana 音节表 + pypinyin 单字 2.7 万 + 词组 3.6 万），挂在 `Engine.synthesize` 入口，界面与系统 TTS 共用
- 应用更名 `VOICEVOX WEAR`；图标改为 VOICEVOX 官方绿底白色 V（`ic_launcher_v.png` 432×432 + 五档 mipmap + adaptive icon）

**体积**：86 MiB / 90.5 MB

---

## 0.1.1 — 2026-12-16

**修**

- style 列表为空：0.17.1 的 style 类型是 `STREAMING_TALK` 而非 `TALK`，原来的 `== TALK` 过滤清空了列表。改为黑名单剔除 `SING` / `SINGING_TEACHER` / `FRAME_DECODE`

**变更**

- 内置 `0.vvm` 的 10 个说话 style 全部列出（4 角色），按角色分组、组内按 styleId 升序
- 删除「显示内置其它角色」开关

**体积**：86 MiB

---

## 0.1.0 — 2026-12-16

首个版本。

- 文字 → 语音本地推理（VOICEVOX CORE 0.17.1 + voicevox_onnxruntime 1.17.3）
- 界面基于 vendored `wear-uikit`，圆屏留白 + 滚轮缩放 + 表冠滚动
- 内置 `0.vvm` 与 Open JTalk 词典，首次启动解包到 `filesDir`
- 语速 / 音调 / 抑扬三参数
- 音源联网下载（读 `VOICEVOX/voicevox_vvm` release，过滤 `s*.vvm`）
- 系统 TTS 引擎身份，上报 ja / zh / en
- 最近 12 条历史

**体积**：86 MiB，arm64-v8a
