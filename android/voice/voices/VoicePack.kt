package com.xavieros.companion.voices

import android.content.Context
import org.json.JSONObject
import java.io.File

/** One voice people can choose. [id] is the name the voice server knows it by. */
data class PackVoice(val id: String, val name: String, val about: String, val clip: String, val credit: String)

/** Who to thank for a voice. The licence asks for this to be shown in the app. */
data class VoiceCredit(
    val title: String, val text: String, val by: String,
    val license: String, val licenseUrl: String, val source: String, val changes: String,
) {
    override fun toString() = "$text\n$title by $by. $license ($licenseUrl). $source\n$changes"
}

/**
 * The voices this app offers, read from assets/voices/ (copy the repo's voices/voices.json and its .wav files there).
 * The same list feeds the web picker and the voice server, so a new voice only has to be added once.
 */
class VoicePack(val voices: List<PackVoice>, val credits: List<VoiceCredit>) {
    fun find(id: String): PackVoice? = voices.firstOrNull { it.id == id }

    companion object {
        const val FOLDER = "voices"

        fun load(context: Context): VoicePack =
            parse(context.assets.open("$FOLDER/voices.json").bufferedReader().use { it.readText() })

        fun parse(json: String): VoicePack {
            val root = JSONObject(json)
            val list = root.getJSONArray("voices")
            val voices = (0 until list.length()).map { i ->
                val v = list.getJSONObject(i)
                PackVoice(v.getString("id"), v.getString("name"), v.getString("about"), v.getString("clip"), v.getString("credit"))
            }
            val all = root.getJSONObject("credits")
            val credits = voices.map { it.credit }.distinct().map { key ->
                val c = all.getJSONObject(key)
                VoiceCredit(c.getString("title"), c.getString("text"), c.getString("by"), c.getString("license"),
                    c.getString("licenseUrl"), c.getString("source"), c.getString("changes"))
            }
            return VoicePack(voices, credits)
        }

        /** Copies a voice's clip out of the APK, for playing a sample or making the on-phone copy of the voice. */
        fun clipFile(context: Context, voice: PackVoice): File {
            val out = File(File(context.cacheDir, FOLDER).apply { mkdirs() }, File(voice.clip).name)
            context.assets.open("$FOLDER/${voice.clip}").use { input -> out.outputStream().use { input.copyTo(it) } }
            return out
        }
    }
}

/** The voice the person picked. "" means Xavier's own voice, which is what they have until they pick another. */
object VoiceChoice {
    const val PREFS = "xavier_voice"

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("voice", "") ?: ""

    fun set(context: Context, id: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply { putString("voice", id) }.apply()
    }
}
