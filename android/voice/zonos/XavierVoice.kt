package com.xavieros.companion.zonos

import android.content.Context
import android.util.Log
import com.xavieros.companion.alibaba.AlibabaConfig
import com.xavieros.companion.alibaba.CosyVoiceConfig
import com.xavieros.companion.alibaba.CosyVoiceVoice
import com.xavieros.companion.alibaba.QwenVoice

/**
 * The one voice Xavier talks through. It tries, in order:
 *
 *   1. ZONOS3-Mini on the phone (Zonos3Voice): no server, no internet, nothing leaves the phone
 *   2. your CosyVoice 3 server (CosyVoiceVoice), when its link and key are saved
 *   3. Alibaba Cloud's voice (QwenVoice), when its key is saved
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
    private var cosy: CosyVoiceVoice? = null
    private var qwen: QwenVoice? = null
    private var zonosFailures = 0

    /** Set false to turn the on-phone voice off, for example from a settings switch. */
    var onPhoneEnabled = true

    /** Which voice spoke last: "zonos3", "cosyvoice", "alibaba" or "" if none could. */
    @Volatile var lastUsed: String = ""; private set

    fun speak(text: String, onLevel: ((Float) -> Unit)? = null) {
        if (text.isBlank()) return
        val errors = mutableListOf<String>()

        if (onPhoneEnabled && zonosFailures < 2 && engine.isInstalled) {
            try {
                val v = zonos ?: Zonos3Voice(engine, Zonos3Files.voice(context)).also { zonos = it }
                v.speak(text, onLevel)
                zonosFailures = 0; lastUsed = "zonos3"; return
            } catch (e: Exception) {
                zonosFailures++; errors += "zonos3: ${e.message}"; Log.w(TAG, "on-phone voice failed", e)
            }
        }
        val cosyCfg = CosyVoiceConfig.fromPrefs(context)
        if (cosyCfg.isReady) {
            try {
                (cosy ?: CosyVoiceVoice(cosyCfg).also { cosy = it }).speak(text, onLevel)
                lastUsed = "cosyvoice"; return
            } catch (e: Exception) { errors += "cosyvoice: ${e.message}"; Log.w(TAG, "CosyVoice failed", e) }
        }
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

    /** Stops whichever voice is talking, for barge-in. */
    fun stop() {
        zonos?.stop(); cosy?.stop(); qwen?.stop()
    }

    /** After downloading the model or cloning a new voice: picks them up and tries the on-phone voice again. */
    fun restart() {
        stop(); zonos = null; zonosFailures = 0
    }

    /** Call from the service's onDestroy. */
    fun shutdown() {
        stop(); engine.stop()
    }

    private companion object { const val TAG = "XavierVoice" }
}
