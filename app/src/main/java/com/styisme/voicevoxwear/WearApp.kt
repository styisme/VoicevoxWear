package com.styisme.voicevoxwear

import android.app.Application
import org.uikit.UikitConfig

class WearApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // uikit 的全局配置：主题模式、动态取色的偏好在 SharePrefs 里
        UikitConfig.init("voicevoxwear")
    }
}
