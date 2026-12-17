# 为什么没有 armeabi-v7a

**简体中文** · 相关：[架构](ARCHITECTURE.md) · [决策 ADR-0001](DECISIONS.md) · [读我](../README.md)

结论先说：**用 0.17.1 这一代音源，在公开渠道上做不出 armv7（32 位 ARM）的本地推理。** 这不是 Gradle 配置、不是 `abiFilters`、也不是没找对下载地址，而是三处上游事实叠在一起。

## 1. core 的 JNI 只有两套 .so

`voicevoxcore-android-0.17.1.aar` 解开后：

```
jni/arm64-v8a/libvoicevox_core_java_api.so   3.6 MB
jni/arm64-v8a/libc++_shared.so               1.8 MB
jni/x86_64/libvoicevox_core_java_api.so      4.1 MB
jni/x86_64/libc++_shared.so                  1.6 MB
```

没有 `jni/armeabi-v7a/`。也就是说，即便 ORT 有了，Kotlin 这一层也没有可以 `System.loadLibrary` 的 32 位 glue。

## 2. 配套的 onnxruntime 也没有 Android armv7

`voicevox_onnxruntime` 的 Android 产物只有 `android-arm64` 和 `android-x64` 两个压缩包（`voicevox_onnxruntime-1.17.3`，此前多个版本同样如此）。builder 仓库里发布的 Linux 侧倒是有 `armhf`，但那是 Linux 的 ABI，不是 Android 的，`dlopen` 不进去。

## 3. 更硬的一条：模型容器需要私有 ORT

0.17.1 的 `.vvm` 里，`models/ras.bin` 这类文件头是随机字节，属于加密/量化后的容器格式；core 侧对应 `session.use_vv_bin` 一类的开关。vv-bin 的读取能力来自 VOICEVOX 自建的 ORT 分支——builder 的 CI 里用 `PRODUCTION_REPOSITORY_URL` 指向私有仓库、用 `VOICEVOX_ONNXRUNTIME_CHECKOUT_REF` 拉源码来产出这些二进制。公开的 microsoft/onnxruntime 里没有对应实现，所以：

- 拿官方公开 ORT 交叉编译出 armv7，也**读不了 0.17.1 的模型**；
- 把 `.vvm` 转成普通 ONNX 也不行，容器本身就解不开。

## 所以现在这样处理

- 只出 `arm64-v8a`（外加给模拟器用的 `x86_64`），一个 ABI 一个包。
- `tools/fetch-assets.sh` 遇到 `armeabi-v7a` 会显式跳过并打印原因，不静默产出一个跑不起来的包。
- 构建脚本留了开关：`-Pwear.abis=arm64-v8a,armeabi-v7a`，只要你把 `app/src/main/jniLibs/armeabi-v7a/libvoicevox_onnxruntime.so` 放进去就能出 32 位包——但那个文件目前不存在于任何公开渠道。

## 如果你的表确实是 32 位

先确认：

```bash
adb shell getprop ro.product.cpu.abilist
```

- 里面出现 `arm64-v8a`（多数 Wear 4100/5100 都是 64 位内核 + 64 位用户态），直接装 arm64 包就行，不需要 32 位。
- 只有 `armeabi-v7a`（例如 Wear 2100 那一代），离线本地方案走不通，可选：
  1. **局域网客户端**：手机/电脑上跑 VOICEVOX ENGINE，手表只做 TTS 前端（请求 `/audio_query` + `/synthesis` 拿 WAV 播放）。要改的是 `engine/Engine.kt` 一处，其它照旧。
  2. **旧世代公开栈**：core 更早的版本在公开渠道同样没有 armv7，需要自己从源码编 Rust core + 自己解决 ORT，工作量和成功率都不乐观。
  3. **换成 64 位设备**：最省事。
