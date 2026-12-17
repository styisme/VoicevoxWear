package com.styisme.voicevoxwear.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.styisme.voicevoxwear.R
import com.styisme.voicevoxwear.alarm.AlarmScheduler
import com.styisme.voicevoxwear.engine.Engine
import com.styisme.voicevoxwear.engine.Prefs
import org.uikit.UikitConfig
import org.uikit.UikitFullTextActivity
import org.uikit.UikitListItem
import org.uikit.UikitPickerActivity
import org.uikit.UikitSlider
import org.uikit.UikitTheme
import org.uikit.UikitUi
import org.uikit.WearHardwareUtils
import kotlin.math.roundToInt

/**
 * 设置页：音色、三个合成参数、音源管理、关于。
 * 全部用 uikit 的行（UikitListItem）+ 滑条（UikitSlider）现拼，不写 XML。
 */
class SettingsActivity : BaseActivity() {

    private companion object {
        const val REQ_STYLE = 11
        const val REQ_THEME = 12
        const val REQ_SHAPE = 13
        const val REQ_LANG = 14
        const val REQ_DELAY = 15
    }

    private lateinit var prefs: Prefs
    private lateinit var column: LinearLayout

    private var styles: List<Engine.Style> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(14))
        }
        scroll.addView(column)
        setContentView(scroll)
        UikitUi.applyRoundPadding(this, column)
        WearHardwareUtils.bindRotaryEncoder(scroll)

        build()
    }

    override fun onResume() {
        super.onResume()
        if (::column.isInitialized) build()
    }

    private fun build() {
        column.removeAllViews()
        styles = Engine.visibleStyles()

        // ---- 音色 ----
        val current = styles.firstOrNull { it.styleId == prefs.styleId }
        val styleRow = UikitListItem(this, getString(R.string.style), current?.label ?: getString(R.string.engine_preparing_short))
        styleRow.setArrow()
        styleRow.setOnClickListener {
            if (styles.isEmpty()) {
                toast(getString(R.string.voices_not_ready))
                return@setOnClickListener
            }
            UikitPickerActivity.show(
                this,
                getString(R.string.style),
                styles.map { it.label }.toTypedArray(),
                REQ_STYLE,
            )
        }
        column.addView(styleRow)

        // ---- 语速 0.5 ~ 2.0 ----
        val speedLabel = addLabel("${getString(R.string.speed)}  %.2f×".format(prefs.speed))
        addSlider(30, ((prefs.speed - 0.5f) / 1.5f * 30).roundToInt()) { value ->
            prefs.speed = 0.5f + value / 30f * 1.5f
            speedLabel.text = "${getString(R.string.speed)}  %.2f×".format(prefs.speed)
        }

        // ---- 音调 -0.15 ~ +0.15 ----
        val pitchLabel = addLabel("${getString(R.string.pitch)}  %+.2f".format(prefs.pitch))
        addSlider(30, ((prefs.pitch + 0.15f) / 0.3f * 30).roundToInt()) { value ->
            prefs.pitch = -0.15f + value / 30f * 0.3f
            pitchLabel.text = "${getString(R.string.pitch)}  %+.2f".format(prefs.pitch)
        }

        // ---- 抑扬 0.0 ~ 2.0 ----
        val intonationLabel = addLabel("${getString(R.string.intonation)}  %.2f".format(prefs.intonation))
        addSlider(20, (prefs.intonation / 2f * 20).roundToInt()) { value ->
            prefs.intonation = value / 20f * 2f
            intonationLabel.text = "${getString(R.string.intonation)}  %.2f".format(prefs.intonation)
        }

        // ---- 跨语种：中文转假名 ----
        val zhRow = UikitListItem(
            this,
            getString(R.string.zh_to_ja),
            getString(R.string.zh_to_ja_hint),
        )
        zhRow.setSwitch(prefs.zhToJa) { _, checked -> prefs.zhToJa = checked }
        column.addView(zhRow)

        // ---- 常用短语 ----
        val phrasesRow = UikitListItem(this, getString(R.string.phrases), getString(R.string.phrase_hint))
        phrasesRow.setArrow()
        phrasesRow.setOnClickListener { startActivity(Intent(this, PhrasesActivity::class.java)) }
        column.addView(phrasesRow)

        // ---- 用户词典 ----
        val dictRow = UikitListItem(this, getString(R.string.user_dict), getString(R.string.user_dict_hint))
        dictRow.setArrow()
        dictRow.setOnClickListener { startActivity(Intent(this, DictionaryActivity::class.java)) }
        column.addView(dictRow)

        // ---- 延时朗读：把最近这句过 N 分钟后念出来 ----
        val delayRow = UikitListItem(this, getString(R.string.delayed_read), getString(R.string.delay_label))
        delayRow.setArrow()
        delayRow.setOnClickListener {
            if (prefs.lastText.isBlank()) {
                toast(getString(R.string.say_something))
                return@setOnClickListener
            }
            UikitPickerActivity.show(
                this,
                getString(R.string.delayed_read),
                arrayOf(
                    getString(R.string.delay_off),
                    getString(R.string.minutes_10),
                    getString(R.string.minutes_30),
                    getString(R.string.minutes_60),
                ),
                REQ_DELAY,
            )
        }
        column.addView(delayRow)

        // ---- 省电档：单线程 + 16kHz，下次启动生效 ----
        val lowPowerRow = UikitListItem(this, getString(R.string.low_power), getString(R.string.low_power_hint))
        lowPowerRow.setSwitch(prefs.lowPower) { _, checked ->
            prefs.lowPower = checked
            toast(if (checked) getString(R.string.low_power_hint) else getString(R.string.ok))
        }
        column.addView(lowPowerRow)

        // ---- 外观 ----
        addLabel(getString(R.string.appearance))

        val themeRow = UikitListItem(this, getString(R.string.theme_mode), themeLabel())
        themeRow.setArrow()
        themeRow.setOnClickListener {
            UikitPickerActivity.show(
                this,
                getString(R.string.theme_mode),
                arrayOf(
                    getString(R.string.theme_auto),
                    getString(R.string.theme_light),
                    getString(R.string.theme_dark),
                ),
                REQ_THEME,
            )
        }
        column.addView(themeRow)

        val dynamicRow = UikitListItem(
            this,
            getString(R.string.dynamic_color),
            getString(R.string.dynamic_color_hint),
        )
        dynamicRow.setSwitch(UikitConfig.isDynamicColorEnabled(this)) { _, checked ->
            UikitConfig.setDynamicColorEnabled(this, checked)
            recreate()
        }
        column.addView(dynamicRow)

        val shapeRow = UikitListItem(this, getString(R.string.screen_shape), shapeLabel())
        shapeRow.setArrow()
        shapeRow.setOnClickListener {
            UikitPickerActivity.show(
                this,
                getString(R.string.screen_shape),
                arrayOf(
                    getString(R.string.shape_auto),
                    getString(R.string.shape_round),
                    getString(R.string.shape_square),
                ),
                REQ_SHAPE,
            )
        }
        column.addView(shapeRow)

        val chinRow = UikitListItem(
            this,
            getString(R.string.chin_padding),
            getString(R.string.chin_padding_hint),
        )
        chinRow.setSwitch(UikitConfig.isChinPaddingEnabled(this)) { _, checked ->
            UikitConfig.setChinPaddingEnabled(this, checked)
            recreate()
        }
        column.addView(chinRow)

        // ---- 语言 ----
        val langRow = UikitListItem(this, getString(R.string.language), langLabel())
        langRow.setArrow()
        langRow.setOnClickListener {
            UikitPickerActivity.show(
                this,
                getString(R.string.language),
                arrayOf(
                    getString(R.string.lang_system),
                    getString(R.string.lang_zh),
                    getString(R.string.lang_zh_tw),
                    getString(R.string.lang_en),
                    getString(R.string.lang_ja),
                    getString(R.string.lang_ko),
                ),
                REQ_LANG,
            )
        }
        column.addView(langRow)

        // ---- 音源管理 ----
        val voicesRow = UikitListItem(this, getString(R.string.voicebank), installedSummary())
        voicesRow.setArrow()
        voicesRow.setOnClickListener { startActivity(Intent(this, VoicesActivity::class.java)) }
        column.addView(voicesRow)

        // ---- 关于 ----
        val aboutRow = UikitListItem(this, getString(R.string.about), "VOICEVOX CORE 0.17.1")
        aboutRow.setArrow()
        aboutRow.setOnClickListener {
            UikitFullTextActivity.show(this, getString(R.string.about), aboutText(), getString(R.string.ok), true, 0)
        }
        column.addView(aboutRow)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        val index = data.getIntExtra(UikitPickerActivity.EXTRA_RESULT_INDEX, -1)
        when (requestCode) {
            REQ_STYLE -> styles.getOrNull(index)?.let {
                prefs.styleId = it.styleId
                build()
            }
            REQ_THEME -> {
                val mode = when (index) {
                    1 -> UikitConfig.THEME_LIGHT
                    2 -> UikitConfig.THEME_DARK
                    else -> UikitConfig.THEME_AUTO
                }
                UikitConfig.setThemeMode(this, mode)
                recreate()
            }
            REQ_SHAPE -> {
                UikitConfig.setScreenShape(this, index.coerceIn(0, 2))
                recreate()
            }
            REQ_DELAY -> {
                if (index <= 0) {
                    AlarmScheduler.cancel(this)
                    toast(getString(R.string.delay_cancelled))
                } else {
                    val minutes = when (index) {
                        1 -> 10
                        2 -> 30
                        else -> 60
                    }
                    AlarmScheduler.schedule(this, minutes, prefs.lastText)
                    toast(getString(R.string.delay_set, prefs.lastText))
                }
            }
            REQ_LANG -> {
                val lang = when (index) {
                    1 -> Locales.ZH
                    2 -> Locales.TW
                    3 -> Locales.EN
                    4 -> Locales.JA
                    5 -> Locales.KO
                    else -> Locales.SYSTEM
                }
                UikitConfig.setAppLang(this, lang)
                // 语言换了要整页重建，AttachBaseContext 才会拿到新的 Configuration
                recreate()
            }
        }
    }

    // ------------------------------------------------------------------

    private fun installedSummary(): String {
        val files = Engine.modelsDir()?.listFiles { f -> f.extension.equals("vvm", true) }.orEmpty()
        val mb = files.sumOf { it.length() } / 1024.0 / 1024.0
        return getString(R.string.summary_voices, mb, files.size)
    }

    private fun themeLabel(): String = when (UikitConfig.getThemeMode(this)) {
        UikitConfig.THEME_LIGHT -> getString(R.string.theme_light)
        UikitConfig.THEME_DARK -> getString(R.string.theme_dark)
        else -> getString(R.string.theme_auto)
    }

    private fun shapeLabel(): String = when (UikitConfig.getScreenShape(this)) {
        UikitConfig.SHAPE_ROUND -> getString(R.string.shape_round)
        UikitConfig.SHAPE_SQUARE -> getString(R.string.shape_square)
        else -> getString(R.string.shape_auto)
    }

    private fun langLabel(): String = when (UikitConfig.getAppLang(this)) {
        Locales.ZH -> getString(R.string.lang_zh)
        Locales.TW -> getString(R.string.lang_zh_tw)
        Locales.EN -> getString(R.string.lang_en)
        Locales.JA -> getString(R.string.lang_ja)
        Locales.KO -> getString(R.string.lang_ko)
        else -> getString(R.string.lang_system)
    }

    private fun addLabel(text: String): TextView {
        val label = TextView(this).apply {
            this.text = text
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (UikitTheme.isDarkMode(this@SettingsActivity)) 0xFFB8C4B8.toInt() else 0xFF3A463A.toInt())
            setPadding(dp(6), dp(12), dp(6), dp(2))
        }
        column.addView(label)
        return label
    }

    private fun addSlider(max: Int, initial: Int, onValue: (Int) -> Unit) {
        val slider = UikitSlider(this)
        slider.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34))
        slider.setMax(max)
        slider.setProgress(initial.coerceIn(0, max))
        // 原生 SeekBar 回调：只认 fromUser，避免程序化 setProgress 触发写盘
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                if (fromUser) onValue(value)
            }

            override fun onStartTrackingTouch(bar: SeekBar?) = Unit
            override fun onStopTrackingTouch(bar: SeekBar?) = Unit
        })
        column.addView(slider)
    }

    private fun aboutText(): String = """
        版本 ${versionName()}

        本地离线合成：文字 → 音素 → 波形，全程不联网（联网只为下载其它音源）。
        语音引擎：VOICEVOX CORE 0.17.1 + voicevox_onnxruntime 1.17.3
        文本解析：Open JTalk 词典（内置）
        界面：wear-uikit

        也可以在系统「文字转语音」里把本应用设为首选引擎，
        这样其它应用和通知朗读都会用ずんだもん说话。

        音源：VOICEVOX（ずんだもん ほか），使用时遵循各音源的 TERMS。
    """.trimIndent()

    private fun versionName(): String = runCatching {
        packageManager.getPackageInfo(packageName, 0).versionName
    }.getOrNull() ?: ""

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
