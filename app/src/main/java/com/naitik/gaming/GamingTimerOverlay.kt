
package com.naitik.gaming

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.CountDownTimer
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class GamingTimerOverlay : Service() {

    private lateinit var windowManager: WindowManager
    private var timerView: TextView? = null
    private var timer: CountDownTimer? = null

    private var remainingTime = 5 * 60 * 1000L

    override fun onCreate() {
        super.onCreate()

        windowManager =
            getSystemService(WINDOW_SERVICE) as WindowManager

        createTimerView()
        startCountdown()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun createTimerView() {

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(14), dp(22), dp(14))

            background = GradientDrawable().apply {
                setColor(Color.rgb(12, 18, 35))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(2), Color.rgb(0, 145, 255))
            }
        }

        val heading = TextView(this).apply {
            text = "⚡ NAITIKX GAMING"
            textSize = 13f
            setTextColor(Color.rgb(0, 170, 255))
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
        }

        val time = TextView(this).apply {
            text = "05:00"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(8))
        }

        timerView = time

        container.addView(heading)
        container.addView(time)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(100)
        }

        windowManager.addView(container, params)
        timerContainer = container
    }

    private var timerContainer: LinearLayout? = null

    private fun startCountdown() {

        timer?.cancel()

        timer = object : CountDownTimer(
            remainingTime,
            1000
        ) {

            override fun onTick(millisUntilFinished: Long) {
                remainingTime = millisUntilFinished

                val seconds = millisUntilFinished / 1000
                val minutes = seconds / 60
                val remainingSeconds = seconds % 60

                timerView?.text = String.format(
                    "%02d:%02d",
                    minutes,
                    remainingSeconds
                )
            }

            override fun onFinish() {
                remainingTime = 0
                timerView?.text = "FINISHED!"
            }

        }.start()
    }

    override fun onDestroy() {

        timer?.cancel()
        timer = null

        timerContainer?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }

        timerContainer = null
        timerView = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
