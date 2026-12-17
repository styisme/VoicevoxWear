plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

/**
 * 要打进包里的 ABI。默认只出 arm64；需要 32 位时：
 *   ./gradlew assembleRelease -Pwear.abis=arm64-v8a,armeabi-v7a
 * 前提是 app/src/main/jniLibs/armeabi-v7a/libvoicevox_onnxruntime.so 存在
 * （官方没有这个文件，原因见 docs/32bit.md）。
 */
val wearAbis: List<String> = (findProperty("wear.abis") as String? ?: "arm64-v8a")
    .split(",").map { it.trim() }.filter { it.isNotEmpty() }

android {
    namespace = "com.styisme.voicevoxwear"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.styisme.voicevoxwear"
        minSdk = 26
        targetSdk = 34
        versionCode = 500
        versionName = "0.5.0"
        // 只保留五种界面语言（简中 / 繁中 / 英 / 日 / 韩），省掉库里其它语种的资源
        resourceConfigurations += listOf("zh", "zh-rTW", "ja", "en", "ko")
    }

    // 每个 ABI 一个包：arm64 与（可选的）armeabi-v7a 各自只带自己的 .so
    splits {
        abi {
            isEnable = true
            reset()
            include(*wearAbis.toTypedArray())
            isUniversalApk = false
        }
    }

    signingConfigs {
        create("release") {
            val path = System.getenv("NAS_KEYSTORE_PATH")
            if (path != null) {
                storeFile = file(path)
                storePassword = System.getenv("NAS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NAS_KEY_ALIAS")
                keyPassword = System.getenv("NAS_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // 有 keystore 就用正式签名，没有就退回 debug 签名，保证本地也能出包
            signingConfig = if (System.getenv("NAS_KEYSTORE_PATH") != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    // .vvm 不压缩：AssetInstaller 靠「条目长度 == 目标文件长度」判断上次是否已经解好，
    // 压缩后拿不到真实长度，每次冷启动都会重新拷贝 59MB。
    androidResources {
        noCompress += listOf("vvm")
    }

    // .so 必须解压到 nativeLibraryDir：voicevox_core 用 dlopen 绝对路径加载 onnxruntime
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf(
                "META-INF/*.kotlin_module",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
            )
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(project(":uikit"))
    // VOICEVOX CORE 的 Java 绑定（含 arm64-v8a / x86_64 的 libvoicevox_core_java_api.so）
    implementation(files("libs/voicevoxcore-android-0.17.1.aar"))
    // core 的 Java 绑定用 Gson 反序列化 metas/AudioQuery；AAR 不带传递依赖，必须显式声明
    implementation("com.google.code.gson:gson:2.10.1")
}
