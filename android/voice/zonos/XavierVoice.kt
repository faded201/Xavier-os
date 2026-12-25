package com.xavieros.companion.zonos

import android.content.Context
import android.util.Log
import com.xavieros.companion.alibaba.AlibabaConfig
import com.xavieros.companion.alibaba.CosyVoiceConfig
import com.xavieros.companion.alibaba.CosyVoiceVoice
import com.xavieros.companion.alibaba.QwenVoice
import com.xavieros.companion.voices.VoiceChoice
import com.xavieros.companion.voices.VoicePack
import java.io.File

/**
 * The one voice Xavier talks through. It tries, in order:
 *
 *   1. ZONOS3-Mini on the phone (Zonos3Voice): no server, no internet, nothing leaves the phone
 *   2. your CosyVoice 3 server (CosyVoiceVoice), when its link and key are saved
 *   3. Alibaba Cloud's voice (QwenVoice), when its key is saved
 *
 * It speaks in the voice picked in VoicePicker. The on-phone voice needs a one-time copy of a picked voice, which it
 * makes from the clip in the app if the cloning file is there. If it can't, the CosyVoice server goes first, since it
 * has the picked voice, and the on-phone voice speaks as Xavier only if the server can't. Alibaba has its own voice.
 *
 * If one fails (not downloaded yet, out of memory, no signal), the next one speaks the same reply, so Xavier never
 * goes silent. After the on-phone voice fails twice in a row it is skipped until restart() so every reply
 * doesn't wait on it.
 *
 * Keep one instance in the foreground service. speak() blocks: run it off the main thread.
 */
class XavierVoice(private val context: Context) {
    val engine = Zonos3Engine(context)
    private var zonos: Zonos3Voice? = null
    private var zonosVoice: File? = null
    private var cosy: CosyVoiceVoice? = null
    private var cosyCfg: CosyVoiceConfig? = null
    private var qwen: QwenVoice? = null
    private var zonosFailures = 0
    private val cantCopy = mutableSetOf<String>()     // picked voices that failed to copy, so replies don't wait again

    /** Set false to turn the on-phone voice off, for example from a settings switch. */
    var onPhoneEnabled = true

    /** Which voice spoke last: "zonos3", "cosyvoice", "alibaba" or "" if none could. */
    @Volatile var lastUsed: String = ""; private set

    fun speak(text: String, onLevel: ((Float) -> Unit)? = null) {
        if (text.isBlank()) return
        val errors = mutableListOf<String>()

        val picked = VoiceChoice.get(context)
        val onPhone = onPhoneEnabled && zonosFailures < 2 && engine.isInstalled
        val pickedFile = if (onPhone) onPhoneCopy(picked) else null
        val pickedOnPhone = onPhone && (picked.isEmpty() || pickedFile != null)

        if (pickedOnPhone && speakOnPhone(text, pickedFile, onLevel, errors)) return
        if (speakFromServer(text, onLevel, errors)) return
        if (onPhone && !pickedOnPhone && speakOnPhone(text, Zonos3Files.voice(context), onLevel, errors)) return
        val aliCfg = AlibabaConfig.fromPrefs(context)
        if (aliCfg.isReady) {
            try {
                (qwen ?: QwenVoice(aliCfg).also { qwen = it }).speak(text, onLevel)
                lastUsed = "alibaba"; return
            } catch (e: Exception) { errors += "alibaba: ${e.message}"; Log.w(TAG, "Alibaba voice failed", e) }
        }
        lastUsed = ""
        throw Zonos3Exception("No voice could speak. " + errors.joinToString("; "))
    }

    private fun speakOnPhone(text: String, voice: File?, onLevel: ((Float) -> Unit)?, errors: MutableList<String>): Boolean {
        try {
            if (zonos == null || zonosVoice != voice) { zonos = Zonos3Voice(engine, voice); zonosVoice = voice }
            zonos!!.speak(text, onLevel)
            zonosFailures = 0; lastUsed = "zonos3"
            return true
        } catch (e: Exception) {
            zonosFailures++; errors += "zonos3: ${e.message}"; Log.w(TAG, "on-phone voice failed", e)
            return false
        }
    }

    private fun speakFromServer(text: String, onLevel: ((Float) -> Unit)?, errors: MutableList<String>): Boolean {
        val cfg = CosyVoiceConfig.fromPrefs(context)
        if (!cfg.isReady) return false
        try {
            if (cosy == null || cosyCfg != cfg) { cosy = CosyVoiceVoice(cfg); cosyCfg = cfg }   // new link, key or voice
            cosy!!.speak(text, onLevel)
            lastUsed = "cosyvoice"
            return true
        } catch (e: Exception) {
            errors += "cosyvoice: ${e.message}"; Log.w(TAG, "CosyVoice failed", e)
            return false
        }
    }

    /** The picked voice's on-phone copy, made from its clip the first time (several seconds). Null if it can't be. */
    private fun onPhoneCopy(id: String): File? {
        Zonos3Files.voice(context, id)?.let { return it }
        if (id.isEmpty() || id in cantCopy || !Zonos3Files.hasSpeakerEncoder(context)) return null
        return try {
            val voice = VoicePack.load(context).find(id) ?: return null
            Zonos3Clone.fromWav(context, VoicePack.clipFile(context, voice), id)
        } catch (e: Exception) {
            cantCopy += id; Log.w(TAG, "couldn't copy voice $id to the phone", e); null
        }
    }

    /** Stops whichever voice is talking, for barge-in. */
    fun stop() {
        zonos?.stop(); cosy?.stop(); qwen?.stop()
    }

    /** After downloading the model or cloning a new voice: picks them up and tries the on-phone voice again. */
    fun restart() {
        stop(); zonos = null; zonosFailures = 0; cantCopy.clear()
    }

    /** Call from the service's onDestroy. */
    fun shutdown() {
        stop(); engine.stop()
    }

    private companion object { const val TAG = "XavierVoice" }
}
