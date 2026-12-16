package com.styisme.voicevoxwear

import android.app.Application
import com.styisme.voicevoxwear.zh.ZhJa
import org.uikit.UikitConfig

class WearApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // uikit 的全局配置：主题模式、动态取色的偏好在 SharePrefs 里
        UikitConfig.init("voicevoxwear")
        // 跨语种音素器要读 assets 里的词表，先挂上 Application 上下文
        ZhJa.attach(this)
    }
}
