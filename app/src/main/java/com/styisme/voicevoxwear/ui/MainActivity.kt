package com.styisme.voicevoxwear.ui

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.styisme.voicevoxwear.R
import com.styisme.voicevoxwear.audio.Player
import com.styisme.voicevoxwear.engine.Engine
import com.styisme.voicevoxwear.engine.Prefs
import org.uikit.UikitButton
import org.uikit.UikitColor
import org.uikit.UikitFullInputActivity
import org.uikit.UikitFullListActivity
import org.uikit.UikitListItemModel
import org.uikit.UikitProgressBar
import org.uikit.UikitTheme
import org.uikit.UikitUi
import org.uikit.WearHardwareUtils

/**
 * 说话页。手表上只做三件事：说一句、换一句话、进设置。
 * 界面全部用 wear-uikit 的现成件（胶囊按钮 + 3D 滚轮 + 圆屏内边距），不自己造轮子。
 */
class MainActivity : BaseActivity() {

    private companion object {
        const val REQ_INPUT = 1
        const val REQ_HISTORY = 2
    }

    private val ui = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs

    private lateinit var statusView: TextView
    private lateinit var previewView: TextView
    private lateinit var progressView: UikitProgressBar
    private lateinit var speakButton: UikitButton

    private var warming = true
    private var synthesizing = false
    private var lastError: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 界面构建单独兜一层：万一某个 uikit 控件在特定系统版本上炸了，
        // 也不至于整包闪退，至少把错误原文显示出来，方便定位。
        try {
            buildUi()
        } catch (error: Throwable) {
            android.util.Log.e("VoicevoxWear", "buildUi failed", error)
            showFallback(error)
        }
    }

    private fun showFallback(error: Throwable) {
        val text = TextView(this).apply {
            this.text = getString(R.string.ui_load_failed) + "\n\n" + error.javaClass.simpleName + ": " + error.message
            setTextColor(0xFFFFDADA.toInt())
            textSize = 12f
            setPadding(24, 48, 24, 24)
        }
        setContentView(ScrollView(this).apply { addView(text) })
    }

    private fun buildUi() {
        setContentView(R.layout.activity_main)

        prefs = Prefs(this)

        val wheel = findViewById<LinearLayout>(R.id.wheel)
        val scroll = findViewById<ScrollView>(R.id.scroll)
        UikitUi.setupWheelScroll(scroll, wheel)
        // 旋转表冠也能滚：圆形屏幕上手指不好划，表冠是最顺的输入
        WearHardwareUtils.bindRotaryEncoder(scroll)
        UikitUi.applyRoundPadding(this, wheel)
        UikitUi.applyEntryAnimation(this)

        statusView = findViewById(R.id.status)
        previewView = findViewById(R.id.preview)
        speakButton = findViewById(R.id.speak)

        // UikitProgressBar 只提供了 Context 构造函数（库是按代码建的思路写的），
        // 放进 XML 会在 setContentView 时抛 InflateException 直接闪退，所以这里手动加。
        val density = resources.displayMetrics.density
        progressView = UikitProgressBar(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (6 * density).toInt(),
            ).apply { topMargin = (10 * density).toInt() }
            visibility = View.GONE
        }
        wheel.addView(progressView)

        val inputButton = findViewById<UikitButton>(R.id.input)
        val recentButton = findViewById<UikitButton>(R.id.recent)
        val settingsButton = findViewById<UikitButton>(R.id.settings)
        listOf(inputButton, recentButton, settingsButton).forEach { tintPill(it) }

        speakButton.setOnClickListener { onSpeakClicked() }
        inputButton.setOnClickListener {
            UikitFullInputActivity.show(
                this,
                getString(R.string.input_text),
                prefs.lastText,
                getString(R.string.speak_to),
                getString(R.string.speak),
                getString(R.string.cancel),
                REQ_INPUT,
            )
        }
        recentButton.setOnClickListener { showHistory() }
        settingsButton.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        previewView.text = prefs.lastText
        previewView.visibility = if (prefs.lastText.isBlank()) View.GONE else View.VISIBLE

        warmUp()
    }

    // ------------------------------------------------------------------
    // 引擎预热
    // ------------------------------------------------------------------

    private fun warmUp() {
        warming = true
        progressView.visibility = View.VISIBLE
        updateSpeakButton()

        Thread {
            val result = runCatching {
                Engine.ensure(this) { message, percent ->
                    ui.post {
                        statusView.text = message
                        progressView.setProgress(percent / 100f)
                    }
                }
            }
            ui.post {
                warming = false
                if (result.isFailure) {
                    lastError = result.exceptionOrNull()?.message ?: getString(R.string.unknown_error)
                } else {
                    // 设置里存的 style 可能来自已删掉的音源，回落一次
                    ensureStyleAvailable()
                }
                progressView.visibility = View.GONE
                refreshStatus()
                updateSpeakButton()
            }
        }.start()
    }

    // ------------------------------------------------------------------
    // 说话
    // ------------------------------------------------------------------

    private fun onSpeakClicked() {
        if (Player.isPlaying()) {
            Player.stop()
            updateSpeakButton()
            return
        }
        if (synthesizing) return
        val text = prefs.lastText
        if (text.isBlank()) {
            toast(getString(R.string.say_something))
            return
        }
        speak(text)
    }

    private fun speak(text: String) {
        if (synthesizing) return
        synthesizing = true
        updateSpeakButton()
        statusView.text = getString(R.string.synthesizing)
        previewView.text = text
        previewView.visibility = View.VISIBLE
        prefs.pushHistory(text)

        val styleId = currentStyleId()
        Thread {
            val result = runCatching {
                if (!Engine.isReady()) Engine.ensure(this)
                Engine.synthesize(text, styleId, prefs)
            }
            ui.post {
                synthesizing = false
                result.onSuccess { wav ->
                    refreshStatus()
                    Player.play(wav) { playing -> ui.post { updateSpeakButton() } }
                }.onFailure {
                    lastError = it.message
                    refreshStatus()
                    toast(getString(R.string.synth_failed, it.message))
                }
                updateSpeakButton()
            }
        }.start()
    }

    // ------------------------------------------------------------------
    // 页面状态
    // ------------------------------------------------------------------

    private fun updateSpeakButton() {
        speakButton.isEnabled = true
        speakButton.text = when {
            synthesizing -> "…"
            Player.isPlaying() -> getString(R.string.speak_stop)
            else -> getString(R.string.speak)
        }
    }

    private fun refreshStatus() {
        val style = currentStyle()
        val head = style?.label ?: "ずんだもん"
        statusView.text = when {
            warming -> getString(R.string.preparing)
            lastError != null -> getString(R.string.engine_error, lastError)
            else -> head
        }
    }

    private fun currentStyle(): Engine.Style? {
        val styles = Engine.visibleStyles()
        return styles.firstOrNull { it.styleId == prefs.styleId }
            ?: styles.firstOrNull { it.character == Engine.ZUNDAMON }
            ?: styles.firstOrNull()
    }

    private fun currentStyleId(): Int = currentStyle()?.styleId ?: Prefs.DEFAULT_STYLE

    /** 设置里存着的音色可能来自已经删掉的音源包，启动时校正一次。 */
    private fun ensureStyleAvailable() {
        val styles = Engine.visibleStyles()
        if (styles.isEmpty()) return
        if (styles.none { it.styleId == prefs.styleId }) {
            val fallback = styles.firstOrNull { it.character == Engine.ZUNDAMON } ?: styles.first()
            prefs.styleId = fallback.styleId
        }
    }

    private fun showHistory() {
        val history = prefs.history()
        if (history.isEmpty()) {
            toast(getString(R.string.no_history))
            return
        }
        val items = ArrayList(
            history.mapIndexed { index, text ->
                UikitListItemModel(text, if (index == 0) getString(R.string.last_one) else null)
            },
        )
        UikitFullListActivity.show(this, getString(R.string.recent), items, REQ_HISTORY)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        when (requestCode) {
            REQ_INPUT -> {
                val text = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT).orEmpty()
                if (text.isNotBlank()) speak(text.trim())
            }
            REQ_HISTORY -> {
                val text = data.getStringExtra(UikitFullListActivity.EXTRA_RESULT_TEXT).orEmpty()
                if (text.isNotBlank()) speak(text)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        updateSpeakButton()
    }

    override fun onPause() {
        super.onPause()
        Player.stop()
    }

    // ------------------------------------------------------------------
    // 小工具
    // ------------------------------------------------------------------

    /** 次要按钮：把默认主色胶囊改成低对比的「表面色」，视觉上有主次。 */
    private fun tintPill(button: UikitButton) {
        val dark = UikitTheme.isDarkMode(this)
        val surface = if (dark) 0xFF2A332B.toInt() else 0xFFE4EDE4.toInt()
        val text = if (dark) 0xFFE6F0E6.toInt() else 0xFF1C1B1F.toInt()
        val background = GradientDrawable().apply {
            cornerRadius = 30f * resources.displayMetrics.density
            setColor(surface)
        }
        button.background = background
        button.setTextColor(text)
        button.setTextSize(14f)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
