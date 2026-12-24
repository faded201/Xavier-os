package org.json
class JSONObject(src: String? = null) {
  private val m = linkedMapOf<String, Any>()
  init { if (src != null) Regex("\"(\\w+)\"\\s*:\\s*(\\d+)").findAll(src).forEach { m[it.groupValues[1]] = it.groupValues[2].toInt() } }
  fun put(k: String, v: Any): JSONObject { m[k] = v; return this }
  fun optInt(k: String, d: Int) = (m[k] as? Int) ?: d
  override fun toString() = m.entries.joinToString(",", "{", "}") { (k, v) -> "\"$k\":" + if (v is String) "\"$v\"" else v.toString() }
}
