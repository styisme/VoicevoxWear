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
import com.styisme.voicevoxwear.engine.Engine
import com.styisme.voicevoxwear.engine.Prefs
import org.uikit.UikitFullTextActivity
import org.uikit.UikitListItem
import org.uikit.UikitPickerActivity
import org.uikit.UikitSlider
import org.uikit.UikitTheme
import org.uikit.UikitUi
import kotlin.math.roundToInt

/**
 * 设置页：音色、三个合成参数、音源管理、关于。
 * 全部用 uikit 的行（UikitListItem）+ 滑条（UikitSlider）现拼，不写 XML。
 */
class SettingsActivity : Activity() {

    private companion object {
        const val REQ_STYLE = 11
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

        build()
    }

    override fun onResume() {
        super.onResume()
        if (::column.isInitialized) build()
    }

    private fun build() {
        column.removeAllViews()
        styles = Engine.visibleStyles(prefs.showBuiltinOthers)

        // ---- 音色 ----
        val current = styles.firstOrNull { it.styleId == prefs.styleId }
        val styleRow = UikitListItem(this, getString(R.string.style), current?.label ?: "引擎还在准备")
        styleRow.setArrow()
        styleRow.setOnClickListener {
            if (styles.isEmpty()) {
                toast("音源还没载入完")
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

        // ---- 音源管理 ----
        val voicesRow = UikitListItem(this, getString(R.string.voicebank), installedSummary())
        voicesRow.setArrow()
        voicesRow.setOnClickListener { startActivity(Intent(this, VoicesActivity::class.java)) }
        column.addView(voicesRow)

        // ---- 内置其它角色 ----
        val othersRow = UikitListItem(this, getString(R.string.show_builtin_others), "共用内置模型，不多占空间")
        othersRow.setSwitch(prefs.showBuiltinOthers) { _, checked ->
            prefs.showBuiltinOthers = checked
            build()
        }
        column.addView(othersRow)

        // ---- 关于 ----
        val aboutRow = UikitListItem(this, getString(R.string.about), "VOICEVOX CORE 0.17.1")
        aboutRow.setArrow()
        aboutRow.setOnClickListener {
            UikitFullTextActivity.show(this, getString(R.string.about), aboutText(), "好", true, 0)
        }
        column.addView(aboutRow)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_STYLE && resultCode == RESULT_OK && data != null) {
            val index = data.getIntExtra(UikitPickerActivity.EXTRA_RESULT_INDEX, -1)
            styles.getOrNull(index)?.let {
                prefs.styleId = it.styleId
                build()
            }
        }
    }

    // ------------------------------------------------------------------

    private fun installedSummary(): String {
        val files = Engine.modelsDir()?.listFiles { f -> f.extension.equals("vvm", true) }.orEmpty()
        val mb = files.sumOf { it.length() } / 1024.0 / 1024.0
        return "%.1f MB / %d 个音源包".format(mb, files.size)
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
        VOICEVOX 手表版 0.1.0

        本地离线合成：文字 → 音素 → 波形，全程不联网（联网只为下载其它音源）。
        语音引擎：VOICEVOX CORE 0.17.1 + voicevox_onnxruntime 1.17.3
        文本解析：Open JTalk 词典（内置）
        界面：wear-uikit

        也可以在系统「文字转语音」里把本应用设为首选引擎，
        这样其它应用和通知朗读都会用ずんだもん说话。

        音源：VOICEVOX（ずんだもん ほか），使用时遵循各音源的 TERMS。
    """.trimIndent()

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
