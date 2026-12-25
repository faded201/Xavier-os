package com.xavieros.companion.alibaba

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.xavieros.companion.voices.VoiceChoice
import org.json.JSONObject
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Xavier's voice from your own CosyVoice 3 server (xavier_tts_server.py), wherever it runs:
 * the Colab test link, Modal, or your AWS GPU. Only the address changes.
 *
 * Same shape as QwenVoice: speak(text) { level -> face.mouthOpen = level }, stop() for barge-in.
 * The server streams 16-bit mono PCM at 24 kHz, which goes through the same VoiceMaster polish.
 * Every call blocks, so run it off the main thread. Needs the INTERNET permission.
 */
data class CosyVoiceConfig(
    /** For example https://abc-def.trycloudflare.com (no slash at the end). Must be https. */
    val baseUrl: String,
    /** The XAVIER_TTS_KEY you set on the server. Never put it in source code. */
    val apiKey: String,
    /** 1.0 is normal. Other speeds arrive a sentence at a time instead of in small pieces. */
    val speed: Double = 1.0,
    /** The voice to speak in, by the server's name for it (p225, for example). "" is the server's own default. */
    val voice: String = "",
) {
    val isReady: Boolean
        get() = baseUrl.startsWith("https://") && apiKey.length >= 16

    companion object {
        const val PREFS = "xavier_cosyvoice"

        fun fromPrefs(context: Context): CosyVoiceConfig {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return CosyVoiceConfig(
                baseUrl = (p.getString("base_url", "") ?: "").trimEnd('/'),
                apiKey = p.getString("api_key", "") ?: "",
                speed = (p.getString("speed", "1.0") ?: "1.0").toDoubleOrNull() ?: 1.0,
                voice = VoiceChoice.get(context),
            )
        }

        /** Call this when you paste a new link, for example from a settings screen. */
        fun save(context: Context, baseUrl: String, apiKey: String) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
                putString("base_url", baseUrl.trim().trimEnd('/'))
                putString("api_key", apiKey.trim())
            }.apply()
        }
    }
}

class CosyVoiceException(message: String) : Exception(message)

class CosyVoiceVoice(private val cfg: CosyVoiceConfig) {
    private val stopFlag = AtomicBoolean(false)
    @Volatile private var track: AudioTrack? = null
    @Volatile private var conn: HttpURLConnection? = null

    /** Quick check that the server is up. Returns its sample rate, or throws. */
    fun health(): Int {
        val c = (URL("${cfg.baseUrl}/health").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 10_000
        }
        try {
            if (c.responseCode != 200) throw CosyVoiceException("Voice server answered ${c.responseCode}.")
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optInt("sample_rate", 24000)
        } finally { c.disconnect() }
    }

    fun speak(text: String, onLevel: ((Float) -> Unit)? = null) {
        if (text.isBlank()) return
        if (!cfg.isReady) throw CosyVoiceException("Add the voice server's https link and key first.")
        stopFlag.set(false)
        val c = (URL("${cfg.baseUrl}/tts").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 120_000          // the first sound can take a few seconds on a busy GPU
            setChunkedStreamingMode(0)
            setRequestProperty("Authorization", "Bearer ${cfg.apiKey}")
            setRequestProperty("Content-Type", "application/json")
        }
        conn = c
        try {
            c.outputStream.use { it.write(requestJson(text).toByteArray(Charsets.UTF_8)) }
            when (c.responseCode) {
                200 -> Unit
                401 -> throw CosyVoiceException("The voice server rejected the key (401).")
                else -> throw CosyVoiceException("Voice server error ${c.responseCode}: " +
                    (c.errorStream?.bufferedReader()?.use { it.readText() } ?: ""))
            }
            val rate = c.getHeaderField("X-Sample-Rate")?.toIntOrNull() ?: 24000
            play(c.inputStream, rate, onLevel)
        } finally {
            c.disconnect()
            conn = null
            onLevel?.invoke(0f)
        }
    }

    internal fun requestJson(text: String): String =
        JSONObject().put("text", text).put("format", "pcm").put("stream", true).put("speed", cfg.speed)
            .apply { if (cfg.voice.isNotEmpty()) put("voice", cfg.voice) }.toString()

    private fun play(input: InputStream, rate: Int, onLevel: ((Float) -> Unit)?) {
        val master = VoiceMaster(rate)
        val player = newTrack(rate).also { track = it }
        try {
            player.play()
            val buf = ByteArray(4800)          // 0.1 s of 24 kHz audio
            var carry = -1                     // odd byte left over from the last read
            while (!stopFlag.get()) {
                val n = input.read(buf)
                if (n <= 0) break
                var bytes = buf.copyOf(n)
                if (carry >= 0) { bytes = byteArrayOf(carry.toByte()) + bytes; carry = -1 }
                if (bytes.size % 2 == 1) { carry = bytes.last().toInt() and 0xFF; bytes = bytes.copyOf(bytes.size - 1) }
                val samples = ShortArray(bytes.size / 2) { i ->
                    ((bytes[2 * i].toInt() and 0xFF) or (bytes[2 * i + 1].toInt() shl 8)).toShort()
                }
                onLevel?.invoke(master.process(samples))
                player.write(samples, 0, samples.size)
            }
        } finally {
            runCatching { if (!stopFlag.get()) player.stop() }
            player.release()
            track = null
        }
    }

    /** Stops speaking at once, for barge-in. Safe from any thread. */
    fun stop() {
        stopFlag.set(true)
        track?.let { runCatching { it.pause(); it.flush() } }
        conn?.let { runCatching { it.disconnect() } }
    }

    private fun newTrack(rate: Int): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minBuf * 4, rate))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }
}
