@file:Suppress("unused", "UNUSED_PARAMETER")
package android.media
class AudioFormat { companion object { const val CHANNEL_OUT_MONO = 4; const val ENCODING_PCM_16BIT = 2 }
  class Builder { var r = 0; fun setEncoding(e: Int) = this; fun setSampleRate(x: Int) = this.also { r = x }
    fun setChannelMask(m: Int) = this; fun build() = Fmt(r) } }
class AudioAttributes { companion object { const val USAGE_ASSISTANT = 16; const val CONTENT_TYPE_SPEECH = 1 }
  class Builder { fun setUsage(u: Int) = this; fun setContentType(c: Int) = this; fun build() = AudioAttributes() } }
class AudioTrack(val rate: Int) {
  companion object { const val MODE_STREAM = 1; val written = java.util.Collections.synchronizedList(mutableListOf<Short>()); var lastRate = 0
    @JvmStatic fun getMinBufferSize(r: Int, c: Int, e: Int) = 4096 }
  fun play() {}; fun stop() {}; fun pause() {}; fun flush() {}; fun release() {}
  fun write(s: ShortArray, off: Int, n: Int): Int { for (i in off until off + n) written.add(s[i]); return n }
  class Builder { var r = 0
    fun setAudioAttributes(a: AudioAttributes) = this
    fun setAudioFormat(f: Fmt) = this.also { r = f.rate }
    fun setBufferSizeInBytes(b: Int) = this; fun setTransferMode(m: Int) = this
    fun build() = AudioTrack(r).also { lastRate = r } }
}
class Fmt(val rate: Int)
