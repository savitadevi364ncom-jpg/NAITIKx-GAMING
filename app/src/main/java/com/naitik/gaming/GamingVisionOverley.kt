package com.naitik.gaming

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.hypot

/**
 * One MediaProjection capture feeds three features:
 *  - xray: colour-matrix post-process of the frame
 *  - esp : colour-blob detection -> boxes
 *  - head lock: nearest target -> input swipe toward the head point
 */
class GamingVisionOverlay : Service() {

    companion object {
        @Volatile var running = false
        private const val CAPTURE_SCALE = 0.5f
        private const val ANALYZE_WIDTH = 240
        private const val MAX_TARGETS = 14
        private const val CELL = 4
        private const val CHANNEL = "naitikx_vision"
    }

    private lateinit var wm: WindowManager
    private lateinit var settings: GamingSettings
    private val main = Handler(Looper.getMainLooper())
    private var thread: HandlerThread? = null
    private var bg: Handler? = null

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var view: VisionView? = null
    private var mode = GamingShell.Mode.NONE

    private var lastAnalyze = 0L
    private var lastSwipe = 0L

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        settings = GamingSettings(this)
        startForegroundSafe()
        thread = HandlerThread("naitikx-vision").also { it.start() }
        bg = Handler(thread!!.looper)
    }

    private fun startForegroundSafe() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "NaitikX Vision", NotificationManager.IMPORTANCE_LOW)
        )
        val n = android.app.Notification.Builder(this, CHANNEL)
            .setContentTitle("NaitikX Vision")
            .setContentText("ESP / Xray / Head lock active")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(7, n)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        mode = GamingShell.Mode.values()
            .getOrElse(intent?.getIntExtra("mode", 0) ?: 0) { GamingShell.Mode.NONE }

        if (running) return START_STICKY
        running = true

        if (settings.captureToken == null) {
            running = false
            stopSelf()
            return START_NOT_STICKY
        }
        if (!mountView()) {
            running = false
            stopSelf()
            return START_NOT_STICKY
        }
        startCapture()
        return START_STICKY
    }

    private fun mountView(): Boolean {
        val v = VisionView()
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }
        return runCatching { wm.addView(v, lp); view = v; true }.getOrDefault(false)
    }

    private fun startCapture() {
        val token = settings.captureToken ?: return
        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val data = runCatching { Intent.parseUri(token, 0) }.getOrNull() ?: return
        val mp = runCatching { mpm.getMediaProjection(Activity.RESULT_OK, data) }.getOrNull() ?: return

        mp.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                running = false
                stopSelf()
            }
        }, main)
        projection = mp

        val dm = resources.displayMetrics
        val capW = (dm.widthPixels * CAPTURE_SCALE).toInt().coerceAtLeast(240)
        val capH = (dm.heightPixels * CAPTURE_SCALE).toInt().coerceAtLeast(240)

        val r = ImageReader.newInstance(capW, capH, PixelFormat.RGBA_8888, 3)
        reader = r
        r.setOnImageAvailableListener({ rd -> onFrame(rd) }, bg)

        display = mp.createVirtualDisplay(
            "naitikx-vision", capW, capH, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            r.surface, null, bg
        )
    }

    private fun onFrame(rd: ImageReader) {
        val img = runCatching { rd.acquireLatestImage() }.getOrNull() ?: return
        try {
            val plane = img.planes[0]
            val rowPx = plane.rowStride / plane.pixelStride
            val full = Bitmap.createBitmap(rowPx, img.height, Bitmap.Config.ARGB_8888)
            plane.buffer.rewind()
            full.copyPixelsFromBuffer(plane.buffer)
            val frame = if (rowPx == img.width) full
            else Bitmap.createBitmap(full, 0, 0, img.width, img.height).also { full.recycle() }

            val now = System.currentTimeMillis()
            if (now - lastAnalyze > 66) {
                lastAnalyze = now
                analyze(frame)
            }
            main.post { view?.setFrame(frame) }
        } catch (_: Throwable) {
            // dropped frame
        } finally {
            img.close()
        }
    }

    private fun analyze(frame: Bitmap) {
        if (!settings.espOn && !settings.headLockOn) {
            main.post { view?.setTargets(emptyList(), null) }
            return
        }

        val aw = ANALYZE_WIDTH
        val ah = (frame.height * aw / frame.width.toFloat()).toInt().coerceAtLeast(8)
        val small = Bitmap.createScaledBitmap(frame, aw, ah, false)
        val px = IntArray(aw * ah)
        small.getPixels(px, 0, aw, 0, 0, aw, ah)
        small.recycle()

        val boxes = detect(px, aw, ah, settings.espColor, settings.espTolerance)
        val locked = if (settings.headLockOn) nearest(boxes, aw, ah) else null

        main.post {
            view?.analysisSize = aw to ah
            view?.setTargets(boxes, locked)
        }
        if (locked != null) maybeAim(locked, aw, ah)
    }

    /** Grid flood-fill for pixels close to the target colour. */
    private fun detect(px: IntArray, w: Int, h: Int, target: Int, tol: Int): List<Rect> {
        val gw = w / CELL
        val gh = h / CELL
        if (gw < 4 || gh < 4) return emptyList()

        val tr = (target shr 16) and 0xFF
        val tg = (target shr 8) and 0xFF
        val tb = target and 0xFF
        val mask = BooleanArray(gw * gh)

        for (gy in 0 until gh) {
            for (gx in 0 until gw) {
                val p = px[(gy * CELL + CELL / 2) * w + (gx * CELL + CELL / 2)]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                if (abs(r - tr) <= tol && abs(g - tg) <= tol && abs(b - tb) <= tol &&
                    (r + g + b) / 3 > 45
                ) {
                    mask[gy * gw + gx] = true
                }
            }
        }

        val seen = BooleanArray(gw * gh)
        val out = ArrayList<Rect>()
        val queue = ArrayDeque<Int>()

        for (i in mask.indices) {
            if (!mask[i] || seen[i]) continue
            queue.clear()
            queue.add(i)
            seen[i] = true

            var minX = Int.MAX_VALUE
            var minY = Int.MAX_VALUE
            var maxX = -1
            var maxY = -1
            var cells = 0

            while (queue.isNotEmpty() && cells < 4000) {
                val c = queue.removeFirst()
                cells++
                val cx = c % gw
                val cy = c / gw
                if (cx < minX) minX = cx
                if (cx > maxX) maxX = cx
                if (cy < minY) minY = cy
                if (cy > maxY) maxY = cy
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val nx = cx + dx
                        val ny = cy + dy
                        if (nx < 0 || ny < 0 || nx >= gw || ny >= gh) continue
                        val ni = ny * gw + nx
                        if (mask[ni] && !seen[ni]) {
                            seen[ni] = true
                            queue.add(ni)
                        }
                    }
                }
            }

            val bw = maxX - minX + 1
            val bh = maxY - minY + 1
            if (cells >= 12 && bw >= 2 && bh >= 3 && bw <= gw / 2 && bh <= gh) {
                out.add(Rect(minX * CELL, minY * CELL, (maxX + 1) * CELL, (maxY + 1) * CELL))
            }
            if (out.size >= MAX_TARGETS) break
        }
        return out
    }

    private fun nearest(boxes: List<Rect>, w: Int, h: Int): Rect? = boxes.minByOrNull { b ->
        hypot((b.exactCenterX() - w / 2f).toDouble(), (b.exactCenterY() - h / 2f).toDouble())
    }

    private fun maybeAim(box: Rect, aw: Int, ah: Int) {
        if (mode == GamingShell.Mode.NONE) return
        val now = System.currentTimeMillis()
        if (now - lastSwipe < settings.aimIntervalMs) return
        lastSwipe = now

        val dm = resources.displayMetrics
        val sx = dm.widthPixels / aw.toFloat()
        val sy = dm.heightPixels / ah.toFloat()
        val headX = (box.exactCenterX() * sx).toInt()
        val headY = ((box.top + box.height() * 0.15f) * sy).toInt()

        bg?.post {
            GamingShell.run(
                mode,
                "input swipe ${dm.widthPixels / 2} ${dm.heightPixels / 2} $headX $headY 120"
            )
        }
    }

    /** Draws the frame when xray is on, plus boxes and the lock ring. */
    private inner class VisionView : View(this) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 26f
            color = Color.WHITE
        }
        private var frame: Bitmap? = null
        private var boxes: List<Rect> = emptyList()
        private var locked: Rect? = null
        var analysisSize: Pair<Int, Int>? = null

        init {
            setWillNotDraw(false)
        }

        fun setFrame(b: Bitmap) {
            frame?.recycle()
            frame = b
            invalidate()
        }

        fun setTargets(b: List<Rect>, l: Rect?) {
            boxes = b
            locked = l
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val s = settings

            if (s.xrayOn) {
                frame?.let { bmp ->
                    paint.colorFilter = colorFilter(s.xrayStrength)
                    canvas.drawBitmap(bmp, null, Rect(0, 0, width, height), paint)
                    paint.colorFilter = null
                }
            }

            if (!s.espOn && !s.headLockOn) return
            val ana = analysisSize ?: return
            val kx = width / ana.first.toFloat()
            val ky = height / ana.second.toFloat()

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            paint.color = s.espColor

            for (b in boxes) {
                canvas.drawRect(b.left * kx, b.top * ky, b.right * kx, b.bottom * ky, paint)
            }

            locked?.let { b ->
                paint.color = Color.RED
                paint.strokeWidth = 5f
                val cx = b.exactCenterX() * kx
                val cy = (b.top + b.height() * 0.15f) * ky
                canvas.drawCircle(cx, cy, 34f, paint)
                canvas.drawLine(cx - 50, cy, cx - 14, cy, paint)
                canvas.drawLine(cx + 14, cy, cx + 50, cy, paint)
            }

            label.text = "TGT ${boxes.size}" + if (s.headLockOn) " | LOCK" else ""
            canvas.drawText(label.text, 30f, 60f, label)
        }

        private fun colorFilter(strength: Int): ColorMatrixColorFilter {
            val sat = 1f + strength / 40f
            val con = 1f + strength / 100f
            val m = ColorMatrix()
            m.setSaturation(sat)
            val c = ColorMatrix(
                floatArrayOf(
                    con, 0f, 0f, 0f, -(128f * (con - 1f)),
                    0f, con, 0f, 0f, -(128f * (con - 1f)),
                    0f, 0f, con, 0f, -(128f * (con - 1f)),
                    0f, 0f, 0f, 1f, 0f
                )
            )
            m.postConcat(c)
            return ColorMatrixColorFilter(m)
        }
    }

    override fun onDestroy() {
        running = false
        main.post {
            view?.let { if (it.isAttachedToWindow) wm.removeView(it) }
            view = null
        }
        display?.release()
        reader?.close()
        projection?.stop()
        thread?.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
