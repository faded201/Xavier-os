// Stand-ins for the Android screen classes VoicePicker uses. They keep what was put on screen, so a test can press it.
@file:Suppress("unused", "UNUSED_PARAMETER")
package android.app
import android.content.Context
import android.view.View
class DisplayMetrics { @JvmField var density = 2f }
class Resources { val displayMetrics = DisplayMetrics() }
class Activity(c: Context) : Context(c.filesDir, c.cacheDir, c.applicationInfo) { init { assets = c.assets }; val resources = Resources() }
class AlertDialog { class Builder(a: Activity) {
  private var dismiss: (() -> Unit)? = null
  fun setTitle(t: String) = this
  fun setView(v: View) = this.also { shown = v }
  fun setPositiveButton(t: String, l: Any?) = this
  fun setOnDismissListener(l: (Any?) -> Unit) = this.also { dismiss = { l(null) } }
  fun show(): AlertDialog { close = dismiss; return AlertDialog() } }
  companion object { var shown: View? = null; var close: (() -> Unit)? = null } }
