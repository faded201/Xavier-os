package android.util
object Base64 { const val NO_WRAP = 2
  @JvmStatic fun encodeToString(b: ByteArray, f: Int): String = java.util.Base64.getEncoder().encodeToString(b) }
object Log { @JvmStatic fun w(t: String, m: String, e: Throwable? = null): Int { System.err.println("W/$t: $m ${e?.message}"); return 0 } }
