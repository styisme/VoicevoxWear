# 开发环境约束与验证边界

**简体中文** · [繁體中文](DEVELOPMENT-CONSTRAINTS.zh-TW.md) · [English](DEVELOPMENT-CONSTRAINTS.en.md) · [日本語](DEVELOPMENT-CONSTRAINTS.ja.md) · [한국어](DEVELOPMENT-CONSTRAINTS.ko.md)

> 结构参考 [styisme/ai-development-guidelines](https://github.com/styisme/ai-development-guidelines) 的约束模板（CC BY 4.0），
> 勾选项按**本仓库实际情况**填写。目的是让接手的人一眼看出：哪些结论有实测支撑，哪些只是编译通过。

---

## 一、环境

- [x] JDK 17 + Android SDK 34（platform-34 / build-tools 34.0.0 / platform-tools），可离线编译
- [x] Gradle 8.7 + AGP 8.5.2 + Kotlin 1.9.24，`gradle-wrapper` 入库
- [ ] **无 KVM，跑不了 Android 模拟器**（2 核 / 3 GB 的云构建机）
- [ ] 没有真表可供开发期调试，只靠使用者装包反馈
- [ ] Android Lint 未接入（`lint.abortOnError = false`）
- [ ] 无单元测试（`app/src/test` 为空）；纯函数（`ZhJa.stripTones`、`Wav.parse`、`TtsCompat`）适合补，但尚未补
- [x] CI：`.github/workflows/android.yml` 补 SDK 34 → 拉资产 → `assembleRelease` → **校验 APK 结构**（`aapt2 dump badging` + 断言 `0.vvm` 以 `Stored` 打包）→ 上传产物

### 本机踩过的环境坑（复现就会用到）

| 现象 | 原因 | 做法 |
| --- | --- | --- |
| Gradle 拉依赖报 `SunCertPathBuilderException` | 出网被中间网关拦截，JDK cacerts 里没有它的自签 CA | 导出该 CA 后 `keytool -importcert` 到自定义 trustStore，用 `JAVA_TOOL_OPTIONS=-Djavax.net.ssl.trustStore=...` 跑 |
| `sdkmanager` 拉不到 manifest | 环境里 `HTTP_PROXY` 是空串，`MalformedURLException` | 手动下 `platform-34-ext7_r03.zip` / `build-tools_r34-linux.zip` / `platform-tools_r37.0.4-linux.zip` 解压；build-tools 目录要手动改名成 `34.0.0` |
| `platform-34_r03.zip` 404 | 该文件名不存在 | 用 `platform-34-ext7_r03.zip` |
| GitHub Actions 在 `setup-android` 步失败：`Failed to find package 'tools'` | 该 action 内部执行 `sdkmanager tools`，新版 cmdline-tools 已移除这个包 | 不用该 action，改为手动「缺哪个包补哪个」（见 workflow 的 *Ensure Android SDK 34*） |

---

## 二、验证手段（按能证明什么排序）

| 手段 | 能证明 | 不能证明 |
| --- | --- | --- |
| `gradle :app:assembleRelease` | 代码能编、资源能过 AAPT2、R8 不报缺失类 | 运行期行为 |
| `aapt2 dump badging` | 包名、versionCode/Name、minSdk、权限清单 | 组件是否真的被系统调用 |
| `unzip -l` | 资产/`.so` 是否进包、`0.vvm` 是否为 store（不压缩） | 解包逻辑是否正确 |
| `strings classes.dex \| grep <类名>` | 新类没被 R8 裁掉（Activity/Service/Receiver 由 manifest 保活） | 类里的逻辑对不对 |
| 使用者真机安装 + 反馈 | 启动、出声、闪退与否 | 边界情况 |

**明确不做的**：不再声称「已测试通过」。本仓库没有自动化测试，任何「验证」都指上面某一项。

---

## 三、硬约束（改代码前先看这一节）

### 构建

- [x] `android.useAndroidX=false` —— vendored uikit 的前提。加任何 AndroidX 依赖前先看 [DECISIONS.md](DECISIONS.md) ADR-0007
- [x] `minSdk 26` / `targetSdk 34` / `compileSdk 34` —— Wear OS 3 的底线；用到 API 26+ 的类不必加版本判断（除 `Build.VERSION.SDK_INT >= 29` 的 MediaStore 分支）
- [x] `androidResources.noCompress += "vvm"` —— 去掉它会让 `Installer` 的「已解包」判断失效，每次冷启动重拷 59 MB
- [x] `packaging.jniLibs.useLegacyPackaging = true` —— `.so` 必须落到 `nativeLibraryDir`，core 用绝对路径 dlopen ORT
- [x] `splits.abi` 由 `-Pwear.abis` 控制，默认 `arm64-v8a`
- [x] `applicationId = com.styisme.voicevoxwear` **不可改** —— 改了等于换一个应用，系统 TTS 引擎身份、已装设置、已下载音源全部丢失
- [x] 版本号：语义化，`versionCode = 主*10000 + 次*100 + 修订`（0.4.0 → 400）

### 代码

- [x] `Engine` 是进程级单例，**不要**再 new 第二个 `Synthesizer`
- [x] 任何 `synthesize` / `ensure` / `loadModel` / `removeModel` 都必须在后台线程调用
- [x] 缓存 key 必须覆盖全部影响输出的参数（现在 6 段），加参数要同步改 key
- [x] 筛 style 用黑名单（剔 `SING`/`SINGING_TEACHER`/`FRAME_DECODE`），**不要**写 `== TALK`，见 ADR-0002a
- [x] uikit 里只有单参构造的控件（如 `UikitProgressBar`）必须代码创建，不能进 XML
- [x] `MainActivity` 的 `buildUi()` 必须留在 `try/catch` 里，异常走 `showFallback`
- [x] 界面构建失败、引擎失败、音色失效都各有回落路径；新增入口要接进同一套状态机

### 资源

- [x] `values` 是简体中文（默认），另有 `values-en`、`values-ja`；三份 `strings.xml` 要同步加 key
- [x] **英文文案里的撇号必须写 `\'`**，否则 AAPT 报 `Invalid unicode escape sequence`
- [x] `resourceConfigurations = [zh, zh-rTW, ja, en, ko]`，加语言要同步改，否则资源被 R8 裁掉
- [x] 深色底色只在 `values-night`；用户手动强开深色时不会切资源，靠 `BaseActivity` 补窗口底色

### 资产

- [x] `assets/{dict, models, zh}`、`jniLibs/`、`libs/*.aar` **不入库**，由 `tools/fetch-assets.sh` 还原
- [x] 换内置音源/词典要改 `Installer.BUNDLE_VERSION`，否则老用户不会重新解包
- [x] 内置音源只放 `0.vvm`；`s*.vvm` 是歌声库，永远不进包（ADR-0005）

---

## 四、责任边界

- 仓库里的结论分三类，写作时不要混：
  1. **实测**：带具体数字或命令输出（如「APK 86 MiB」「`unzip -l` 里 `0.vvm` 是 store」）。
  2. **静态推导**：读源码/反编译得出（如「`StyleType` 有 5 个取值」）。
  3. **未验证**：明确写「未在真表上验证」。
- 音源相关的合规问题（角色使用限制）不是代码问题，见 [THIRD-PARTY-NOTICES.md](../THIRD-PARTY-NOTICES.md)。
- 发布说明里不写「已测试」「稳定」，只写改了什么、怎么验的。
