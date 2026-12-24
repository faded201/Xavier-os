package com.xavieros.companion.zonos

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URL
import java.security.SecureRandom

/**
 * Runs Zyphra's own ZONOS3-Mini engine (zonos3-server, C++/ggml, no Python) on the phone, as a child process of
 * Xavier, listening only on 127.0.0.1 with a random key. Nothing leaves the phone.
 *
 * The program ships inside the APK as jniLibs/arm64-v8a/libzonos3server.so (built by android-build/build-android.sh).
 * Android only lets an app run programs from its native library folder, which is why it has a .so name, and why
 * the app needs packaging { jniLibs { useLegacyPackaging = true } } so the file is unpacked on install.
 *
 * One engine per app: keep it in your foreground service, start() once (it takes a while to load about 1 GB),
 * and stop() when the service ends. Every call blocks, so run it off the main thread.
 */
class Zonos3Engine(private val context: Context) {
    /** Syntheses at once. Keep 1 on a phone; set 2 only if Zonos3Voice.guidance is above 1 (it needs a twin pass). */
    var batch: Int = 1
    /** Use the phone's GPU through Vulkan. Only works if the engine was built with --vulkan. */
    var useGpu: Boolean = false

    @Volatile private var process: Process? = null
    @Volatile var baseUrl: String = ""; private set
    @Volatile var token: String = ""; private set
    private val log = ArrayDeque<String>()

    val binary: File get() = File(context.applicationInfo.nativeLibraryDir, "libzonos3server.so")

    /** True when the program is in the APK and the model files are downloaded. */
    val isInstalled: Boolean get() = binary.canExecute() && Zonos3Files.hasRequired(context)
    val isRunning: Boolean get() = process?.isAlive == true && baseUrl.isNotEmpty()

    /** The last lines the engine printed, for an error message or a bug report. */
    fun recentLog(): String = synchronized(log) { log.joinToString("\n") }

    /** Starts the engine if it isn't running and waits until it answers. Returns its address. */
    @Synchronized
    fun start(timeoutMs: Long = 180_000): String {
        if (isRunning) return baseUrl
        if (!binary.canExecute()) throw Zonos3Exception("The ZONOS3 engine isn't in this build of Xavier.")
        if (!Zonos3Files.hasRequired(context)) throw Zonos3Exception("Download Xavier's on-phone voice first.")

        val port = ServerSocket(0).use { it.localPort }
        val key = ByteArray(24).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        val dir = Zonos3Files.dir(context)
        val cmd = mutableListOf(
            binary.path, File(dir, Zonos3Files.BACKBONE).path,
            "--host", "127.0.0.1", "--port", port.toString(),
            if (useGpu) "--gpu" else "--cpu",
            "--batch", batch.toString(),   // one voice at a time keeps memory low on a phone
            "--zac-threads", "1",
        )
        val pb = ProcessBuilder(cmd).directory(dir).redirectErrorStream(true)
        pb.environment().apply {
            put("ZONOS3_ACCESS_TOKEN", key)        // only Xavier, which knows the key, can use the engine
            put("ZAC_THREADS", "2")              // decoder threads; the voice model uses ggml's default of 4
            put("HOME", dir.path)
            put("TMPDIR", context.cacheDir.path)
        }
        val p = pb.start()
        process = p
        Thread({ drain(p) }, "zonos3-log").apply { isDaemon = true }.start()

        val url = "http://127.0.0.1:$port"
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (!p.isAlive) {
                process = null
                throw Zonos3Exception("The on-phone voice stopped while loading (code ${p.exitValue()}).\n${recentLog()}")
            }
            if (ping(url, key)) { baseUrl = url; token = key; return url }
            Thread.sleep(500)
        }
        stop()
        throw Zonos3Exception("The on-phone voice took too long to load.\n${recentLog()}")
    }

    @Synchronized
    fun stop() {
        process?.let { p ->
            p.destroy()
            if (!p.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)) p.destroyForcibly()
        }
        process = null
        baseUrl = ""
    }

    private fun ping(url: String, key: String): Boolean = runCatching {
        val c = (URL("$url/v2/capabilities").openConnection() as HttpURLConnection).apply {
            connectTimeout = 1_000; readTimeout = 2_000
            setRequestProperty("Authorization", "Bearer $key")
        }
        try { c.responseCode == 200 } finally { c.disconnect() }
    }.getOrDefault(false)

    private fun drain(p: Process) {
        runCatching {
            p.inputStream.bufferedReader().forEachLine { line ->
                synchronized(log) { log.addLast(line); while (log.size > 60) log.removeFirst() }
            }
        }
    }
}
