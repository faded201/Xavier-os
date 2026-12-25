package com.xavieros.companion.voices

import android.app.Activity
import android.app.AlertDialog
import android.media.MediaPlayer
import android.text.util.Linkify
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView

/**
 * The voice list for the app's settings: choose a voice, hear a sample, and see who to thank for it.
 * Plain Android views, so it needs no extra library.
 *
 *     voiceButton.setOnClickListener { VoicePicker(this).show { voice.restart() } }
 *
 * The choice is saved at once. XavierVoice reads it before every reply, so the next reply uses the new voice.
 */
class VoicePicker(private val activity: Activity) {
    private val pack = VoicePack.load(activity)
    private var player: MediaPlayer? = null
    private var playing: Button? = null

    fun show(onChanged: (String) -> Unit = {}) {
        AlertDialog.Builder(activity)
            .setTitle("Choose a voice")
            .setView(ScrollView(activity).apply { addView(content(onChanged)) })
            .setPositiveButton("Done", null)
            .setOnDismissListener { stop() }
            .show()
    }

    private fun content(onChanged: (String) -> Unit): LinearLayout {
        val density = activity.resources.displayMetrics.density
        fun dp(n: Int) = (n * density).toInt()
        val saved = VoiceChoice.get(activity)
        val box = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), dp(8)) }
        val group = RadioGroup(activity)

        fun choice(id: String, label: String) = RadioButton(activity).apply {
            this.id = android.view.View.generateViewId()      // RadioGroup keeps one ticked by view id
            text = label
            minHeight = dp(48)
            tag = id
            group.addView(this)
        }
        val own = choice("", "Xavier's own voice")
        val buttons = mutableListOf(own)
        for (voice in pack.voices) {
            buttons += choice(voice.id, "${voice.name}\n${voice.about}")
            group.addView(Button(activity).apply {
                text = PLAY
                contentDescription = "Play sample of ${voice.name}"
                setOnClickListener { toggle(voice, this) }
            })
        }
        group.check((buttons.firstOrNull { it.tag == saved } ?: own).id)
        group.setOnCheckedChangeListener { _, viewId ->
            val id = buttons.firstOrNull { it.id == viewId }?.tag as? String ?: return@setOnCheckedChangeListener
            VoiceChoice.set(activity, id)
            onChanged(id)
        }
        box.addView(group)
        box.addView(TextView(activity).apply { text = "Voice credits"; textSize = 16f; setPadding(0, dp(16), 0, dp(4)) })
        for (credit in pack.credits) {
            box.addView(TextView(activity).apply { autoLinkMask = Linkify.WEB_URLS; textSize = 13f; text = credit.toString() })
        }
        return box
    }

    /** Plays the original recording the voice is made from, so it works with no server and no internet. */
    private fun toggle(voice: PackVoice, button: Button) {
        val again = playing === button
        stop()
        if (again) return
        val p = MediaPlayer()
        try {
            p.setDataSource(VoicePack.clipFile(activity, voice).path)
            p.setOnCompletionListener { stop() }
            p.prepare()
            p.start()
            player = p; playing = button
            button.text = "Stop"
        } catch (e: Exception) {
            p.release()
            button.text = "Couldn't play"
        }
    }

    private fun stop() {
        player?.release(); player = null
        playing?.text = PLAY; playing = null
    }

    private companion object { const val PLAY = "Play sample" }
}
