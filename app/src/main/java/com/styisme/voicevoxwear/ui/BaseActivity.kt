package com.styisme.voicevoxwear.ui

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import org.uikit.UikitConfig
import org.uikit.UikitTheme
import java.util.Locale

/**
 * 所有页面的公共基类，只做两件事：
 *
 * 1. **语言**：`UikitConfig.getAppLang()` 存着用户选的语言（system / zh / zh-TW / ja / en / ko），
 *    在 [attachBaseContext] 里换一个 Configuration 交给 Activity，资源和 `getString`
 *    就都按这门语言走。Application 里同样换一次，Service 里的通知文案才不会跑偏。
 * 2. **深浅色**：主题里只有 `values-night` 那套「跟随系统」的底色，
 *    用户手动强开深色时系统不会切换资源，所以在窗口上补一层底色。
 */
open class BaseActivity : Activity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Locales.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = UikitTheme.isDarkMode(this)
        window.setBackgroundDrawable(ColorDrawable(if (dark) BG_DARK else BG_LIGHT))
    }

    companion object {
        const val BG_LIGHT = 0xFFFBFDF8.toInt()
        const val BG_DARK = 0xFF101410.toInt()
    }
}

/** 语言开关的实现：只认 uikit 配置里那几个值，其它一律当「跟随系统」。 */
object Locales {

    const val SYSTEM = "system"
    const val ZH = "zh"
    const val TW = "zh-TW"
    const val EN = "en"
    const val JA = "ja"
    const val KO = "ko"

    fun wrap(base: Context): Context {
        val locale = localeOf(UikitConfig.getAppLang(base)) ?: return base
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    fun localeOf(lang: String?): Locale? = when (lang) {
        ZH -> Locale.SIMPLIFIED_CHINESE
        TW -> Locale.TRADITIONAL_CHINESE
        JA -> Locale.JAPANESE
        KO -> Locale.KOREAN
        EN -> Locale.US
        else -> null
    }
}
