package com.naitik.gaming

object NativeBridge {

    @Volatile private var loaded = false
    @Volatile private var failed = false

    fun load(): Boolean {
        if (loaded) return true
        if (failed) return false
        loaded = runCatching { System.loadLibrary("naitik") }.isSuccess
        if (!loaded) failed = true
        return loaded
    }

    fun isLoaded(): Boolean = loaded

    external fun findPid(name: String): Int
    external fun moduleBase(pid: Int, module: String): Long
    external fun readBytes(addr: Long, size: Int): ByteArray?
    external fun readInt(addr: Long): Int
    external fun readLong(addr: Long): Long
    external fun readFloats(addr: Long, count: Int): FloatArray?
    external fun rootAvailable(): Boolean
}
