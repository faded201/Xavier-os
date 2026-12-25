package com.xavieros.companion.zonos

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The ZONOS3-Mini model files Xavier keeps on the phone, in filesDir/zonos3/.
 *
 * They are too big for the APK (the backbone alone is 0.66 GB), so the app downloads them once from Zyphra's
 * Hugging Face page, on Wi-Fi, with resume. Weights are Apache 2.0 (Zyphra's model card).
 *
 *   backbone-ptq.gguf   0.66 GB  the voice model (Q4_0 experts, Q8_0 mixers), required
 *   zac-keep2.gguf               the decoder that turns codes into 44.1 kHz audio, required
 *   spk-encoder.gguf             only needed to make Xavier's voice from a clip (cloning); delete it after
 *
 * Every call here blocks, so run it off the main thread. Needs the INTERNET permission.
 */
object Zonos3Files {
    const val BASE_URL = "https://huggingface.co/Zyphra/ZONOS3-Mini/resolve/main/gguf/"
    const val BACKBONE = "backbone-ptq.gguf"
    const val DECODER = "zac-keep2.gguf"
    const val SPEAKER_ENCODER = "spk-encoder.gguf"
    /** Xavier's voice: a 192-number speaker embedding (.npy) made by Zonos3Clone. */
    const val VOICE = "xavier-voice.npy"

    val REQUIRED = listOf(BACKBONE, DECODER)
    val FOR_CLONING = listOf(SPEAKER_ENCODER)

    fun dir(context: Context): File = File(context.filesDir, "zonos3").apply { mkdirs() }
    fun file(context: Context, name: String) = File(dir(context), name)

    fun hasRequired(context: Context) = REQUIRED.all { isGguf(file(context, it)) }
    fun hasSpeakerEncoder(context: Context) = isGguf(file(context, SPEAKER_ENCODER))
    /** The saved voice for [id] from the voice picker; "" is Xavier's own. Null when it hasn't been made yet. */
    fun voice(context: Context, id: String = ""): File? =
        file(context, voiceName(id)).takeIf { it.isFile && it.length() > 128 }

    fun voiceName(id: String): String {
        require(id.isEmpty() || Regex("[A-Za-z0-9_-]{1,32}").matches(id)) { "bad voice id" }
        return if (id.isEmpty()) VOICE else "voice-$id.npy"
    }

    /** True when [f] exists and starts with the GGUF magic bytes. */
    fun isGguf(f: File): Boolean {
        if (!f.isFile || f.length() < 16) return false
        return RandomAccessFile(f, "r").use { raf ->
            val m = ByteArray(4); raf.readFully(m); String(m, Charsets.US_ASCII) == "GGUF"
        }
    }

    /**
     * Downloads [names] (default: the two required files) into filesDir/zonos3/. A cut connection resumes where it
     * stopped next time. [onProgress] gets (file name, bytes so far, total bytes or -1). Set [cancel] to stop.
     */
    fun download(
        context: Context,
        names: List<String> = REQUIRED,
        baseUrl: String = BASE_URL,
        cancel: AtomicBoolean = AtomicBoolean(false),
        onProgress: ((String, Long, Long) -> Unit)? = null,
    ) {
        for (name in names) {
            val dest = file(context, name)
            if (isGguf(dest)) continue
            val part = File(dest.path + ".part")
            downloadOne(URL(baseUrl + name), part, cancel) { done, total -> onProgress?.invoke(name, done, total) }
            if (cancel.get()) return
            if (!isGguf(part)) { part.delete(); throw Zonos3Exception("$name didn't download correctly. Try again.") }
            if (!part.renameTo(dest)) throw Zonos3Exception("Couldn't save $name.")
        }
    }

    private fun downloadOne(url: URL, part: File, cancel: AtomicBoolean, onProgress: (Long, Long) -> Unit) {
        var have = if (part.isFile) part.length() else 0L
        val c = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000; readTimeout = 60_000
            instanceFollowRedirects = true           // Hugging Face redirects to its file CDN
            if (have > 0) setRequestProperty("Range", "bytes=$have-")
        }
        try {
            val code = c.responseCode
            if (code == 200) have = 0L                               // server ignored Range: start over
            else if (code != 206) throw Zonos3Exception("Download failed ($code) for ${url.path.substringAfterLast('/')}.")
            val total = c.getHeaderField("Content-Length")?.toLongOrNull()?.let { it + have } ?: -1L
            c.inputStream.use { input ->
                RandomAccessFile(part, "rw").use { out ->
                    out.setLength(have); out.seek(have)
                    val buf = ByteArray(1 shl 16)
                    var done = have
                    var lastReport = 0L
                    while (!cancel.get()) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (done - lastReport > (4 shl 20)) { onProgress(done, total); lastReport = done }
                    }
                    onProgress(done, total)
                }
            }
        } finally {
            c.disconnect()
        }
    }
}

class Zonos3Exception(message: String) : Exception(message)
