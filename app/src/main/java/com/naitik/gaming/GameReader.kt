package com.naitik.gaming

import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float)

/**
 * Offset table. These move with every game update — dump them from the
 * current libil2cpp.so and drop the new values in here.
 */
object Offsets {
    var module: String = "libil2cpp.so"
    var localPlayer: Long = 0x0L
    var playerArray: Long = 0x0L
    var playerCount: Long = 0x0L
    var playerPos: Long = 0x0L
    var playerHealth: Long = 0x0L
    var camera: Long = 0x0L
    var cameraPos: Long = 0x0L
    var viewMatrix: Long = 0x0L
}

object GameReader {

    private const val PKG_MAX = "com.dts.freefiremax"
    private const val PKG_TH = "com.dts.freefireth"
    private const val MAX_PLAYERS = 64

    @Volatile private var running = false
    private var worker: Thread? = null

    @Volatile var status: String = "idle"
    @Volatile var pid: Int = -1
    @Volatile var base: Long = 0L
    @Volatile var fps: Int = 0
    @Volatile var liveCount: Int = 0

    fun start() {
        if (running) return
        running = true
        NativeBridge.load()
        worker = Thread({ loop() }, "game-reader").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        worker?.interrupt()
        worker = null
        VisionState.boxes = emptyList()
        status = "idle"
        liveCount = 0
    }

    private fun loop() {
        var frames = 0
        var fpsMark = SystemClock.elapsedRealtime()

        while (running) {
            val start = SystemClock.elapsedRealtime()
            try {
                if (!NativeBridge.isLoaded()) {
                    status = "demo — native lib not loaded"
                    VisionState.boxes = demo()
                } else {
                    refreshProcess()
                    if (pid > 0 && base != 0L) {
                        val list = readPlayers()
                        if (list.isNotEmpty()) {
                            VisionState.boxes = list
                            liveCount = list.size
                            status = "live  pid=$pid  base=0x${base.toString(16)}"
                        } else {
                            VisionState.boxes = demo()
                            liveCount = 0
                            status = "attached, no players — check offsets"
                        }
                    } else {
                        VisionState.boxes = demo()
                        liveCount = 0
                        status = if (pid > 0) "pid=$pid, module not found" else "game not running"
                    }
                }
            } catch (t: Throwable) {
                status = "error: ${t.message}"
            }

            frames++
            val now = SystemClock.elapsedRealtime()
            if (now - fpsMark >= 1000) {
                fps = frames
                frames = 0
                fpsMark = now
            }

            val spent = SystemClock.elapsedRealtime() - start
            try {
                Thread.sleep((16L - spent).coerceAtLeast(4L))
            } catch (e: InterruptedException) {
                break
            }
        }
    }

    private fun refreshProcess() {
        if (pid <= 0) {
            val found = NativeBridge.findPid(PKG_MAX).takeIf { it > 0 }
                ?: NativeBridge.findPid(PKG_TH).takeIf { it > 0 }
            pid = found ?: -1
            base = 0L
        }
        if (pid > 0 && base == 0L) {
            base = NativeBridge.moduleBase(pid, Offsets.module)
        }
        if (pid > 0 && NativeBridge.findPid(PKG_MAX) <= 0 && NativeBridge.findPid(PKG_TH) <= 0) {
            pid = -1
            base = 0L
        }
    }

    private fun readPlayers(): List<TargetBox> {
        if (Offsets.localPlayer == 0L) return emptyList()

        val local = NativeBridge.readLong(base + Offsets.localPlayer)
        if (local == 0L) return emptyList()

        val camera = NativeBridge.readLong(base + Offsets.camera)
        if (camera == 0L) return emptyList()

        val camPos = readVec(camera + Offsets.cameraPos) ?: return emptyList()
        val matrix = NativeBridge.readFloats(camera + Offsets.viewMatrix, 16) ?: return emptyList()

        val array = NativeBridge.readLong(local + Offsets.playerArray)
        val count = NativeBridge.readInt(local + Offsets.playerCount)
        if (array == 0L || count <= 0 || count > MAX_PLAYERS) return emptyList()

        val out = ArrayList<TargetBox>(count)
        for (i in 0 until count) {
            val entity = NativeBridge.readLong(array + i * 8L)
            if (entity == 0L || entity == local) continue

            val hp = NativeBridge.readInt(entity + Offsets.playerHealth)
            if (hp <= 0) continue

            val pos = readVec(entity + Offsets.playerPos) ?: continue
            val head = project(matrix, camPos, Vec3(pos.x, pos.y + 65f, pos.z)) ?: continue
            val feet = project(matrix, camPos, Vec3(pos.x, pos.y, pos.z)) ?: continue

            val top = minOf(head.first, feet.first)
            val bottom = maxOf(head.first, feet.first)
            if (bottom - top < 0.01f) continue

            val width = abs(bottom - top) * 0.42f
            val centerX = (head.second + feet.second) / 2f

            out += TargetBox(
                x = centerX - width / 2f,
                y = top,
                w = width,
                h = bottom - top,
                aimX = head.second,
                aimY = head.first,
                distance = dist(camPos, pos),
                health = hp.coerceIn(0, 100),
                color = if (hp > 60) 0xFF34C759.toInt()
                else if (hp > 30) 0xFFFFCC00.toInt()
                else 0xFFFF3B30.toInt()
            )
        }
        return out
    }

    private fun readVec(addr: Long): Vec3? {
        val f = NativeBridge.readFloats(addr, 3) ?: return null
        if (f.size < 3) return null
        return Vec3(f[0], f[1], f[2])
    }

    private fun dist(a: Vec3, b: Vec3): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val dz = a.z - b.z
        return sqrt(dx * dx + dy * dy + dz * dz) / 100f
    }

    /** World -> screen. Returns (y, x) in 0f..1f. */
    private fun project(m: FloatArray, cam: Vec3, world: Vec3): Pair<Float, Float>? {
        val x = world.x - cam.x
        val y = world.y - cam.y
        val z = world.z - cam.z

        val cx = x * m[0] + y * m[4] + z * m[8] + m[12]
        val cy = x * m[1] + y * m[5] + z * m[9] + m[13]
        val cw = x * m[3] + y * m[7] + z * m[11] + m[15]

        if (cw <= 0.01f) return null

        val ndcX = cx / cw
        val ndcY = cy / cw
        val sx = (ndcX + 1f) / 2f
        val sy = (1f - ndcY) / 2f

        if (sx < -0.3f || sx > 1.3f || sy < -0.3f || sy > 1.3f) return null
        return sy to sx
    }

    private fun demo(): List<TargetBox> {
        val t = System.currentTimeMillis() / 1000f
        val drift = sin(t * 1.3f) * 0.05f
        return listOf(
            TargetBox(0.30f + drift, 0.34f, 0.10f, 0.19f, 0.30f + drift + 0.05f, 0.36f, "ENEMY", 42f, 88),
            TargetBox(0.62f - drift, 0.46f, 0.08f, 0.15f, 0.62f - drift + 0.04f, 0.48f, "ENEMY", 67f, 34, color = 0xFFFF9500.toInt())
        )
    }
}
