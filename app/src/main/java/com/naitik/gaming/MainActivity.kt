package com.naitik.gaming

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var root: TextView
    private lateinit var startBtn: Button
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            status.text = buildString {
                append("status: ").append(GameReader.status).append('\n')
                append("pid: ").append(GameReader.pid).append('\n')
                append("targets: ").append(GameReader.liveCount).append('\n')
                append("reader fps: ").append(GameReader.fps)
            }
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 10)
        }

        RootShell.probe { ok ->
            root.text = if (ok) "root: granted" else "root: missing — aimbot band rahega"
            root.setTextColor(if (ok) 0xFF34C759.toInt() else 0xFFFF6B6B.toInt())
        }
    }

    private fun buildUi(): View {
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(24))
            setBackgroundColor(0xFF0A0C10.toInt())
        }

        column.addView(TextView(this).apply {
            text = "NAITIKx HACK"
            setTextColor(0xFF7CF7C4.toInt())
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        })

        root = TextView(this).apply {
            text = "root: checking"
            setTextColor(0xFF8A8F99.toInt())
            textSize = 12f
            setPadding(0, dp(4), 0, 0)
        }
        column.addView(root)

        status = TextView(this).apply {
            text = "status: idle"
            setTextColor(0xFFC9CED6.toInt())
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(0xFF12151A.toInt(), 10f * d)
        }
        column.addView(status, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(14) })

        addSwitch(column, "ESP master", Config.espEnabled) { Config.espEnabled = it }
        addSwitch(column, "Boxes", Config.drawBox) { Config.drawBox = it }
        addSwitch(column, "Snaplines", Config.drawLine) { Config.drawLine = it }
        addSwitch(column, "Names", Config.drawName) { Config.drawName = it }
        addSwitch(column, "Distance", Config.drawDistance) { Config.drawDistance = it }
        addSwitch(column, "Health bars", Config.drawHealth) { Config.drawHealth = it }
        addSwitch(column, "Aimbot (root)", Config.aimbot, topGap = dp(8)) { Config.aimbot = it }

        startBtn = Button(this).apply {
            text = "START OVERLAY"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else {
                    GamingVisionOverley.start(this@MainActivity)
                    text = "OVERLAY RUNNING"
                }
            }
        }
        column.addView(startBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(22) })

        column.addView(Button(this).apply {
            text = "STOP OVERLAY"
            setOnClickListener {
                GamingVisionOverley.stop(this@MainActivity)
                startBtn.text = "START OVERLAY"
            }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

        return ScrollView(this).apply {
            setBackgroundColor(0xFF0A0C10.toInt())
            isFillViewport = true
            addView(column, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }
    }

    private fun addSwitch(
        parent: LinearLayout,
        label: String,
        initial: Boolean,
        topGap: Int = 0,
        onChange: (Boolean) -> Unit
    ) {
        val sw = Switch(this).apply {
            text = label
            setTextColor(0xFFE6E9ED.toInt())
            textSize = 14f
            gravity = Gravity.CENTER_VERTICAL
            isChecked = initial
            setOnCheckedChangeListener { _, checked -> onChange(checked) }
        }
        parent.addView(sw, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = topGap })
    }

    private fun rounded(fill: Int, radius: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = radius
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
