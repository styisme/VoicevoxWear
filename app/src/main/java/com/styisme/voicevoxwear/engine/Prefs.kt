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
     * 0.vvm 里还有 四国めたん / 春日部つむぎ / 雨晴はう，它们跟ずんだもん共用同一套模型，
     * 已经躺在包里、不多占一个字节。默认藏起来（说好只留俊达萌），需要时在设置里打开。
     */
    var showBuiltinOthers: Boolean
        get() = sp.getBoolean("show_builtin_others", false)
        set(value) = sp.edit().putBoolean("show_builtin_others", value).apply()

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
    }
}
