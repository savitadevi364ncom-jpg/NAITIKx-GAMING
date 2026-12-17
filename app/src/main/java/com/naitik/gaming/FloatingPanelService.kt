package com.naitik.gaming

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class FloatingPanelService : Service() {

    private lateinit var windowManager: WindowManager

    private var floatingView: TextView? = null
    private var menuView: LinearLayout? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams

    private var timerRunning = false
    private var crosshairRunning = false

    private val blue = Color.rgb(0, 145, 255)
    private val dark = Color.rgb(12, 16, 29)
    private val gold = Color.rgb(255, 190, 55)

    override fun onCreate() {
        super.onCreate()

        windowManager =
            getSystemService(WINDOW_SERVICE) as WindowManager

        createFloatingButton()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun background(
        color: Int,
        radius: Int,
        strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun createFloatingButton() {

        val button = TextView(this).apply {
            text = "NX"
            textSize = 22f
            setTextColor(gold)
            gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
            background = background(dark, 50, gold)
            elevation = dp(8).toFloat()
        }

        bubbleParams = WindowManager.LayoutParams(
            dp(62),
            dp(62),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(20)
            y = dp(250)
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f

        button.setOnTouchListener { view, event ->

            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    startX = bubbleParams.x
                    startY = bubbleParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    bubbleParams.x =
                        startX + (event.rawX - touchX).toInt()

                    bubbleParams.y =
                        startY + (event.rawY - touchY).toInt()

                    windowManager.updateViewLayout(
                        view,
                        bubbleParams
                    )
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val moved =
                        abs(event.rawX - touchX) > dp(8) ||
                        abs(event.rawY - touchY) > dp(8)

                    if (!moved) toggleMenu()
                    true
                }

                else -> true
            }
        }

        floatingView = button
        windowManager.addView(button, bubbleParams)
    }

    private fun toggleMenu() {
        if (menuView != null) {
            closeMenu()
        } else {
            showMenu()
        }
    }

    private fun closeMenu() {
        menuView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }
        menuView = null
    }

    private fun showMenu() {

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = background(dark, 22, blue)
            elevation = dp(12).toFloat()
        }

        val heading = TextView(this).apply {
            text = "👑 NAITIKX GAMING"
            textSize = 19f
            setTextColor(gold)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(16))
        }

        menu.addView(heading)

        addMenuButton(menu, "🎮  Gaming Dashboard") {
            closeMenu()
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }

        addMenuButton(menu, "⏱  Gaming Timer") {
            if (!timerRunning) {
                startService(
                    Intent(this, GamingTimerOverlay::class.java)
                )
                timerRunning = true
            } else {
                stopService(
                    Intent(this, GamingTimerOverlay::class.java)
                )
                timerRunning = false
            }
            closeMenu()
        }

        addMenuButton(menu, "🎯  Crosshair ON / OFF") {
            if (!crosshairRunning) {
                if (Settings.canDrawOverlays(this)) {
                    startService(
                        Intent(this, GamingCrosshair::class.java)
                    )
                    crosshairRunning = true
                }
            } else {
                stopService(
                    Intent(this, GamingCrosshair::class.java)
                )
                crosshairRunning = false
            }
            closeMenu()
        }

        addMenuButton(menu, "👆  Touch Settings") {
            closeMenu()
            GamingTouchSettings(this).openDeveloperSettings()
        }

        addMenuButton(menu, "🖥  Display Settings") {
            closeMenu()
            try {
                startActivity(
                    Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Exception) {
                // Display settings unavailable on this device.
            }
        }

        addMenuButton(menu, "🔕  Do Not Disturb") {
            closeMenu()
            GamingDND(this).openDNDSettings()
        }

        addMenuButton(menu, "✕  Close Menu") {
            closeMenu()
        }

        val params = WindowManager.LayoutParams(
            dp(285),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        menuView = menu
        windowManager.addView(menu, params)
    }

    private fun addMenuButton(
        menu: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val button = TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(10), dp(14))
            background = background(
                Color.rgb(27, 35, 55),
                12,
                blue
            )
            isClickable = true
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(9)
        }

        menu.addView(button, params)
    }

    override fun onDestroy() {
        closeMenu()

        floatingView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }

        floatingView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
