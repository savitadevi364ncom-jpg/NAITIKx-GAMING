package com.naitik.gaming

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.CountDownTimer
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

class GamingTimerOverlay : Service() {

    private lateinit var windowManager: WindowManager
    private var timerView: TextView? = null
    private var timer: CountDownTimer? = null

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val view = TextView(this).apply {
            text = "Gaming Timer: 05:00"
            textSize = 20f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(80, 30, 150))
            setPadding(24, 16, 24, 16)
            gravity = Gravity.CENTER
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 120
        }

        timerView = view
        windowManager.addView(view, params)

        timer = object : CountDownTimer(5 * 60 * 1000L, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = millisUntilFinished / 1000
                val minutes = seconds / 60
                val remainingSeconds = seconds % 60

                timerView?.text = String.format(
                    "Gaming Timer: %02d:%02d",
                    minutes,
                    remainingSeconds
                )
            }

            override fun onFinish() {
                timerView?.text = "Gaming Timer: FINISHED!"
            }
        }.start()
    }

    override fun onDestroy() {
        timer?.cancel()
        timer = null

        timerView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }

        timerView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
