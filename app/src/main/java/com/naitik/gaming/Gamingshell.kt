package com.naitik.gaming

import android.content.pm.PackageManager
import java.io.BufferedReader
import java.io.InputStreamReader
import rikka.shizuku.Shizuku

object GamingShell {

    enum class Mode { NONE, ROOT, SHIZUKU }

    private fun runRoot(cmd: String): String? = runCatching {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = BufferedReader(InputStreamReader(p.inputStream)).use { it.readText() }
        if (p.waitFor() == 0) out.trim() else null
    }.getOrNull()

    private fun shizukuReady(): Boolean = runCatching {
        Shizuku.pingBinder() && (Shizuku.isPreV11() ||
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED)
    }.getOrDefault(false)

    private fun runShizuku(cmd: String): String? {
        if (!shizukuReady()) return null
        return runCatching {
            val m = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val proc = m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
            val out = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            if (proc.waitFor() == 0) out.trim() else null
        }.getOrNull()
    }

    fun hasRoot(): Boolean = runRoot("id")?.contains("uid=0") == true

    fun run(mode: Mode, cmd: String): String? = when (mode) {
        Mode.ROOT -> runRoot(cmd)
        Mode.SHIZUKU -> runShizuku(cmd)
        Mode.NONE -> null
    }

    /** Runs a batch, returns how many commands succeeded. */
    fun runAll(mode: Mode, commands: List<String>): Int {
        if (mode == Mode.NONE) return 0
        return commands.count { run(mode, it) != null }
    }
}
