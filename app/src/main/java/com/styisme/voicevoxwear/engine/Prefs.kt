package com.styisme.voicevoxwear.engine

import android.content.Context
import org.json.JSONArray

/**
 * 手表上的全部设置：一个音色、三个合成参数、一段最近的文本。
 * 就这么多，存在同一份 SharedPreferences 里，够用且省事。
 */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("voicevox_wear", Context.MODE_PRIVATE)

    /** ずんだもん ノーマル 的 styleId 是 3（あまあま 1 / セクシー 5 / ツンツン 7）。 */
    var styleId: Int
        get() = sp.getInt("style", DEFAULT_STYLE)
        set(value) = sp.edit().putInt("style", value).apply()

    /** 0.5 ~ 2.0，1.0 是原速。 */
    var speed: Float
        get() = sp.getFloat("speed", 1.0f)
        set(value) = sp.edit().putFloat("speed", value.coerceIn(0.5f, 2.0f)).apply()

    /** -0.15 ~ 0.15，0 是原调。VOICEVOX 的 pitchScale 是「2 的指数」，这个区间听感上差不多是一个半音级。 */
    var pitch: Float
        get() = sp.getFloat("pitch", 0.0f)
        set(value) = sp.edit().putFloat("pitch", value.coerceIn(-0.15f, 0.15f)).apply()

    /** 0.0 ~ 2.0，1.0 是原样。 */
    var intonation: Float
        get() = sp.getFloat("intonation", 1.0f)
        set(value) = sp.edit().putFloat("intonation", value.coerceIn(0f, 2f)).apply()

    /**
     * 中文 → 假名（跨语种）。开着的时候「银行」按 yinhang 念，而不是日语音读 ぎんこう。
     * 关掉就退回「日语汉字音读」的老行为。
     */
    var zhToJa: Boolean
        get() = sp.getBoolean("zh_to_ja", true)
        set(value) = sp.edit().putBoolean("zh_to_ja", value).apply()

    /** 省电模式：单线程推理 + 16kHz 输出，牺牲一点质量换续航。 */
    var lowPower: Boolean
        get() = sp.getBoolean("low_power", false)
        set(value) = sp.edit().putBoolean("low_power", value).apply()

    /** 首屏的常用短语，手表上打字太贵，点一下就念。 */
    fun phrases(): List<String> {
        val raw = sp.getString("phrases", null) ?: return DEFAULT_PHRASES
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { array.getString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(DEFAULT_PHRASES)
    }

    fun savePhrases(list: List<String>) {
        val array = JSONArray()
        list.map { it.trim() }.filter { it.isNotEmpty() }.take(PHRASES_MAX).forEach { array.put(it) }
        sp.edit().putString("phrases", array.toString()).apply()
    }

    var lastText: String
        get() = sp.getString("last_text", "").orEmpty()
        set(value) = sp.edit().putString("last_text", value).apply()

    /** 最近说过的文本，新的在前，最多 [HISTORY_MAX] 条。 */
    fun history(): List<String> {
        val raw = sp.getString("history", null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { array.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun pushHistory(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val list = (listOf(trimmed) + history().filter { it != trimmed }).take(HISTORY_MAX)
        val array = JSONArray()
        list.forEach { array.put(it) }
        sp.edit().putString("history", array.toString()).putString("last_text", trimmed).apply()
    }

    fun clearHistory() = sp.edit().remove("history").remove("last_text").apply()

    companion object {
        const val DEFAULT_STYLE = 3
        private const val HISTORY_MAX = 12
        private const val PHRASES_MAX = 6
        private val DEFAULT_PHRASES = listOf("我到了", "稍等一下", "好的")
    }
}
