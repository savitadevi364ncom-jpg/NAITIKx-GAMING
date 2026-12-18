package com.naitik.gaming

import android.os.Handler
import android.os.Looper
import java.io.BufferedWriter
import java.io.OutputStreamWriter

/** Persistent root shell + touch injection. */
object RootShell {

    @Volatile private var proc: Process? = null
    @Volatile private var writer: BufferedWriter? = null

    fun probe(onResult: (Boolean) -> Unit) {
        Thread {
            val ok = try {
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
                val out = p.inputStream.bufferedReader().readText()
                p.waitFor()
                out.contains("uid=0")
            } catch (t: Throwable) {
                false
            }
            Config.rootOk = ok
            if (ok) open()
            Handler(Looper.getMainLooper()).post { onResult(ok) }
        }.start()
    }

    private fun open() {
        if (proc != null) return
        try {
            val p = Runtime.getRuntime().exec("su")
            proc = p
            writer = BufferedWriter(OutputStreamWriter(p.outputStream))
        } catch (t: Throwable) {
            proc = null
            writer = null
        }
    }

    fun cmd(command: String) {
        if (!Config.rootOk) return
        if (writer == null) open()
        try {
            writer?.let {
                it.write(command)
                it.newLine()
                it.flush()
            }
        } catch (t: Throwable) {
            writer = null
            proc = null
        }
    }

    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, ms: Int) {
        cmd("input swipe $x1 $y1 $x2 $y2 $ms")
    }
}
