// Stand-ins for the few Android classes the Xavier voice code uses, so it compiles and runs on a computer.
@file:Suppress("unused", "UNUSED_PARAMETER")
package android.content
import java.io.File
class SharedPreferences(private val m: MutableMap<String, String> = mutableMapOf()) {
    fun getString(k: String, d: String?): String? = m[k] ?: d
    fun edit() = Editor(m)
    class Editor(private val m: MutableMap<String, String>) {
        fun putString(k: String, v: String): Editor { m[k] = v; return this }
        fun apply() {}
    }
}
open class Context(val filesDir: File, val cacheDir: File, val applicationInfo: android.content.pm.ApplicationInfo) {
    val prefs = mutableMapOf<String, SharedPreferences>()
    /** Set to the folder that stands in for the APK's assets. */
    lateinit var assets: AssetManager
    fun getSharedPreferences(n: String, mode: Int) = prefs.getOrPut(n) { SharedPreferences() }
    companion object { const val MODE_PRIVATE = 0 }
}
class AssetManager(private val root: File) { fun open(path: String): java.io.InputStream = File(root, path).inputStream() }
