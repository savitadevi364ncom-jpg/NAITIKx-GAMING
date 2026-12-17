package com.naitik.gaming

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.SeekBar

class MainActivity : Activity() {

    private lateinit var statusText: TextView
    private lateinit var deviceText: TextView
    private lateinit var statsText: TextView
    private lateinit var brightnessText: TextView

    private lateinit var display: GamingDisplay

    private val blue = Color.rgb(0, 145, 255)
    private val dark = Color.rgb(10, 14, 27)
    private val white = Color.WHITE

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun makeBackground(
        color: Int,
        radius: Int,
        stroke: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) {
                setStroke(dp(1), stroke)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        display = GamingDisplay(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(25))
            setBackgroundColor(dark)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }

        // ORIGINAL NAITIKX BLUE CROWN LOGO
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.naitikx_main_logo)
            layoutParams = LinearLayout.LayoutParams(
                dp(130),
                dp(130)
            ).apply {
                gravity = Gravity.CENTER
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "NaitikX Gaming Logo"
        }

        val title = TextView(this).apply {
            text = "NAITIKX"
            textSize = 30f
            setTextColor(blue)
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
        }

        val subtitle = TextView(this).apply {
            text = "G A M I N G   C O N T R O L   C E N T E R"
            textSize = 11f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        root.addView(logo)
        root.addView(title)
        root.addView(subtitle)

        addSection(root, "DEVICE INFORMATION")
        deviceText = createInfoCard()
        root.addView(deviceText)

        addSection(root, "SYSTEM MONITOR")
        statsText = createInfoCard()
        root.addView(statsText)

        addSection(root, "GAMING CONTROL")

        statusText = TextView(this).apply {
            textSize = 14f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(14), dp(12), dp(14))
            background = makeBackground(
                Color.rgb(25, 35, 55), 12, blue
            )
        }
        root.addView(statusText)

        addButton(root, "REFRESH DEVICE STATUS") {
            refreshInfo()
        }

        addButton(root, "GRANT OVERLAY PERMISSION") {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            } else {
                updateStatus()
            }
        }

        addButton(root, "START FLOATING PANEL") {
            if (Settings.canDrawOverlays(this)) {
                startService(
                    Intent(this, FloatingPanelService::class.java)
                )
                statusText.text = "Floating Panel Started"
            } else {
                statusText.text = "Grant overlay permission first."
            }
        }

        addButton(root, "STOP FLOATING PANEL") {
            stopService(
                Intent(this, FloatingPanelService::class.java)
            )
            statusText.text = "Floating Panel Stopped"
        }

        addButton(root, "START CROSSHAIR") {
            if (Settings.canDrawOverlays(this)) {
                startService(
                    Intent(this, GamingCrosshair::class.java)
                )
                statusText.text = "Crosshair Started"
            } else {
                statusText.text = "Grant overlay permission first."
            }
        }

        addButton(root, "STOP CROSSHAIR") {
            stopService(
                Intent(this, GamingCrosshair::class.java)
            )
            statusText.text = "Crosshair Stopped"
        }

        addSection(root, "DISPLAY CONTROLS")

        brightnessText = TextView(this).apply {
            textSize = 15f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(12), dp(10), dp(8))
        }
        root.addView(brightnessText)

        val slider = SeekBar(this).apply {
            max = 255
            progress = 128
            progressTintList =
                android.content.res.ColorStateList.valueOf(blue)
            thumbTintList =
                android.content.res.ColorStateList.valueOf(blue)
        }
        root.addView(slider)

        updateBrightnessText(slider.progress)

        slider.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (fromUser) {
                        val value = progress.coerceAtLeast(1)
                        display.setBrightness(value)
                        updateBrightnessText(value)
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}

                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            }
        )

        addButton(root, "RESET APP BRIGHTNESS") {
            display.resetBrightness()
            slider.progress = 128
            updateBrightnessText(128)
        }

        addButton(root, "KEEP SCREEN ON: ON") {
            display.keepScreenOn(true)
            statusText.text = "SCREEN WILL STAY ON"
        }

        addButton(root, "KEEP SCREEN ON: OFF") {
            display.keepScreenOn(false)
            statusText.text = "SCREEN SLEEP ALLOWED"
        }

        addButton(root, "DISPLAY SETTINGS") {
            startActivity(
                Intent(Settings.ACTION_DISPLAY_SETTINGS)
            )
        }

        addButton(root, "TOUCH SETTINGS") {
            GamingTouchSettings(this).openDeveloperSettings()
        }

        setContentView(scroll)

        updateStatus()
        refreshInfo()
    }

    private fun updateBrightnessText(value: Int) {
        val percent = (value * 100) / 255
        brightnessText.text = "APP BRIGHTNESS: $percent%"
    }

    private fun addSection(root: LinearLayout, text: String) {
        val heading = TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(blue)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(24), 0, dp(10))
        }
        root.addView(heading)
    }

    private fun createInfoCard(): TextView {
        return TextView(this).apply {
            textSize = 15f
            setTextColor(white)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = makeBackground(
                Color.rgb(23, 30, 48), 15, blue
            )
        }
    }

    private fun addButton(
        root: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = label
            textSize = 13f
            setTextColor(white)
            isAllCaps = false
            background = makeBackground(
                Color.rgb(0, 105, 210), 12
            )
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(54)
        ).apply {
            topMargin = dp(10)
        }
        root.addView(button, params)
    }

    private fun updateStatus() {
        if (!::statusText.isInitialized) return

        statusText.text =
            if (Settings.canDrawOverlays(this)) {
                "OVERLAY PERMISSION: GRANTED"
            } else {
                "OVERLAY PERMISSION: NOT GRANTED"
            }
    }

    private fun refreshInfo() {
        val device = GamingDeviceInfo().getDeviceDetails()

        deviceText.text =
            "PHONE: ${device.manufacturer} ${device.model}\n" +
            "ANDROID: ${device.androidVersion}\n" +
            "SDK VERSION: ${device.sdkVersion}"

        val stats = GamingMonitor(this).getStats()
        val network = GamingNetwork(this).getNetworkStatus()

        statsText.text =
            "BATTERY: ${stats.batteryPercent}%" +
            if (stats.isCharging) " (Charging)" else " (Not charging)"

        statsText.append(
            "\nRAM USED: ${stats.usedRamMb} MB / ${stats.totalRamMb} MB"
        )
        statsText.append("\nNETWORK: ${network.connectionType}")
    }

    override fun onResume() {
        super.onResume()

        if (::statusText.isInitialized) {
            updateStatus()
            refreshInfo()
        }
    }
}
