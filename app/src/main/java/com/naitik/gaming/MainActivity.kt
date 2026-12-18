package com.naitik.gaming

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var root: TextView
    private lateinit var startBtn: Button
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            status.text = "status: ${GameReader.status}\n" +
                "pid: ${GameReader.pid}\n" +
                "targets: ${GameReader.liveCount}\n" +
                "reader fps: ${GameReader.fps}"
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        status = findViewById(R.id.tvStatus)
        root = findViewById(R.id.tvRoot)
        startBtn = findViewById(R.id.btnStart)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 10)
        }

        RootShell.probe { ok ->
            root.text = if (ok) "root: granted" else "root: missing (aimbot needs it)"
            root.setTextColor(if (ok) 0xFF34C759.toInt() else 0xFFFF6B6B.toInt())
        }

        bindSwitch(R.id.swEsp, Config.espEnabled) { Config.espEnabled = it }
        bindSwitch(R.id.swBox, Config.drawBox) { Config.drawBox = it }
        bindSwitch(R.id.swLine, Config.drawLine) { Config.drawLine = it }
        bindSwitch(R.id.swName, Config.drawName) { Config.drawName = it }
        bindSwitch(R.id.swDist, Config.drawDistance) { Config.drawDistance = it }
        bindSwitch(R.id.swHealth, Config.drawHealth) { Config.drawHealth = it }
        bindSwitch(R.id.swAim, Config.aimbot) { Config.aimbot = it }

        startBtn.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            } else {
                GamingVisionOverley.start(this)
                startBtn.text = "OVERLAY RUNNING"
            }
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            GamingVisionOverley.stop(this)
            startBtn.text = "START OVERLAY"
        }
    }

    private fun bindSwitch(id: Int, initial: Boolean, onChange: (Boolean) -> Unit) {
        val sw = findViewById<Switch>(id)
        sw.isChecked = initial
        sw.setOnCheckedChangeListener { _, checked -> onChange(checked) }
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }
}
