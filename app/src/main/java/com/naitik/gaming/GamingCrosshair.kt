package com.naitik.gaming

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class GamingCrosshair : Service() {

    private var crosshairView: View? = null
    private lateinit var windowManager: WindowManager

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val view = object : View(this) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.GREEN
                strokeWidth = 4f
                style = Paint.Style.STROKE
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val cx = width / 2f
                val cy = height / 2f

                canvas.drawLine(cx - 18, cy, cx - 6, cy, paint)
                canvas.drawLine(cx + 6, cy, cx + 18, cy, paint)
                canvas.drawLine(cx, cy - 18, cx, cy - 6, paint)
                canvas.drawLine(cx, cy + 6, cx, cy + 18, paint)
                canvas.drawCircle(cx, cy, 3f, paint)
            }
        }

        val params = WindowManager.LayoutParams(
            100,
            100,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        crosshairView = view
        windowManager.addView(view, params)
    }

    override fun onDestroy() {
        crosshairView?.let { windowManager.removeView(it) }
        crosshairView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
