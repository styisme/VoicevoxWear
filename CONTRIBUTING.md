# 参与开发

**简体中文** · [繁體中文](CONTRIBUTING.zh-TW.md) · [English](CONTRIBUTING.en.md) · [日本語](CONTRIBUTING.ja.md) · [한국어](CONTRIBUTING.ko.md)

单人维护的小仓库，但流程写清楚，别人（或未来的自己）接手时不用重新猜。

## 环境

```bash
# JDK 17 + Android SDK 34（platform-34 / build-tools 34.0.0）
tools/fetch-assets.sh            # 词典 + 0.vvm + onnxruntime + core AAR（不进 git）
./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-arm64-v8a-release.apk
```

环境坑（TLS 拦截、`sdkmanager` 失败、无模拟器）与验证手段见
[docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md)。**改代码前请先读第三节「硬约束」**——
其中每一条都对应一次真实事故（列表清空、启动闪退、每次冷启动重拷 59 MB）。

## 改动流程

1. 单分支 `main`，直接提交。提交信息用中文，一句话说明改了什么、为什么。
2. 改完必须能 `assembleRelease` 通过，并按 [验证矩阵](docs/DEVELOPMENT-CONSTRAINTS.md)自查。
3. 版本号按语义化：
   - 修 bug → 升 PATCH（0.4.1）
   - 加功能 / 改文档结构 → 升 MINOR（0.5.0）
   - 破坏兼容（改 `applicationId`、改设置存储格式）→ 才升 MAJOR
   - `versionCode = 主*10000 + 次*100 + 修订`
4. 打 tag（`v0.4.0`）→ GitHub Release 上传 APK → 更新 [CHANGELOG.md](CHANGELOG.md)。
5. 文档与代码同步改：改了模块接口更新 [docs/API.md](docs/API.md)，改了结构更新 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)，
   推翻旧取舍**新开**一条 ADR 并在旧条目写「被 ADR-xxxx 取代」。

## 不要做的事

- 不要改 `applicationId`（等于换应用，系统 TTS 引擎身份与用户数据全丢）
- 不要引入 AndroidX 或协程，先看 [ADR-0007 / ADR-0009](docs/DECISIONS.md)
- 不要改 `uikit/`（vendored 上游副本，改动会在下次同步时冲突）
- 不要把 `assets/`、`jniLibs/`、`libs/*.aar` 提交进 git
- 不要在 XML 里放 uikit 的单参构造控件（会 `InflateException`）
- 不要在 Binder 线程里做合成（系统 TTS 调用方会超时）

## 提交信息

```
0.4.0: 短语/语音输入/分享朗读/导出WAV/延时朗读/用户词典/本地音源导入/省电档/合成缓存
0.2.0: 修启动闪退（UikitProgressBar 移出 XML）+ 跨语种 + 改名换标
```

前缀用版本号，冒号后写范围；修 bug 的提交先写「修 xxx」，再写附加内容。

## 许可

提交即同意以 MIT 合并（见 [LICENSE](LICENSE)）。涉及音源、词典、ONNX Runtime 的改动请先读
[LICENSE-SCOPE.md](LICENSE-SCOPE.md)——代码是 MIT，音源不是。
