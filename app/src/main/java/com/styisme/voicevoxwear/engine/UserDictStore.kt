package com.styisme.voicevoxwear.engine

import android.content.Context
import jp.hiroshiba.voicevoxcore.UserDictWord
import jp.hiroshiba.voicevoxcore.blocking.UserDict
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 用户词典：给专有名词指定读音，交给 core 的 OpenJTalk 用。
 *
 * 为什么需要：跨语种是把中文按普通话音节转片假名，规则来自单字/词组表；
 * 「咸宁」「豆包」这种地名/产品名很容易被拆成字逐个念。这里可以逐条钉死读音。
 *
 * 读音必须是片假名（core 的 `UserDictWord` 会校验，格式不对直接抛异常），
 * 所以 UI 上要提示，写盘前也先试构造一次。
 */
object UserDictStore {

    private const val FILE = "user_dict.json"

    data class Word(val surface: String, val pronunciation: String, val accent: Int = 0)

    private fun file(context: Context) = File(context.filesDir, FILE)

    fun list(context: Context): List<Word> {
        val f = file(context)
        if (!f.isFile) return emptyList()
        return runCatching {
            val array = JSONArray(f.readText())
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val surface = obj.optString("surface")
                val pronunciation = obj.optString("pronunciation")
                if (surface.isBlank() || pronunciation.isBlank()) null
                else Word(surface, pronunciation, obj.optInt("accent", 0))
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, words: List<Word>) {
        val array = JSONArray()
        words.forEach {
            array.put(
                JSONObject()
                    .put("surface", it.surface)
                    .put("pronunciation", it.pronunciation)
                    .put("accent", it.accent),
            )
        }
        runCatching { file(context).writeText(array.toString()) }
    }

    /** 加一条；读音不合法返回 false，调用方提示用户。 */
    fun add(context: Context, surface: String, pronunciation: String): Boolean {
        val word = Word(surface.trim(), pronunciation.trim())
        if (word.surface.isEmpty() || word.pronunciation.isEmpty()) return false
        // 先让 core 校验一次读音，省得写进去以后整份词典加载失败
        val ok = runCatching { UserDictWord(word.surface, word.pronunciation, 0) }.isSuccess
        if (!ok) return false
        val words = list(context).filter { it.surface != word.surface } + word
        save(context, words)
        return true
    }

    fun remove(context: Context, surface: String) {
        save(context, list(context).filter { it.surface != surface })
    }

    /** 组装成 core 的 UserDict；没有词条时返回 null，调用方就别挂载了。 */
    fun toCore(context: Context): UserDict? {
        val words = list(context)
        if (words.isEmpty()) return null
        return runCatching {
            val dict = UserDict()
            words.forEach { dict.addWord(UserDictWord(it.surface, it.pronunciation, it.accent)) }
            dict
        }.getOrNull()
    }
}
