import android.app.Activity
import android.app.AlertDialog
import android.content.AssetManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.media.MediaPlayer
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.ViewGroup
import com.xavieros.companion.alibaba.AlibabaConfig
import com.xavieros.companion.alibaba.CosyVoiceConfig
import com.xavieros.companion.alibaba.CosyVoiceVoice
import com.xavieros.companion.voices.*
import com.xavieros.companion.zonos.*
import org.json.JSONObject
import java.io.File
import java.util.Base64

var failed = 0
fun check(ok: Boolean, what: String) { println((if (ok) "PASS " else "FAIL ") + what); if (!ok) failed++ }

/** Args: a scratch folder, the folder holding voices/, and the folder with the stand-in engine programs. */
fun main(args: Array<String>) {
    val root = File(args[0]); val requests = File(root, "zonos.jsonl")
    val ctx = Context(File(root, "files").apply { mkdirs() }, File(root, "cache").apply { mkdirs() },
        ApplicationInfo().apply { nativeLibraryDir = args[2] }).apply { assets = AssetManager(File(args[1])) }

    // 1. The list
    val pack = VoicePack.load(ctx)
    check(pack.voices.map { it.id } == listOf("p225", "p227", "p228"), "the app lists p225, p227 and p228")
    check(pack.credits.size == 1 && "CC BY 4.0" in pack.credits[0].toString() && "Yamagishi" in pack.credits[0].toString(), "one credit covers the three")
    check(VoiceChoice.get(ctx) == "", "Xavier's own voice is the choice until someone picks")

    // 2. The picker
    val screen = Activity(ctx); screen.prefs.clear(); var told = ""
    VoicePicker(screen).show { told = it }
    val views = (AlertDialog.shown as ViewGroup).all()
    val radios = views.filterIsInstance<RadioButton>(); val group = views.filterIsInstance<RadioGroup>().single()
    check(radios.map { it.tag } == listOf("", "p225", "p227", "p228"), "the picker shows Xavier's own voice and the three others")
    check(group.checked == radios[0].id, "the current choice is ticked")
    check(views.filterIsInstance<TextView>().any { "Voice credits" == it.text } && views.filterIsInstance<TextView>().any { "Yamagishi" in it.text }, "credits are on the screen")
    group.check(radios[2].id)
    check(told == "p227" && VoiceChoice.get(screen) == "p227", "picking p227 saves it")
    val samples = views.filterIsInstance<Button>().filter { it.text == "Play sample" }
    check(samples.size == 3, "each voice has a sample button")
    samples[0].performClick(); check(MediaPlayer.playing.endsWith("p225.wav") && samples[0].text == "Stop", "the p225 sample plays")
    samples[1].performClick(); check(MediaPlayer.playing.endsWith("p227.wav") && samples[0].text == "Play sample", "another sample stops the first")
    MediaPlayer.current!!.finish(); check(samples[1].text == "Play sample", "the button resets when a sample ends")
    samples[2].performClick(); AlertDialog.close!!(); check(MediaPlayer.playing == "", "closing the picker stops the sample")
    VoicePicker(screen).show()
    val again = (AlertDialog.shown as ViewGroup).all()
    check(again.filterIsInstance<RadioGroup>().single().checked == again.filterIsInstance<RadioButton>()[2].id, "p227 is still ticked when it opens again")

    // 3. The server is asked for the picked voice by name
    CosyVoiceConfig.save(ctx, "https://example.com", "a-long-enough-key"); VoiceChoice.set(ctx, "p228")
    check(CosyVoiceConfig.fromPrefs(ctx).voice == "p228", "the server settings carry the picked voice")
    fun asked(voice: String) = JSONObject(CosyVoiceVoice(CosyVoiceConfig("https://example.com", "a-long-enough-key", voice = voice)).requestJson("Hi"))
    check(asked("p228").getString("voice") == "p228" && !asked("").has("voice"), "p228 is sent by name, and Xavier's own voice sends none")
    CosyVoiceConfig.save(ctx, "", "")

    // 4. On the phone: the picked voice is copied from its clip once, and each voice keeps its own copy
    for (n in listOf(Zonos3Files.BACKBONE, Zonos3Files.DECODER)) Zonos3Files.file(ctx, n).writeBytes("GGUF".toByteArray() + ByteArray(64))
    val own = Zonos3Files.file(ctx, Zonos3Files.VOICE).apply { writeBytes(Zonos3Clone.npyFloat32(FloatArray(192) { 0.5f })) }
    ctx.getSharedPreferences("xavier_alibaba", 0).edit().apply { putString("api_key", ""); putString("workspace_id", "") }.apply()
    val xv = XavierVoice(ctx)
    fun lastVoice() = Base64.getDecoder().decode(JSONObject(requests.readLines().last()).getString("speaker_embedding_base64"))
    xv.speak("One"); check(xv.lastUsed == "zonos3" && lastVoice().contentEquals(own.readBytes()), "no cloning file and no server: Xavier's own on-phone voice still speaks")
    Zonos3Files.file(ctx, Zonos3Files.SPEAKER_ENCODER).writeBytes("GGUF".toByteArray() + ByteArray(64))
    xv.speak("Two"); val p228 = Zonos3Files.voice(ctx, "p228")
    check(p228 != null && lastVoice().contentEquals(p228.readBytes()), "with it, p228 is copied and speaks")
    val made = p228!!.lastModified(); Thread.sleep(20); xv.speak("Three"); check(p228.lastModified() == made, "the copy is made only once")
    VoiceChoice.set(ctx, "p225"); xv.speak("Four")
    check(lastVoice().contentEquals(Zonos3Files.voice(ctx, "p225")!!.readBytes()) && !lastVoice().contentEquals(p228.readBytes()), "changing to p225 changes the next reply")
    VoiceChoice.set(ctx, ""); xv.speak("Five"); check(lastVoice().contentEquals(own.readBytes()), "going back to Xavier's own voice works, and it wasn't overwritten")
    VoiceChoice.set(ctx, "gone"); xv.speak("Six"); check(xv.lastUsed == "zonos3", "a voice that was removed doesn't leave Xavier silent")
    check(runCatching { Zonos3Files.voiceName("../x") }.isFailure, "a voice name can't point outside the folder")
    xv.shutdown()

    println(if (failed == 0) "ALL PASSED" else "$failed FAILED")
    if (failed > 0) kotlin.system.exitProcess(1)
}
