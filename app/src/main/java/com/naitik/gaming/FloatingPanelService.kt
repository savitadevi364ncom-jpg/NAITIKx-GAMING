package com.naitik.gaming

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class FloatingPanelService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingView: LinearLayout? = null
    private var menuView: LinearLayout? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val button = TextView(this).apply {
            text = "NX"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(110, 40, 220))
            setPadding(20, 16, 20, 16)
            setOnClickListener { toggleMenu() }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 30
            y = 250
        }

        floatingView = LinearLayout(this).apply {
            addView(button)
        }

        windowManager.addView(floatingView, params)
    }

    private fun toggleMenu() {
        if (menuView != null) {
            menuView?.let { windowManager.removeView(it) }
            menuView = null
            return
        }

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
            setBackgroundColor(Color.rgb(25, 20, 45))
        }

        val heading = TextView(this).apply {
            text = "⚡ NAITIKX GAMING"
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 16)
        }

        menu.addView(heading)

        val features = listOf(
            "Gaming Dashboard",
            "Gaming Timer",
            "Touch Settings",
            "Display Settings",
            "Close Menu"
        )

        features.forEach { feature ->
            val item = TextView(this).apply {
                text = feature
                textSize = 16f
                setTextColor(Color.WHITE)
                setPadding(12, 12, 12, 12)
                setOnClickListener {
                    if (feature == "Close Menu") {
                        toggleMenu()
                    }
                }
            }
            menu.addView(item)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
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

    override fun onDestroy() {
        floatingView?.let { windowManager.removeView(it) }
        menuView?.let { windowManager.removeView(it) }
        floatingView = null
        menuView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
