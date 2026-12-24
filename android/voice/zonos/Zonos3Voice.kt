package com.xavieros.companion.zonos

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Base64
import com.xavieros.companion.alibaba.VoiceMaster
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Xavier's on-phone voice: ZONOS3-Mini running in [Zonos3Engine]. Same shape as QwenVoice and CosyVoiceVoice:
 * speak(text) { level -> face.mouthOpen = level }, stop() for barge-in.
 *
 * The engine streams float32 mono PCM at 44.1 kHz; it is turned into 16-bit, polished by the same VoiceMaster
 * chain as the other voices (at 44.1 kHz), and played as it arrives.
 * Every call blocks, so run it off the main thread.
 */
class Zonos3Voice(
    private val engine: Zonos3Engine,
    /** Xavier's voice from Zonos3Clone (a 192-number .npy). Without one the model picks a voice each time. */
    private val voiceFile: File? = null,
    /** A language code the engine knows, for example en_us, en_gb. */
    var language: String = "en_us",
    /** A fixed seed keeps the delivery steady from reply to reply. */
    var seed: Long = 7,
    /** Pushes the result closer to the cloned voice (1 = off). Above 1 it doubles the work and needs engine.batch = 2,
     *  so try it on fast phones only. */
    var guidance: Double = 1.0,
) {
    private val stopFlag = AtomicBoolean(false)
    @Volatile private var track: AudioTrack? = null
    @Volatile private var conn: HttpURLConnection? = null
    private val voiceB64: String? by lazy {
        voiceFile?.takeIf { it.isFile }?.let { Base64.encodeToString(it.readBytes(), Base64.NO_WRAP) }
    }

    fun speak(text: String, onLevel: ((Float) -> Unit)? = null) {
        if (text.isBlank()) return
        val base = engine.start()                      // no-op when it is already running
        stopFlag.set(false)
        val c = (URL("$base/v2/generate").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 5_000
            readTimeout = 60_000
            setChunkedStreamingMode(0)
            setRequestProperty("Authorization", "Bearer ${engine.token}")
            setRequestProperty("Content-Type", "application/json")
        }
        conn = c
        try {
            c.outputStream.use { it.write(requestJson(text).toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            if (code != 200) {
                val detail = c.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                throw Zonos3Exception("On-phone voice error $code: $detail")
            }
            play(c.inputStream, onLevel)
        } finally {
            c.disconnect()
            conn = null
            onLevel?.invoke(0f)
        }
    }

    internal fun requestJson(text: String): String = buildString {
        append("{\"text\":").append(jsonString(text))
        append(",\"stream\":true,\"format\":\"pcm\"")
        append(",\"language\":").append(jsonString(language))
        append(",\"seed\":").append(seed)
        voiceB64?.let {
            append(",\"speaker_mode\":\"embedding\",\"speaker_embedding_base64\":").append(jsonString(it))
            if (guidance > 1.0) append(",\"speaker_cfg_scale\":").append(guidance)
        }
        append('}')
    }

    private fun play(input: InputStream, onLevel: ((Float) -> Unit)?) {
        val master = VoiceMaster(SAMPLE_RATE)
        val player = newTrack().also { track = it }
        try {
            player.play()
            val buf = ByteArray(4 * 4410)            // 0.1 s of float32 audio
            val carry = ByteArray(4)
            var carried = 0                          // bytes of a float split across two reads
            while (!stopFlag.get()) {
                val n = input.read(buf)
                if (n <= 0) break
                val total = carried + n
                val count = total / 4
                val samples = ShortArray(count)
                var si = 0
                fun byteAt(i: Int): Int = (if (i < carried) carry[i] else buf[i - carried]).toInt() and 0xFF
                for (k in 0 until count) {
                    val b = k * 4
                    val bits = byteAt(b) or (byteAt(b + 1) shl 8) or (byteAt(b + 2) shl 16) or (byteAt(b + 3) shl 24)
                    val f = java.lang.Float.intBitsToFloat(bits)
                    samples[si++] = (f.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                }
                val rest = total - count * 4
                for (r in 0 until rest) carry[r] = byteAt(count * 4 + r).toByte()
                carried = rest
                if (count == 0) continue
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

    private fun newTrack(): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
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
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minBuf * 4, SAMPLE_RATE))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    companion object {
        const val SAMPLE_RATE = 44100

        internal fun jsonString(s: String): String = buildString {
            append('"')
            for (ch in s) when {
                ch == '"' -> append("\\\"")
                ch == '\\' -> append("\\\\")
                ch == '\n' -> append("\\n")
                ch == '\r' -> append("\\r")
                ch == '\t' -> append("\\t")
                ch < ' ' -> append("\\u%04x".format(ch.code))
                else -> append(ch)
            }
            append('"')
        }
    }
}
