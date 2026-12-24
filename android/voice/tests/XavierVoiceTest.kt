import android.content.Context
import android.content.pm.ApplicationInfo
import android.media.AudioTrack
import com.xavieros.companion.alibaba.AlibabaConfig
import com.xavieros.companion.zonos.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

var failed = 0
fun check(ok: Boolean, what: String) { println((if (ok) "PASS " else "FAIL ") + what); if (!ok) failed++ }

fun wav16(rate: Int, channels: Int, seconds: Double): ByteArray {
    val frames = (rate * seconds).toInt()
    val data = ByteBuffer.allocate(frames * channels * 2).order(ByteOrder.LITTLE_ENDIAN)
    for (i in 0 until frames) repeat(channels) { data.putShort((8000 * sin(2 * PI * 200 * i / rate)).toInt().toShort()) }
    val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    h.put("RIFF".toByteArray()); h.putInt(36 + data.capacity()); h.put("WAVE".toByteArray())
    h.put("fmt ".toByteArray()); h.putInt(16); h.putShort(1); h.putShort(channels.toShort()); h.putInt(rate)
    h.putInt(rate * channels * 2); h.putShort((channels * 2).toShort()); h.putShort(16)
    h.put("data".toByteArray()); h.putInt(data.capacity())
    return h.array() + data.array()
}

fun main() {
    val root = File("/tmp/xavier-test").apply { deleteRecursively(); mkdirs() }
    val ai = ApplicationInfo().apply { nativeLibraryDir = "/home/user/kt/test/nativelib" }
    val ctx = Context(File(root, "files").apply { mkdirs() }, File(root, "cache").apply { mkdirs() }, ai)
    File("/tmp/fake_zonos3_requests.jsonl").delete()

    // 1. .npy writer and checker
    val emb = Zonos3Clone.npyFloat32(FloatArray(192) { it * 0.1f })
    check((emb.size - 192 * 4) % 64 == 0, "npy header is padded to 64 bytes like NumPy's")
    Zonos3Clone.checkEmbedding(emb); check(true, "a 192-number embedding passes the check")
    check(runCatching { Zonos3Clone.checkEmbedding(Zonos3Clone.npyFloat32(FloatArray(100))) }.isFailure, "a wrong-shape embedding is refused")

    // 2. WAV reading and resampling
    val st = Zonos3Clone.readWav(wav16(22050, 2, 2.0))
    check(abs(st.size - 88200) <= 2, "22.05 kHz stereo WAV becomes 44.1 kHz mono (${st.size} samples)")
    check(abs(st.maxOrNull()!! - 8000 / 32768f) < 0.01f, "WAV level kept (${st.maxOrNull()})")
    check(runCatching { Zonos3Clone.readWav(ByteArray(100)) }.isFailure, "a non-WAV file is refused")

    // 3. Model download with resume (a local stand-in for Hugging Face)
    val hf = File(root, "hf").apply { mkdirs() }
    for (n in listOf(Zonos3Files.BACKBONE, Zonos3Files.DECODER, Zonos3Files.SPEAKER_ENCODER))
        File(hf, n).writeBytes("GGUF".toByteArray() + ByteArray(300_000) { (it % 251).toByte() })
    val srv = ProcessBuilder("python3", "-I", "/home/user/kt/test/range_server.py", hf.path, "18733").inheritIO().start()
    Thread.sleep(800)
    // a half-finished earlier download of the backbone, to resume
    File(Zonos3Files.dir(ctx), Zonos3Files.BACKBONE + ".part").writeBytes(File(hf, Zonos3Files.BACKBONE).readBytes().copyOf(120_000))
    val seen = mutableListOf<String>()
    Zonos3Files.download(ctx, Zonos3Files.REQUIRED + Zonos3Files.FOR_CLONING, "http://127.0.0.1:18733/", AtomicBoolean(false)) { n, _, _ -> seen += n }
    srv.destroy()
    check(Zonos3Files.hasRequired(ctx) && Zonos3Files.hasSpeakerEncoder(ctx), "all three model files downloaded")
    check(File(Zonos3Files.dir(ctx), Zonos3Files.BACKBONE).readBytes().contentEquals(File(hf, Zonos3Files.BACKBONE).readBytes()), "resumed backbone is byte-identical")

    // 4. Cloning: the real spk-encoder-cli must accept the clip Kotlin writes
    val voice = Zonos3Clone.fromWav(ctx, File(root, "clip.wav").apply { writeBytes(wav16(48000, 1, 8.0)) })
    val realOut = File("/tmp/real_spk_output.txt").readText()
    check(!realOut.contains("PCM NPY") && !realOut.contains("reference must"), "real spk-encoder-cli read the clip (${realOut.lines().firstOrNull { it.isNotBlank() }})")
    check(voice.isFile && Zonos3Files.voice(ctx) != null, "voice saved as xavier-voice.npy")
    check(runCatching { Zonos3Clone.fromSamples(ctx, FloatArray(44100)) }.isFailure, "a 1 s clip is refused")

    // 5. Speaking through the on-phone engine
    val xv = XavierVoice(ctx)
    check(xv.engine.isInstalled, "engine counts as installed")
    var maxLevel = 0f
    val t0 = System.currentTimeMillis()
    xv.speak("Kia ora, I'm Xavier. \"Quotes\" and\nnew lines are fine.") { maxLevel = maxOf(maxLevel, it) }
    println("  (first reply incl. engine start: ${System.currentTimeMillis() - t0} ms)")
    check(xv.lastUsed == "zonos3", "Zonos3 spoke")
    check(AudioTrack.lastRate == 44100, "played at 44.1 kHz")
    check(AudioTrack.written.size == 44100, "every sample arrived though floats were split across chunks (${AudioTrack.written.size})")
    val peak = AudioTrack.written.maxOf { abs(it.toInt()) }
    check(peak in 8000..32767, "audio is loud and not clipped (peak $peak)")
    check(maxLevel > 0.05f, "lip-sync levels came through ($maxLevel)")
    val req = File("/tmp/fake_zonos3_requests.jsonl").readLines().first().replace(": ", ":").replace(", ", ",")
    check(req.contains("\"speaker_embedding_base64\"") && req.contains("\"speaker_mode\":\"embedding\""), "request carries Xavier's voice")
    check(req.contains("\"seed\":7") && req.contains("\"language\":\"en_us\""), "request has the fixed seed and language")

    // 6. Barge-in
    AudioTrack.written.clear()
    val th = Thread { runCatching { xv.speak("A longer reply") } }
    th.start(); xv.stop(); th.join(5000)
    check(!th.isAlive, "stop() ends speaking")

    // 7. Fallback: the engine fails, Alibaba speaks the same words; after two failures Zonos3 is skipped
    ctx.getSharedPreferences(AlibabaConfig::class.simpleName ?: "", 0)
    ctx.getSharedPreferences("xavier_alibaba", 0).edit().putString("api_key", "k").putString("workspace_id", "w").apply()
    xv.speak("FAIL"); check(xv.lastUsed == "alibaba" && AlibabaConfig.spoken.last() == "FAIL", "falls back to Alibaba when the on-phone voice errors")
    xv.speak("FAIL"); val before = File("/tmp/fake_zonos3_requests.jsonl").readLines().size
    xv.speak("Hello again"); val after = File("/tmp/fake_zonos3_requests.jsonl").readLines().size
    check(xv.lastUsed == "alibaba" && before == after, "after two failures the on-phone voice is skipped")
    xv.restart(); xv.speak("Back on the phone"); check(xv.lastUsed == "zonos3", "restart() brings the on-phone voice back")

    // 8. Shutdown
    val url = xv.engine.baseUrl
    xv.shutdown()
    check(!xv.engine.isRunning, "engine stopped")
    check(runCatching { java.net.URL("$url/v2/capabilities").openConnection().apply { connectTimeout = 500 }.getInputStream() }.isFailure, "engine port closed")

    println(if (failed == 0) "ALL PASSED" else "$failed FAILED")
    if (failed > 0) kotlin.system.exitProcess(1)
}
