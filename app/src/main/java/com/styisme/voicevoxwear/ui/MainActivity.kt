package com.styisme.voicevoxwear.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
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
import com.styisme.voicevoxwear.audio.Exporter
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
        const val REQ_VOICE = 3
    }

    private val ui = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs

    private lateinit var statusView: TextView
    private lateinit var previewView: TextView
    private lateinit var progressView: UikitProgressBar
    private lateinit var speakButton: UikitButton
    private lateinit var phrasesRow: LinearLayout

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

        phrasesRow = findViewById(R.id.phrases)
        buildPhrases()

        val inputButton = findViewById<UikitButton>(R.id.input)
        val voiceButton = findViewById<UikitButton>(R.id.voice)
        val recentButton = findViewById<UikitButton>(R.id.recent)
        val settingsButton = findViewById<UikitButton>(R.id.settings)
        listOf(inputButton, voiceButton, recentButton, settingsButton).forEach { tintPill(it) }

        speakButton.setOnClickListener { onSpeakClicked() }
        // 长按说话按钮：把最近这次合成出来的 WAV 存到音乐库
        speakButton.setOnLongClickListener {
            exportAudio()
            true
        }
        voiceButton.setOnClickListener { startVoiceInput() }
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

        handleTextIntent(intent)
        warmUp()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleTextIntent(intent)
    }

    // ------------------------------------------------------------------
    // 外部入口：分享过来的文字、选中文字朗读、语音输入
    // ------------------------------------------------------------------

    /** ACTION_SEND / ACTION_PROCESS_TEXT 进来就直接念，不用用户再点一次。 */
    private fun handleTextIntent(intent: Intent?) {
        if (intent == null) return
        val text = when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_PROCESS_TEXT ->
                intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            else -> null
        }?.trim().orEmpty()
        if (text.isBlank()) return
        prefs.lastText = text
        previewView.text = text
        previewView.visibility = View.VISIBLE
        speak(text)
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLocaleTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.recognizing))
        }
        val started = runCatching { startActivityForResult(intent, REQ_VOICE) }.isSuccess
        if (!started) toast(getString(R.string.recognize_failed))
    }

    private fun voiceLocaleTag(): String = when (resources.configuration.locales[0].language) {
        "zh" -> "zh-CN"
        "en" -> "en-US"
        else -> "ja-JP"
    }

    private fun exportAudio() {
        val wav = Engine.lastWav() ?: run {
            toast(getString(R.string.say_something))
            return
        }
        Thread {
            val result = runCatching {
                Exporter.save(this, wav, "voicevox-" + System.currentTimeMillis())
            }
            ui.post {
                result.onSuccess { toast(getString(R.string.exported, it)) }
                    .onFailure { toast(getString(R.string.export_failed, it.message.orEmpty())) }
            }
        }.start()
    }

    /** 首屏的常用短语：点一下直接念，长按进编辑页。 */
    private fun buildPhrases() {
        if (!::phrasesRow.isInitialized) return
        phrasesRow.removeAllViews()
        prefs.phrases().take(4).forEach { phrase ->
            val chip = UikitButton(this).apply {
                text = phrase
                setTextSize(12f)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(34),
                ).apply { setMargins(dp(3), 0, dp(3), 0) }
                setOnClickListener { speak(phrase) }
                setOnLongClickListener {
                    startActivity(Intent(this@MainActivity, PhrasesActivity::class.java))
                    true
                }
            }
            phrasesRow.addView(chip)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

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
        if (requestCode == REQ_VOICE) {
            val text = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()?.trim().orEmpty()
            if (text.isBlank()) toast(getString(R.string.recognize_failed)) else speak(text)
            return
        }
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
        buildPhrases()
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
