@file:Suppress("unused", "UNUSED_PARAMETER")
package android.view
import android.content.Context
open class View(c: Context) { var id = 0; var tag: Any? = null; var contentDescription: CharSequence = ""
  private var click: ((View) -> Unit)? = null
  fun setPadding(a: Int, b: Int, c: Int, d: Int) {}
  fun setOnClickListener(f: (View) -> Unit) { click = f }; fun performClick() { click?.invoke(this) }
  companion object { private var next = 1; @JvmStatic fun generateViewId() = next++ } }
