package com.naitik.gaming

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var statusText: TextView
    private lateinit var deviceText: TextView
    private lateinit var statsText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 30, 24, 30)
            setBackgroundColor(Color.rgb(15, 15, 25))
        }

        val title = TextView(this).apply {
            text = "⚡ NAITIKX GAMING"
            textSize = 27f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "YOUR GAMING CONTROL CENTER"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        deviceText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 25, 0, 15)
        }

        statsText = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.GREEN)
            setPadding(0, 10, 0, 20)
        }

        statusText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.YELLOW)
            gravity = Gravity.CENTER
            setPadding(0, 15, 0, 15)
        }

        val permissionButton = Button(this).apply {
            text = "GRANT OVERLAY PERMISSION"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    updateStatus()
                }
            }
        }

        val startButton = Button(this).apply {
            text = "START FLOATING PANEL"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    startService(
                        Intent(this@MainActivity, FloatingPanelService::class.java)
                    )
                    statusText.text = "Floating panel started ✅"
                } else {
                    statusText.text = "First grant overlay permission!"
                }
            }
        }

        val stopButton = Button(this).apply {
            text = "STOP FLOATING PANEL"
            setOnClickListener {
                stopService(
                    Intent(this@MainActivity, FloatingPanelService::class.java)
                )
                statusText.text = "Floating panel stopped."
            }
        }

        val refreshButton = Button(this).apply {
            text = "REFRESH DEVICE STATUS"
            setOnClickListener { refreshInfo() }
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(deviceText)
        layout.addView(statsText)
        layout.addView(refreshButton)
        layout.addView(statusText)
        layout.addView(permissionButton)
        layout.addView(startButton)
        layout.addView(stopButton)

        val scrollView = ScrollView(this).apply {
            addView(layout)
        }

        setContentView(scrollView)
        updateStatus()
        refreshInfo()
    }

    override fun onResume() {
        super.onResume()
        if (::statusText.isInitialized) {
            updateStatus()
            refreshInfo()
        }
    }

    private fun updateStatus() {
        statusText.text = if (Settings.canDrawOverlays(this)) {
            "Overlay permission: GRANTED ✅"
        } else {
            "Overlay permission: NOT GRANTED"
        }
    }

    private fun refreshInfo() {
        val device = GamingDeviceInfo().getDeviceDetails()
        deviceText.text = "DEVICE INFO\n" +
            "${device.manufacturer} ${device.model}\n" +
            "Android ${device.androidVersion} (SDK ${device.sdkVersion})"

        val stats = GamingMonitor(this).getStats()
        val network = GamingNetwork(this).getNetworkStatus()

        statsText.text =
            "BATTERY: ${stats.batteryPercent}%" +
            if (stats.isCharging) " (Charging)" else " (Not charging)"

        statsText.append(
            "\nRAM USED: ${stats.usedRamMb} MB / ${stats.totalRamMb} MB"
        )
        statsText.append(
            "\nNETWORK: ${network.connectionType}"
        )
    }
}
