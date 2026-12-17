package com.styisme.voicevoxwear.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.styisme.voicevoxwear.R
import com.styisme.voicevoxwear.engine.Prefs
import org.uikit.UikitFullConfirmActivity
import org.uikit.UikitFullInputActivity
import org.uikit.UikitListItem
import org.uikit.UikitTheme
import org.uikit.UikitUi

/**
 * 常用短语的编辑页。
 *
 * 手表的输入是最贵的一环：走路、骑车时打一句「我到了」要十几秒，
 * 所以首屏给四颗胶囊，点一下就念；这里负责增删。
 */
class PhrasesActivity : BaseActivity() {

    private companion object {
        const val REQ_ADD = 31
        const val REQ_DELETE = 32
        const val MAX_PHRASES = 6
    }

    private lateinit var prefs: Prefs
    private lateinit var column: LinearLayout
    private var pendingDelete: String? = null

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
        org.uikit.WearHardwareUtils.bindRotaryEncoder(scroll)

        build()
    }

    private fun build() {
        column.removeAllViews()

        val hint = TextView(this).apply {
            text = getString(R.string.phrase_hint)
            textSize = 11f
            setTextColor(if (UikitTheme.isDarkMode(this@PhrasesActivity)) 0xFF9AA79A.toInt() else 0xFF7C8A7C.toInt())
            setPadding(dp(6), dp(2), dp(6), dp(8))
        }
        column.addView(hint)

        val phrases = prefs.phrases()
        phrases.forEach { phrase ->
            val row = UikitListItem(this, phrase, null)
            row.setArrow()
            row.setOnClickListener {
                pendingDelete = phrase
                UikitFullConfirmActivity.show(
                    this,
                    getString(R.string.delete),
                    getString(R.string.delete_confirm, phrase),
                    REQ_DELETE,
                )
            }
            column.addView(row)
        }

        if (phrases.size < MAX_PHRASES) {
            val addRow = UikitListItem(this, getString(R.string.add_phrase), null)
            addRow.setArrow()
            addRow.setOnClickListener {
                UikitFullInputActivity.show(
                    this,
                    getString(R.string.add_phrase),
                    "",
                    getString(R.string.phrases),
                    getString(R.string.ok),
                    getString(R.string.cancel),
                    REQ_ADD,
                )
            }
            column.addView(addRow)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        when (requestCode) {
            REQ_ADD -> {
                val text = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT).orEmpty().trim()
                if (text.isNotBlank()) {
                    prefs.savePhrases(prefs.phrases() + text)
                    build()
                }
            }
            REQ_DELETE -> {
                pendingDelete?.let { phrase ->
                    prefs.savePhrases(prefs.phrases().filter { it != phrase })
                    build()
                }
                pendingDelete = null
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
