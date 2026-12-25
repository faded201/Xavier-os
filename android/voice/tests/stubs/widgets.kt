@file:Suppress("unused", "UNUSED_PARAMETER")
package android.widget
import android.content.Context
import android.view.View
open class ViewGroup(c: Context) : View(c) { val children = mutableListOf<View>(); fun addView(v: View) { children += v }
  fun all(): List<View> = children.flatMap { listOf(it) + ((it as? ViewGroup)?.all() ?: emptyList()) } }
class ScrollView(c: Context) : ViewGroup(c)
open class LinearLayout(c: Context) : ViewGroup(c) { var orientation = 0; companion object { const val VERTICAL = 1 } }
class RadioGroup(c: Context) : LinearLayout(c) { var checked = -1; private var l: ((RadioGroup, Int) -> Unit)? = null
  fun check(id: Int) { checked = id; l?.invoke(this, id) }
  fun setOnCheckedChangeListener(f: (RadioGroup, Int) -> Unit) { l = f } }
open class TextView(c: Context) : View(c) { var text: CharSequence = ""; var textSize = 0f; var autoLinkMask = 0; var minHeight = 0 }
open class Button(c: Context) : TextView(c)
class RadioButton(c: Context) : Button(c)
