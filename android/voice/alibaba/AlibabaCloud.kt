package com.xavieros.companion.alibaba

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Xavier on Alibaba Cloud Model Studio (international, Singapore region):
 *  - QwenBrain: chat with Qwen4-Max, the newest Qwen flagship
 *  - QwenVoice: deep narrator voice from Qwen-Audio-TTS 3.1, streamed and
 *    mastered on the phone by VoiceMaster
 *
 * No extra libraries: only HttpURLConnection, org.json and AudioTrack, which
 * every Android phone already has. Needs the INTERNET permission.
 * Every call blocks, so run it off the main thread (Dispatchers.IO or a worker thread).
 */

/** The words that steer the voice. Edit freely; keep it in English, under about 200 characters. */
const val DEEP_VOICE_INSTRUCTION =
    "Speak English in a deep, low, warm and resonant voice, calm and confident, " +
        "at a slow, steady pace, like a professional narrator recording in a studio."

data class AlibabaConfig(
    /** Your Model Studio API key, made in the Singapore region. Never put it in source code. */
    val apiKey: String,
    /** Your workspace ID, from Workspace Details in the Model Studio console. */
    val workspaceId: String,
    val region: String = "ap-southeast-1",
    val chatModel: String = "qwen4-max",
    val ttsModel: String = "qwen-audio-3.1-tts-flash",
    /** A system voice, or later the voice_id of a voice you clone. */
    val voice: String = "Brian_v3.1",
    val voiceInstruction: String = DEEP_VOICE_INSTRUCTION,
    val sampleRate: Int = 24000,
) {
    val host: String get() = "https://$workspaceId.$region.maas.aliyuncs.com"
    val isReady: Boolean get() = apiKey.isNotBlank() && workspaceId.isNotBlank()

    companion object {
        const val PREFS = "xavier_alibaba"

        /** Reads settings that the user typed into the app, kept only on the phone. */
        fun fromPrefs(context: Context): AlibabaConfig {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val d = AlibabaConfig("", "")
            return AlibabaConfig(
                apiKey = p.getString("api_key", "") ?: "",
                workspaceId = p.getString("workspace_id", "") ?: "",
                chatModel = p.getString("chat_model", d.chatModel) ?: d.chatModel,
                ttsModel = p.getString("tts_model", d.ttsModel) ?: d.ttsModel,
                voice = p.getString("voice", d.voice) ?: d.voice,
                voiceInstruction = p.getString("voice_instruction", d.voiceInstruction) ?: d.voiceInstruction,
            )
        }

        fun save(context: Context, apiKey: String, workspaceId: String, voice: String? = null) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
                putString("api_key", apiKey.trim())
                putString("workspace_id", workspaceId.trim())
                if (voice != null) putString("voice", voice.trim())
            }.apply()
        }
    }
}

class AlibabaException(message: String) : Exception(message)

private fun openPost(url: String, cfg: AlibabaConfig, sse: Boolean): HttpURLConnection {
    if (!cfg.isReady) throw AlibabaException("Add your Alibaba Cloud API key and workspace ID first.")
    return (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        doOutput = true
        connectTimeout = 15_000
        readTimeout = 60_000
        setRequestProperty("Authorization", "Bearer ${cfg.apiKey}")
        setRequestProperty("Content-Type", "application/json")
        if (sse) {
            setRequestProperty("Accept", "text/event-stream")
            setRequestProperty("X-DashScope-SSE", "enable")
        }
    }
}

private fun HttpURLConnection.send(body: JSONObject) {
    outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
    if (responseCode !in 200..299) {
        val err = (errorStream ?: inputStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        disconnect()
        throw AlibabaException(explain(responseCode, err))
    }
}

private fun explain(code: Int, body: String): String {
    val msg = runCatching { JSONObject(body).let { it.optString("message", it.optJSONObject("error")?.optString("message") ?: body) } }
        .getOrDefault(body)
    return when (code) {
        401 -> "Alibaba Cloud rejected the key (401). Check that the key and workspace are both from the Singapore region. $msg"
        403 -> "This model isn't enabled for your account yet (403). Turn it on in Model Studio. $msg"
        429 -> "Too many requests or free quota used up (429). $msg"
        else -> "Alibaba Cloud error $code: $msg"
    }
}

/** Reads a server-sent-event stream and hands each JSON "data:" payload to [onData]. */
private fun HttpURLConnection.readSse(stop: AtomicBoolean? = null, onData: (JSONObject) -> Unit) {
    BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
        while (stop?.get() != true) {
            val line = reader.readLine() ?: break
            if (!line.startsWith("data:")) continue
            val payload = line.substring(5).trim()
            if (payload.isEmpty() || payload == "[DONE]") continue
            val json = JSONObject(payload)
            if (json.has("code") && json.optString("code").isNotEmpty() && !json.has("output")) {
                throw AlibabaException("Alibaba Cloud error ${json.optString("code")}: ${json.optString("message")}")
            }
            onData(json)
        }
    }
}

/** Qwen4-Max through Model Studio's OpenAI-compatible chat endpoint. */
class QwenBrain(private val cfg: AlibabaConfig) {
    data class Msg(val role: String, val content: String)

    private fun body(messages: List<Msg>, stream: Boolean) = JSONObject().apply {
        put("model", cfg.chatModel)
        put("stream", stream)
        put("messages", JSONArray().apply {
            messages.forEach { put(JSONObject().put("role", it.role).put("content", it.content)) }
        })
    }

    /** One full reply. */
    fun chat(messages: List<Msg>): String {
        val conn = openPost("${cfg.host}/compatible-mode/v1/chat/completions", cfg, sse = false)
        try {
            conn.send(body(messages, stream = false))
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            return json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content")
        } finally { conn.disconnect() }
    }

    /** Streams the reply word by word into [onDelta], then returns the whole text. */
    fun chatStream(messages: List<Msg>, onDelta: (String) -> Unit): String {
        val conn = openPost("${cfg.host}/compatible-mode/v1/chat/completions", cfg, sse = true)
        val out = StringBuilder()
        try {
            conn.send(body(messages, stream = true))
            conn.readSse { json ->
                val choices = json.optJSONArray("choices") ?: return@readSse
                if (choices.length() == 0) return@readSse
                val delta = choices.getJSONObject(0).optJSONObject("delta")?.optString("content").orEmpty()
                if (delta.isNotEmpty()) { out.append(delta); onDelta(delta) }
            }
        } finally { conn.disconnect() }
        return out.toString()
    }
}

/**
 * Speaks text in the deep voice. Audio arrives as streamed 16-bit mono PCM,
 * goes through VoiceMaster, and plays as it arrives. [onLevel] gets 0..1
 * loudness per chunk, for the face's mouth.
 */
class QwenVoice(private val cfg: AlibabaConfig) {
    private val master = VoiceMaster(cfg.sampleRate)
    private val stopFlag = AtomicBoolean(false)
    @Volatile private var track: AudioTrack? = null

    /** Lets you tune the polish: depth 0..6 dB, presence 0..4 dB. */
    fun setTone(depthDb: Double, presenceDb: Double) {
        master.depthDb = depthDb; master.presenceDb = presenceDb; master.rebuild()
    }

    fun speak(text: String, onLevel: ((Float) -> Unit)? = null) {
        if (text.isBlank()) return
        stopFlag.set(false)
        master.reset()
        val body = JSONObject().apply {
            put("model", cfg.ttsModel)
            put("input", JSONObject().apply {
                put("text", text)
                put("voice", cfg.voice)
                put("format", "pcm")
                put("sample_rate", cfg.sampleRate)
                if (cfg.voiceInstruction.isNotBlank()) put("instruction", cfg.voiceInstruction)
            })
        }
        val conn = openPost("${cfg.host}/api/v1/services/audio/tts/SpeechSynthesizer", cfg, sse = true)
        val player = newTrack().also { track = it }
        try {
            conn.send(body)
            player.play()
            var carry: Byte? = null
            conn.readSse(stopFlag) { json ->
                val b64 = json.optJSONObject("output")?.optJSONObject("audio")?.optString("data").orEmpty()
                if (b64.isEmpty()) return@readSse
                var bytes = Base64.decode(b64, Base64.DEFAULT)
                carry?.let { bytes = byteArrayOf(it) + bytes; carry = null }
                if (bytes.size % 2 == 1) { carry = bytes.last(); bytes = bytes.copyOf(bytes.size - 1) }
                val samples = ShortArray(bytes.size / 2) { i ->
                    ((bytes[2 * i].toInt() and 0xFF) or (bytes[2 * i + 1].toInt() shl 8)).toShort()
                }
                val level = master.process(samples)
                onLevel?.invoke(level)
                player.write(samples, 0, samples.size)
            }
        } finally {
            conn.disconnect()
            onLevel?.invoke(0f)
            runCatching { if (!stopFlag.get()) player.stop() }
            player.release()
            track = null
        }
    }

    /** Stops speaking at once, for barge-in. Safe from any thread. */
    fun stop() {
        stopFlag.set(true)
        track?.let { runCatching { it.pause(); it.flush() } }
    }

    private fun newTrack(): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            cfg.sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
        )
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
                    .setSampleRate(cfg.sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minBuf * 4, cfg.sampleRate)) // about half a second
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }
}
