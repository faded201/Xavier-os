@file:Suppress("unused", "UNUSED_PARAMETER")
package android.media
class MediaPlayer { private var done: ((MediaPlayer) -> Unit)? = null; private var path = ""
  fun setDataSource(p: String) { path = p }; fun setOnCompletionListener(f: (MediaPlayer) -> Unit) { done = f }
  fun prepare() { check(java.io.File(path).length() > 1000) }; fun start() { playing = path; current = this }
  fun release() { playing = "" }; fun finish() { done?.invoke(this) }
  companion object { var playing = ""; var current: MediaPlayer? = null } }
