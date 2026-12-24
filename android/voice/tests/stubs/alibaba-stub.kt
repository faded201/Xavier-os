// Stand-in for AlibabaCloud.kt (QwenVoice), which needs more Android classes. Only what XavierVoice touches.
package com.xavieros.companion.alibaba
import android.content.Context
data class AlibabaConfig(val apiKey: String, val workspaceId: String) {
  val isReady get() = apiKey.isNotBlank() && workspaceId.isNotBlank()
  companion object { fun fromPrefs(c: Context) = c.getSharedPreferences("xavier_alibaba", 0).let { AlibabaConfig(it.getString("api_key", "")!!, it.getString("workspace_id", "")!!) }
    var spoken = mutableListOf<String>() }
}
class QwenVoice(private val cfg: AlibabaConfig) {
  fun speak(text: String, onLevel: ((Float) -> Unit)? = null) { AlibabaConfig.spoken += text; onLevel?.invoke(0.5f) }
  fun stop() {}
}
