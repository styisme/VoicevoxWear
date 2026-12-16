plugins {
    id("com.android.library")
}

android {
    namespace = "org.uikit"
    compileSdk = 34

    defaultConfig {
        // 库本身兼容到 API 10，本工程只按手表要（26）来编译
        minSdk = 21
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}
