package com.naitik.gaming

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.hypot
import kotlin.math.min

class GamingVisionOverley : Service() {

    companion object {
        private const val CHANNEL_ID = "gaming_vision"
        private const val NOTIF_ID = 0x5E5

        fun start(ctx: Context) {
            val i = Intent(ctx, GamingVisionOverley::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i)
            else ctx.startService(i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, GamingVisionOverley::class.java))
        }
    }

    private lateinit var wm: WindowManager
    private val density get() = resources.displayMetrics.density

    private var espView: EspView? = null
    private var panelView: LinearLayout? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createChannel()
        startForeground(NOTIF_ID, buildNotification())
        GameReader.start()
        addEsp()
        addPanel()
    }

    override fun onDestroy() {
        espView?.let { runCatching { wm.removeView(it) } }
        panelView?.let { runCatching { wm.removeView(it) } }
        espView = null
        panelView = null
        GameReader.stop()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun addEsp() {
        if (espView != null) return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }

        val v = EspView()
        espView = v
        runCatching { wm.addView(v, params) }.onFailure { espView = null }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addPanel() {
        if (panelView != null) return

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = 14f * density
                setColor(0xF0121418.toInt())
                setStroke(dp(1), 0x33FFFFFF)
            }
        }

        val title = TextView(this).apply {
            text = "NAITIKx  HACK"
            setTextColor(0xFF7CF7C4.toInt())
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(0, dp(2), dp(18), dp(6))
        }

        val rowA = toggleRow("ESP", { Config.espEnabled }) { Config.espEnabled = it; espView?.invalidate() }
        val rowB = toggleRow("AIMBOT", { Config.aimbot }) { Config.aimbot = it }
        val rowC = toggleRow("BOX", { Config.drawBox }) { Config.drawBox = it }
        val rowD = toggleRow("LINE", { Config.drawLine }) { Config.drawLine = it }
        val rowE = toggleRow("NAME", { Config.drawName }) { Config.drawName = it }
        val rowF = toggleRow("DIST", { Config.drawDistance }) { Config.drawDistance = it }
        val rowG = toggleRow("HEALTH", { Config.drawHealth }) { Config.drawHealth = it }

        val close = TextView(this).apply {
            text = "STOP"
            setTextColor(0xFFFF6B6B.toInt())
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(0, dp(6), 0, dp(2))
            setOnClickListener { stopSelf() }
        }

        panel.addView(title)
        panel.addView(rowA); panel.addView(rowB); panel.addView(rowC)
        panel.addView(rowD); panel.addView(rowE); panel.addView(rowF)
        panel.addView(rowG); panel.addView(close)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(14)
            y = dp(180)
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0

        title.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    startX = params.x
                    startY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (e.rawX - downX).toInt()
                    params.y = startY + (e.rawY - downY).toInt()
                    runCatching { wm.updateViewLayout(panel, params) }
                    true
                }
                else -> false
            }
        }

        panelView = panel
        panelParams = params
        runCatching { wm.addView(panel, params) }.onFailure { panelView = null }
    }

    private fun toggleRow(label: String, get: () -> Boolean, set: (Boolean) -> Unit): TextView {
        val tv = TextView(this)
        tv.textSize = 11f
        tv.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        tv.setPadding(0, dp(3), 0, dp(3))
        fun render() {
            tv.text = if (get()) "  [x] $label" else "  [ ] $label"
            tv.setTextColor(if (get()) 0xFF7CF7C4.toInt() else 0xFF8A8F99.toInt())
        }
        render()
        tv.setOnClickListener { set(!get()); render() }
        return tv
    }

    private fun dp(v: Int): Int = (v * density).toInt()

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Game overlay", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun buildNotification(): Notification {
        val b = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(this, CHANNEL_ID)
        else @Suppress("DEPRECATION") Notification.Builder(this)
        return b.setContentTitle("NAITIKx HACK")
            .setContentText("Overlay running")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
    }

    @SuppressLint("ViewConstructor")
    private inner class EspView : View(this) {

        private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f * density
            strokeCap = Paint.Cap.ROUND
        }
        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 10f * density
        }
        private val fovPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * density
            color = 0x66FFFFFF
        }
        private val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * density
            color = 0xCC7CF7C4.toInt()
        }
        private val pad = 3f * density
        private var lastAim = 0L

        init {
            setWillNotDraw(false)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) {
                postInvalidateOnAnimation()
                return
            }

            val list = VisionState.boxes
            var best: TargetBox? = null
            var bestDist = Float.MAX_VALUE
            val fovRadius = Config.aimFov * h
            val cx = w / 2f
            val cy = h / 2f

            if (Config.espEnabled) {
                for (b in list) {
                    if (!b.visible) continue
                    val l = b.x * w
                    val t = b.y * h
                    val r = (b.x + b.w) * w
                    val bo = (b.y + b.h) * h
                    if (r - l < 2f || bo - t < 2f) continue

                    val rect = RectF(l, t, r, bo)
                    boxPaint.color = b.color
                    if (Config.drawBox) drawCorners(canvas, rect, boxPaint)

                    if (Config.drawLine) {
                        linePaint.color = alpha(b.color, 0x66)
                        canvas.drawLine(rect.centerX(), rect.bottom, cx, h, linePaint)
                    }

                    if (Config.drawHealth && b.health < 100) {
                        val barW = 2.5f * density
                        fillPaint.color = 0xAA000000.toInt()
                        canvas.drawRect(rect.left - barW - pad, rect.top, rect.left - pad, rect.bottom, fillPaint)
                        fillPaint.color = b.color
                        val filled = rect.bottom - (rect.bottom - rect.top) * (b.health / 100f)
                        canvas.drawRect(rect.left - barW - pad, filled, rect.left - pad, rect.bottom, fillPaint)
                    }

                    if (Config.drawName || Config.drawDistance) {
                        val label = buildString {
                            if (Config.drawName) append(b.label)
                            if (Config.drawDistance) {
                                if (isNotEmpty()) append("  ")
                                append(b.distance.toInt()).append('m')
                            }
                        }
                        drawLabel(canvas, label, rect.left, rect.top - pad, b.color)
                    }

                    val d = hypot((b.aimX * w) - cx, (b.aimY * h) - cy)
                    if (d < fovRadius && d < bestDist) {
                        bestDist = d
                        best = b
                    }
                }
            }

            if (Config.aimbot) {
                canvas.drawCircle(cx, cy, fovRadius, fovPaint)
                canvas.drawLine(cx - 8f * density, cy, cx + 8f * density, cy, crossPaint)
                canvas.drawLine(cx, cy - 8f * density, cx, cy + 8f * density, crossPaint)

                val target = best
                val now = SystemClock.uptimeMillis()
                if (target != null && Config.rootOk && now - lastAim > Config.aimDelayMs) {
                    lastAim = now
                    RootShell.swipe(
                        cx.toInt(), cy.toInt(),
                        (target.aimX * w).toInt(), (target.aimY * h).toInt(),
                        55
                    )
                }
            }

            postInvalidateOnAnimation()
        }

        private fun drawCorners(canvas: Canvas, r: RectF, p: Paint) {
            val len = min(r.width(), r.height()) * 0.28f
            canvas.drawLine(r.left, r.top, r.left + len, r.top, p)
            canvas.drawLine(r.left, r.top, r.left, r.top + len, p)
            canvas.drawLine(r.right, r.top, r.right - len, r.top, p)
            canvas.drawLine(r.right, r.top, r.right, r.top + len, p)
            canvas.drawLine(r.left, r.bottom, r.left + len, r.bottom, p)
            canvas.drawLine(r.left, r.bottom, r.left, r.bottom - len, p)
            canvas.drawLine(r.right, r.bottom, r.right - len, r.bottom, p)
            canvas.drawLine(r.right, r.bottom, r.right, r.bottom - len, p)
        }

        private fun drawLabel(canvas: Canvas, text: String, x: Float, baseY: Float, color: Int) {
            textPaint.color = color
            val tw = textPaint.measureText(text)
            fillPaint.color = 0xCC000000.toInt()
            canvas.drawRect(x, baseY - textPaint.textSize, x + tw + pad * 2f, baseY + pad, fillPaint)
            canvas.drawText(text, x + pad, baseY, textPaint)
        }

        private fun alpha(color: Int, a: Int): Int =
            Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
