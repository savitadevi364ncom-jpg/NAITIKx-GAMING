package com.naitik.gaming

import android.app.ActivityManager
import android.app.Service
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import rikka.shizuku.Shizuku

class FloatingPanelService : Service() {

    private lateinit var windowManager: WindowManager

    private var floatingView: TextView? = null
    private var menuView: LinearLayout? = null
    private var telemetryView: TextView? = null
    private var shizukuButtonView: TextView? = null
    private var rootButtonView: TextView? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams

    private val mainHandler = Handler(Looper.getMainLooper())
    private val telemetryActive = AtomicBoolean(false)

    private var timerRunning = false
    private var crosshairRunning = false
    private var shizukuEnabled = false
    private var shizukuBinderReady = false
    private var rootEnabled = false
    private var rootStatusLabel = "Root: UNCHECKED"

    private val shizukuRequestCode = 1001

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        shizukuBinderReady = true
        mainHandler.post {
            syncShizukuState(showToast = false)
        }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shizukuBinderReady = false
        shizukuEnabled = false
        mainHandler.post {
            refreshModeButtons()
            Toast.makeText(this, "Shizuku service stop ho gayi.", Toast.LENGTH_SHORT).show()
        }
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == shizukuRequestCode) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                shizukuEnabled = true
                rootEnabled = false
                refreshModeButtons()
                Toast.makeText(this, "Shizuku permission granted! Mode ON.", Toast.LENGTH_SHORT).show()
            } else {
                shizukuEnabled = false
                refreshModeButtons()
                Toast.makeText(this, "Shizuku permission denied.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val blue = Color.rgb(0, 145, 255)
    private val dark = Color.rgb(12, 16, 29)
    private val gold = Color.rgb(255, 190, 55)
    private val cardBg = Color.rgb(27, 35, 55)

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        registerShizukuListeners()
        syncShizukuState(showToast = false)

        if (Settings.canDrawOverlays(this)) {
            createFloatingButton()
        }
    }

    private fun registerShizukuListeners() {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
    }

    private fun unregisterShizukuListeners() {
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun background(
        color: Int,
        radius: Int,
        strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (strokeColor != Color.TRANSPARENT) {
            setStroke(dp(1), strokeColor)
        }
    }

    private fun createFloatingButton() {
        val button = TextView(this).apply {
            text = "NX"
            textSize = 22f
            setTextColor(gold)
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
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
                    bubbleParams.x = startX + (event.rawX - touchX).toInt()
                    bubbleParams.y = startY + (event.rawY - touchY).toInt()
                    if (view.isAttachedToWindow) {
                        windowManager.updateViewLayout(view, bubbleParams)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val moved = abs(event.rawX - touchX) > dp(8) ||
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
        if (menuView != null) closeMenu() else showMenu()
    }

    private fun closeMenu() {
        stopTelemetryLoop()
        telemetryView = null
        shizukuButtonView = null
        rootButtonView = null

        menuView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }
        menuView = null
    }

    private fun showMenu() {
        if (!Settings.canDrawOverlays(this)) return
        if (menuView != null) closeMenu()

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
            background = background(dark, 22, blue)
            elevation = dp(12).toFloat()
        }

        val heading = TextView(this).apply {
            text = "👑 NAITIKX LAUNCHER"
            textSize = 19f
            setTextColor(gold)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(10))
        }
        menu.addView(heading)

        val telemetryBox = TextView(this).apply {
            text = "Telemetry: loading..."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = background(cardBg, 12, gold)
        }
        menu.addView(
            telemetryBox,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        )
        telemetryView = telemetryBox

        val scrollContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        addMenuButton(scrollContainer, "⚡  Launch Free Fire MAX") {
            closeMenu()
            launchPackage("com.dts.freefiremax")
        }

        addMenuButton(scrollContainer, "🧱  Launch Minecraft") {
            closeMenu()
            launchPackage("com.mojang.minecraftpe")
        }

        rootButtonView = addMenuButton(scrollContainer, rootButtonLabel()) {
            toggleRootMode()
        }

        shizukuButtonView = addMenuButton(scrollContainer, shizukuButtonLabel()) {
            toggleShizukuMode()
        }

        addMenuButton(scrollContainer, "🎮  Gaming Dashboard") {
            closeMenu()
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }

        addMenuButton(scrollContainer, if (timerRunning) "⏱  Stop Gaming Timer" else "⏱  Gaming Timer") {
            val intent = Intent(this, GamingTimerOverlay::class.java)
            if (!timerRunning) {
                startService(intent)
                timerRunning = true
            } else {
                stopService(intent)
                timerRunning = false
            }
            closeMenu()
        }

        addMenuButton(scrollContainer, if (crosshairRunning) "🎯  Crosshair: ON" else "🎯  Crosshair: OFF") {
            val intent = Intent(this, GamingCrosshair::class.java)
            if (!crosshairRunning) {
                if (Settings.canDrawOverlays(this)) {
                    startService(intent)
                    crosshairRunning = true
                }
            } else {
                stopService(intent)
                crosshairRunning = false
            }
            closeMenu()
        }

        addMenuButton(scrollContainer, "👆  Touch Settings") {
            closeMenu()
            GamingTouchSettings(this).openDeveloperSettings()
        }

        addMenuButton(scrollContainer, "🖥  Display Settings") {
            closeMenu()
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }

        addMenuButton(scrollContainer, "🔕  Do Not Disturb") {
            closeMenu()
            GamingDND(this).openDNDSettings()
        }

        val scrollView = ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
            addView(scrollContainer)
        }

        val maxScrollHeight = (resources.displayMetrics.heightPixels * 0.45f).toInt()
        menu.addView(
            scrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                maxScrollHeight
            ).apply { bottomMargin = dp(10) }
        )

        addMenuButton(menu, "✕  Close Menu") {
            closeMenu()
        }

        val params = WindowManager.LayoutParams(
            dp(295),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        menuView = menu
        windowManager.addView(menu, params)
        startTelemetryLoop()
    }

    private fun rootButtonLabel(): String =
        if (rootEnabled) "🔓  Root Mode: ON" else "🔒  Root Mode: OFF"

    private fun shizukuButtonLabel(): String = when {
        shizukuEnabled -> "🛡  Shizuku Mode: ON"
        isShizukuBinderReady() -> "🛡  Shizuku: Ready (OFF)"
        else -> "🛡  Shizuku: No Binder"
    }

    private fun refreshModeButtons() {
        rootButtonView?.text = rootButtonLabel()
        shizukuButtonView?.text = shizukuButtonLabel()
    }

    private fun isShizukuBinderReady(): Boolean = runCatching {
        Shizuku.pingBinder()
    }.getOrDefault(false)

    private fun hasShizukuPermission(): Boolean = runCatching {
        if (Shizuku.isPreV11()) true
        else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    private fun syncShizukuState(showToast: Boolean) {
        shizukuBinderReady = isShizukuBinderReady()
        if (!shizukuBinderReady) {
            shizukuEnabled = false
        }
        refreshModeButtons()
        if (showToast && shizukuBinderReady) {
            Toast.makeText(this, "Shizuku binder connected!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleShizukuMode() {
        if (shizukuEnabled) {
            shizukuEnabled = false
            refreshModeButtons()
            Toast.makeText(this, "Shizuku Mode OFF", Toast.LENGTH_SHORT).show()
            return
        }

        if (!isShizukuBinderReady()) {
            shizukuEnabled = false
            refreshModeButtons()
            Toast.makeText(
                this,
                "Shizuku app/service running nahi hai. Wireless ADB se start karo.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (!hasShizukuPermission()) {
            runCatching {
                Shizuku.requestPermission(shizukuRequestCode)
            }.onFailure {
                Toast.makeText(this, "Shizuku permission prompt open nahi ho saka.", Toast.LENGTH_SHORT).show()
            }
            return
        }

        shizukuEnabled = true
        rootEnabled = false
        refreshModeButtons()
        applyShizukuGamingCheck()
        Toast.makeText(this, "Shizuku Mode ON (ADB ready)", Toast.LENGTH_SHORT).show()
    }

    private fun applyShizukuGamingCheck() {
        Thread {
            val output = runShizukuShell("cmd activity get-current-user || dumpsys activity activities | head -n 1")
            mainHandler.post {
                if (output != null) {
                    Toast.makeText(this, "Shizuku ADB OK: ${output.take(40)}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun runShizukuShell(command: String): String? {
        if (!shizukuEnabled || !isShizukuBinderReady() || !hasShizukuPermission()) return null
        return runCatching {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            @Suppress("UNCHECKED_CAST")
            val process = method.invoke(
                null,
                arrayOf("sh", "-c", command),
                null,
                null
            ) as Process
            val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            if (code == 0) text.trim() else null
        }.getOrNull()
    }

    private fun toggleRootMode() {
        if (rootEnabled) {
            rootEnabled = false
            rootStatusLabel = "Root: OFF"
            refreshModeButtons()
            Toast.makeText(this, "Root Mode OFF", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Checking su root access...", Toast.LENGTH_SHORT).show()

        Thread {
            val result = runRootCommand("id")
            val hasRoot = result?.contains("uid=0") == true

            mainHandler.post {
                if (hasRoot) {
                    rootEnabled = true
                    shizukuEnabled = false
                    rootStatusLabel = "Root: GRANTED"
                    Toast.makeText(this, "Root access granted (uid=0)", Toast.LENGTH_SHORT).show()
                } else {
                    rootEnabled = false
                    rootStatusLabel = "Root: DENIED/NONE"
                    Toast.makeText(
                        this,
                        "Phone rooted nahi hai ya Magisk/KernelSU ne deny kiya.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                refreshModeButtons()
            }
        }.start()
    }

    private fun runRootCommand(command: String): String? = runCatching {
        val process = ProcessBuilder("su", "-c", command)
            .redirectErrorStream(true)
            .start()
        val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
        val exitCode = process.waitFor()
        if (exitCode == 0) output.trim() else null
    }.getOrNull()

    private fun startTelemetryLoop() {
        stopTelemetryLoop()
        telemetryActive.set(true)

        Thread {
            val activityManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            val powerManager = getSystemService(POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            val displayHz = windowManager.defaultDisplay?.refreshRate?.toInt() ?: 60

            while (telemetryActive.get()) {
                val mem = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }
                val usedMb = (mem.totalMem - mem.availMem) / (1024 * 1024)
                val totalMb = mem.totalMem / (1024 * 1024)

                val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val tempC = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f

                val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    powerManager.currentThermalStatus
                } else {
                    -1
                }

                val pingMs = measurePingMs("1.1.1.1", 443, 1000)
                val binderLive = isShizukuBinderReady()
                val modeLabel = when {
                    rootEnabled -> "ROOT (uid=0)"
                    shizukuEnabled && binderLive -> "Shizuku (ACTIVE)"
                    binderLive -> "Shizuku (READY)"
                    else -> "Standard"
                }

                val summary = "Mode: $modeLabel | Hz: ${displayHz}Hz\n" +
                    "RAM: ${usedMb}/${totalMb} MB | Temp: ${tempC}°C\n" +
                    "Thermal: $thermal | Ping: ${pingMs?.let { "${it}ms" } ?: "N/A"}\n" +
                    "$rootStatusLabel"

                mainHandler.post {
                    if (telemetryActive.get()) {
                        telemetryView?.text = summary
                    }
                }

                try {
                    Thread.sleep(1500L)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }.start()
    }

    private fun stopTelemetryLoop() {
        telemetryActive.set(false)
        mainHandler.removeCallbacksAndMessages(null)
    }

    private fun measurePingMs(host: String, port: Int, timeoutMs: Int): Long? = runCatching {
        val start = System.nanoTime()
        Socket().use { it.connect(InetSocketAddress(host, port), timeoutMs) }
        (System.nanoTime() - start) / 1_000_000
    }.getOrNull()

    private fun launchPackage(packageName: String) {
        if (shizukuEnabled && isShizukuBinderReady() && hasShizukuPermission()) {
            Thread {
                val cmdResult = runShizukuShell("monkey -p $packageName -c android.intent.category.LAUNCHER 1")
                mainHandler.post {
                    if (cmdResult != null) {
                        Toast.makeText(this, "Launched via Shizuku", Toast.LENGTH_SHORT).show()
                    } else {
                        launchViaIntentFallback(packageName)
                    }
       
