package com.xavieros.companion.zonos

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

/**
 * Makes Xavier's voice from a short recording, on the phone, once.
 *
 * ZONOS3-Mini copies a voice from up to 60 s of clear speech by one speaker (10 to 20 s is plenty), with no
 * transcript. Zyphra's speaker encoder turns the clip into 192 numbers (filesDir/zonos3/xavier-voice.npy) that
 * every reply then reuses, so the clip and the encoder file aren't needed afterwards.
 *
 * Use your own voice, or one whose owner agreed. Record a deep, calm clip for a deep, calm Xavier.
 *
 * Needs jniLibs/arm64-v8a/libzonos3spk.so (spk-encoder-cli, from build-android.sh) and spk-encoder.gguf
 * (Zonos3Files.download(context, Zonos3Files.FOR_CLONING)). The engine's own clip reader needs ffmpeg, which
 * phones don't have, so this reads the WAV itself and hands the encoder plain numbers (.npy).
 * Blocks for several seconds: run it off the main thread.
 */
object Zonos3Clone {
    const val RATE = 44100
    const val MAX_SECONDS = 60

    /** From a WAV file (16-bit or float, any rate, mono or stereo). Returns the saved voice file.
     *  [id] is the voice picker's name for it; "" is Xavier's own voice. */
    fun fromWav(context: Context, wav: File, id: String = ""): File = fromSamples(context, readWav(wav.readBytes()), id)

    /** From samples already at 44.1 kHz mono in -1..1, for example straight from AudioRecord. */
    fun fromSamples(context: Context, mono44k: FloatArray, id: String = ""): File {
        if (mono44k.size < RATE * 5) throw Zonos3Exception("The clip is too short. Record at least 5 seconds.")
        val clip = if (mono44k.size > RATE * MAX_SECONDS) mono44k.copyOf(RATE * MAX_SECONDS) else mono44k
        val bin = File(context.applicationInfo.nativeLibraryDir, "libzonos3spk.so")
        if (!bin.canExecute()) throw Zonos3Exception("The voice cloning tool isn't in this build of Xavier.")
        if (!Zonos3Files.hasSpeakerEncoder(context)) throw Zonos3Exception("Download the voice cloning file first.")

        val ref = File(context.cacheDir, "zonos3-ref.npy").apply { writeBytes(npyFloat32(clip)) }
        val out = File(context.cacheDir, "zonos3-voice.npy").apply { delete() }
        val p = ProcessBuilder(
            bin.path, Zonos3Files.file(context, Zonos3Files.SPEAKER_ENCODER).path,
            "--audio", ref.path, out.path, "--cpu",
        ).redirectErrorStream(true).start()
        val log = p.inputStream.bufferedReader().readText()
        if (!p.waitFor(120, TimeUnit.SECONDS)) { p.destroyForcibly(); throw Zonos3Exception("Cloning took too long.") }
        ref.delete()
        if (p.exitValue() != 0 || !out.isFile) throw Zonos3Exception("Cloning failed.\n${log.takeLast(800)}")
        checkEmbedding(out.readBytes())
        val dest = Zonos3Files.file(context, Zonos3Files.voiceName(id))
        out.copyTo(dest, overwrite = true); out.delete()
        return dest
    }

    /** Uses a voice embedding made on a computer (spk-encoder-cli ... voice.npy). */
    fun importEmbedding(context: Context, npy: File): File {
        checkEmbedding(npy.readBytes())
        return npy.copyTo(Zonos3Files.file(context, Zonos3Files.VOICE), overwrite = true)
    }

    // ---- helpers (pure Kotlin, tested on a computer) ----

    /** A NumPy v1.0 .npy holding a float32 vector, as the engine reads it. */
    fun npyFloat32(data: FloatArray): ByteArray {
        var header = "{'descr': '<f4', 'fortran_order': False, 'shape': (${data.size},), }"
        val pad = 64 - (10 + header.length + 1) % 64
        header += " ".repeat(if (pad == 64) 0 else pad) + "\n"
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x93.toByte(), 'N'.code.toByte(), 'U'.code.toByte(), 'M'.code.toByte(),
            'P'.code.toByte(), 'Y'.code.toByte(), 1, 0))
        out.write(header.length and 0xFF); out.write(header.length shr 8)
        out.write(header.toByteArray(Charsets.US_ASCII))
        val bb = ByteBuffer.allocate(data.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        data.forEach { bb.putFloat(it) }
        out.write(bb.array())
        return out.toByteArray()
    }

    /** Throws unless [bytes] is a float32 .npy with 192 numbers (the speaker encoder's output). */
    fun checkEmbedding(bytes: ByteArray) {
        if (bytes.size < 10 || bytes[0] != 0x93.toByte() || String(bytes, 1, 5, Charsets.US_ASCII) != "NUMPY")
            throw Zonos3Exception("That isn't a voice file (.npy).")
        val hlen = (bytes[8].toInt() and 0xFF) or ((bytes[9].toInt() and 0xFF) shl 8)
        val header = String(bytes, 10, hlen, Charsets.US_ASCII)
        if (!header.contains("<f4") || !Regex("\\(\\s*(1\\s*,\\s*)?192\\s*,?\\s*\\)").containsMatchIn(header))
            throw Zonos3Exception("That voice file has the wrong shape (needs 192 numbers).")
    }

    /** Reads a PCM16 or float32 WAV, mixes it to mono and resamples it to 44.1 kHz. */
    fun readWav(b: ByteArray): FloatArray {
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        if (b.size < 44 || String(b, 0, 4, Charsets.US_ASCII) != "RIFF" || String(b, 8, 4, Charsets.US_ASCII) != "WAVE")
            throw Zonos3Exception("Use a WAV recording.")
        var pos = 12
        var fmt = 0; var channels = 0; var rate = 0; var bits = 0
        var dataStart = -1; var dataLen = 0
        while (pos + 8 <= b.size) {
            val id = String(b, pos, 4, Charsets.US_ASCII)
            val len = bb.getInt(pos + 4)
            if (id == "fmt ") {
                fmt = bb.getShort(pos + 8).toInt() and 0xFFFF
                channels = bb.getShort(pos + 10).toInt()
                rate = bb.getInt(pos + 12)
                bits = bb.getShort(pos + 22).toInt()
                if (fmt == 0xFFFE && len >= 26) fmt = bb.getShort(pos + 32).toInt() and 0xFFFF   // extensible
            } else if (id == "data") {
                dataStart = pos + 8; dataLen = minOf(len, b.size - dataStart); break
            }
            pos += 8 + len + (len and 1)
        }
        if (dataStart < 0 || channels < 1 || rate < 8000) throw Zonos3Exception("That WAV file can't be read.")
        val frameBytes = channels * bits / 8
        val frames = dataLen / frameBytes
        val mono = FloatArray(frames)
        for (i in 0 until frames) {
            var sum = 0f
            for (ch in 0 until channels) {
                val at = dataStart + i * frameBytes + ch * bits / 8
                sum += when {
                    fmt == 1 && bits == 16 -> bb.getShort(at) / 32768f
                    fmt == 3 && bits == 32 -> bb.getFloat(at)
                    fmt == 1 && bits == 24 -> (((b[at].toInt() and 0xFF) or ((b[at + 1].toInt() and 0xFF) shl 8) or
                        (b[at + 2].toInt() shl 16)) / 8388608f)
                    else -> throw Zonos3Exception("Use a 16-bit, 24-bit or float WAV.")
                }
            }
            mono[i] = sum / channels
        }
        return resample(mono, rate, RATE)
    }

    /** Linear resampling: plenty for a voice clip that only feeds the speaker encoder. */
    fun resample(x: FloatArray, from: Int, to: Int): FloatArray {
        if (from == to || x.isEmpty()) return x
        val n = (x.size.toLong() * to / from).toInt()
        return FloatArray(n) { i ->
            val t = i.toDouble() * from / to
            val j = t.toInt().coerceAtMost(x.size - 1)
            val k = (j + 1).coerceAtMost(x.size - 1)
            val f = (t - j).toFloat()
            x[j] * (1 - f) + x[k] * f
        }
    }
}
