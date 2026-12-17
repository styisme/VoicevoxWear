package com.styisme.voicevoxwear.ui

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.styisme.voicevoxwear.R
import com.styisme.voicevoxwear.engine.Engine
import com.styisme.voicevoxwear.engine.UserDictStore
import org.uikit.UikitFullConfirmActivity
import org.uikit.UikitFullInputActivity
import org.uikit.UikitListItem
import org.uikit.UikitTheme
import org.uikit.UikitUi

/**
 * 用户词典页：给专有名词钉死读音。
 *
 * 跨语种走的是「普通话音节 → 片假名」，地名/人名/产品名特别容易逐个字念错，
 * 这里加一条就纠正一条。读音必须是片假名（core 会校验），所以分两步输入：
 * 先输词，再输片假名读音。
 */
class DictionaryActivity : BaseActivity() {

    private companion object {
        const val REQ_SURFACE = 41
        const val REQ_PRONUNCIATION = 42
        const val REQ_DELETE = 43
    }

    private lateinit var column: LinearLayout
    private var pendingSurface: String? = null
    private var pendingDelete: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
            text = getString(R.string.user_dict_hint)
            textSize = 11f
            setTextColor(if (UikitTheme.isDarkMode(this@DictionaryActivity)) 0xFF9AA79A.toInt() else 0xFF7C8A7C.toInt())
            setPadding(dp(6), dp(2), dp(6), dp(8))
        }
        column.addView(hint)

        val words = UserDictStore.list(this)
        if (words.isEmpty()) {
            column.addView(
                TextView(this).apply {
                    text = getString(R.string.dict_empty)
                    textSize = 12f
                    setTextColor(0xFF7C8A7C.toInt())
                    setPadding(dp(8), dp(6), dp(8), dp(6))
                },
            )
        }
        words.forEach { word ->
            val row = UikitListItem(this, word.surface, word.pronunciation)
            row.setArrow()
            row.setOnClickListener {
                pendingDelete = word.surface
                UikitFullConfirmActivity.show(
                    this,
                    getString(R.string.delete),
                    getString(R.string.delete_confirm, word.surface),
                    REQ_DELETE,
                )
            }
            column.addView(row)
        }

        val addRow = UikitListItem(this, getString(R.string.dict_surface), getString(R.string.user_dict))
        addRow.setArrow()
        addRow.setOnClickListener { askSurface() }
        column.addView(addRow)
    }

    private fun askSurface() {
        UikitFullInputActivity.show(
            this,
            getString(R.string.dict_surface),
            "",
            getString(R.string.user_dict_hint),
            getString(R.string.ok),
            getString(R.string.cancel),
            REQ_SURFACE,
        )
    }

    private fun askPronunciation(surface: String) {
        pendingSurface = surface
        UikitFullInputActivity.show(
            this,
            getString(R.string.dict_pronunciation),
            "",
            surface,
            getString(R.string.ok),
            getString(R.string.cancel),
            REQ_PRONUNCIATION,
        )
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        when (requestCode) {
            REQ_SURFACE -> {
                val surface = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT).orEmpty().trim()
                if (surface.isNotBlank()) askPronunciation(surface)
            }
            REQ_PRONUNCIATION -> {
                val surface = pendingSurface ?: return
                val reading = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT).orEmpty().trim()
                if (reading.isBlank()) return
                if (UserDictStore.add(this, surface, reading)) {
                    // 挂到正在跑的 OpenJTalk 上，不用重启引擎
                    Engine.applyUserDict(this)
                    toast(getString(R.string.dict_added))
                    build()
                } else {
                    toast(getString(R.string.dict_failed))
                }
            }
            REQ_DELETE -> {
                pendingDelete?.let { surface ->
                    UserDictStore.remove(this, surface)
                    Engine.applyUserDict(this)
                    build()
                }
                pendingDelete = null
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
