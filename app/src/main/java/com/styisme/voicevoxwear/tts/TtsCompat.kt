package com.styisme.voicevoxwear.tts

import java.util.Locale

/**
 * 系统朗读（TTS）里那些纯逻辑的兼容规则，沿用手机版 VoicevoxAndroid 的同一套判定。
 *
 * 两个老坑（都不在本应用里，在 AOSP 的实现里）：
 *
 * 1. `onIsLanguageAvailable` **绝不能返回 2**（`LANG_COUNTRY_AVAILABLE`）。
 *    `TextToSpeechService.getDefaultVoiceNameFor()` 只在拿到 1 或 3 时才继续问引擎要默认音色，
 *    拿到 2 直接 return null → `TextToSpeech.getDefaultVoice()` 为 null →
 *    系统设置页显示「默认语言状态：不支持中文（中国）」、聆听示例置灰。
 *
 * 2. `getDefaultVoiceNameFor()` 传进来的国家码是 ISO 3166-1 alpha-3（`zho-CHN`），
 *    不是我们内部的 `zh-CN`；所以判定前要先把 `CHN` 归一成 `CN`。
 *
 * 另外「占位音色」是给引擎预热期用的：解包 100MB 词典 + 59MB 音源要好几秒，
 * 这期间 style 列表是空的，但系统已经来过 `loadVoice` 了。占位名恒存在、恒可 load，
 * 真正合成时再回落到「设置里选的音色」。
 */
object TtsCompat {

    /** 与 `TextToSpeech` 的常量同值；这里用普通 Int，避开 android.jar 的桩实现。 */
    const val LANG_NOT_SUPPORTED = 0
    const val LANG_AVAILABLE = 1
    const val LANG_COUNTRY_VAR_AVAILABLE = 3

    /** 「音色还没枚举出来」的哨兵。 */
    const val PENDING_STYLE = -1

    private val COUNTRY_ALPHA3 = mapOf(
        "CHN" to "CN",
        "JPN" to "JP",
        "USA" to "US",
        "GBR" to "GB",
        "KOR" to "KR",
    )

    private val PLACEHOLDER_BODIES = setOf("ja", "ja-zh", "ja-en")

    fun normalizeCountry(code: String?): String {
        val upper = code?.uppercase(Locale.ROOT).orEmpty()
        return COUNTRY_ALPHA3[upper] ?: upper
    }

    fun availability(languageMatched: Boolean, country: String?, expectedCountry: String): Int {
        if (!languageMatched) return LANG_NOT_SUPPORTED
        val normalized = normalizeCountry(country)
        return when {
            normalized.isEmpty() -> LANG_AVAILABLE
            normalized == expectedCountry.uppercase(Locale.ROOT) -> LANG_COUNTRY_VAR_AVAILABLE
            else -> LANG_AVAILABLE
        }
    }

    fun isPlaceholderVoice(voiceName: String?): Boolean {
        val body = voiceName?.removePrefix("voicevox-") ?: return false
        return body in PLACEHOLDER_BODIES
    }

    fun placeholderVoiceName(suffix: String): String = "voicevox-ja$suffix"

    /** `voicevox-3` / `voicevox-3-zh` → 3；占位名 → 第一个 style，没就绪时 PENDING_STYLE。 */
    fun styleIdOf(voiceName: String?, availableStyleIds: List<Int>): Int? {
        if (voiceName == null) return null
        if (isPlaceholderVoice(voiceName)) {
            return availableStyleIds.firstOrNull() ?: PENDING_STYLE
        }
        val body = voiceName.removePrefix("voicevox-")
        val id = body.substringBefore('-').toIntOrNull() ?: return null
        // 只要求名字里的数字合法：系统会把用户选过的 voice 名存进 Settings.Secure，
        // 那个 .vvm 后来被删掉时不该让整个引擎被判成不可用，合成阶段自然回落。
        return id.takeIf { it >= 0 }
    }

    /** 系统问「这门语言的默认音色叫什么」时永远回答占位名，理由见类注释。 */
    fun defaultVoiceName(suffix: String): String = placeholderVoiceName(suffix)
}
