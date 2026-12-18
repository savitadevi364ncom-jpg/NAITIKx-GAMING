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
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import rikka.shizuku.Shizuku

class FloatingPanelService : Service() {

    private lateinit var wm: WindowManager
    private val ioPool = Executors.newSingleThreadExecutor()
    private val uiHandler = Handler(Looper.getMainLooper())
    private val pollActive = AtomicBoolean(false)

    private var bubbleView: View? = null
    private var panelView: LinearLayout? = null
    private var statsView: TextView? = null
    private var shizukuChip: TextView? = null
    private var rootChip: TextView? = null
    private lateinit var bubbleLayoutParams: WindowManager.LayoutParams

    private var timerActive = false
    private var crosshairActive = false
    private var shizukuModeOn = false
    private var rootModeOn = false
    private var rootStateText = "Root: UNCHECKED"

    private val shizukuPermRequestId = 2048

    private val onBinderUp = Shizuku.OnBinderReceivedListener {
        uiHandler.post { refreshShizukuBinding(announce = false) }
    }

    private val onBinderDown = Shizuku.OnBinderDeadListener {
        shizukuModeOn = false
        uiHandler.post {
            updateModeChips()
            toast("Shizuku binder disconnected")
        }
    }

    private val onPermResult = Shizuku.OnRequestPermissionResultListener { code, grant ->
        if (code != shizukuPermRequestId) return@OnRequestPermissionResultListener
        val granted = grant == PackageManager.PERMISSION_GRANTED
        shizukuModeOn = granted
        if (granted) rootModeOn = false
        uiHandler.post {
            updateModeChips()
            toast(if (granted) "Shizuku permission granted" else "Shizuku permission denied")
        }
    }

    private val accentCyan = Color.rgb(0, 188, 212)
    private val obsidian = Color.rgb(10, 13, 22)
    private val amber = Color.rgb(255, 179, 0)
    private val slate = Color.rgb(24, 31, 46)

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        bindShizukuEvents()
        refreshShizukuBinding(announce = false)
        if (Settings.canDrawOverlays(this)) mountBubble()
    }

    private fun bindShizukuEvents() {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(onBinderUp)
            Shizuku.addBinderDeadListener(onBinderDown)
            Shizuku.addRequestPermissionResultListener(onPermResult)
        }
    }

    private fun unbindShizukuEvents() {
        runCatching {
            Shizuku.removeBinderReceivedListener(onBinderUp)
            Shizuku.removeBinderDeadListener(onBinderDown)
            Shizuku.removeRequestPermissionResultListener(onPermResult)
        }
    }

    private fun px(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun cardDrawable(fill: Int, radiusDp: Int, border: Int = Color.TRANSPARENT): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = px(radiusDp).toFloat()
            if (border != Color.TRANSPARENT) setStroke(px(1), border)
        }

    private fun mountBubble() {
        val sizePx = px(56)
        val screenW = resources.displayMetrics.widthPixels

        val view = ImageView(this).apply {
            setImageResource(R.drawable.naitikx_floating_gold_nx_logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(obsidian)
                setStroke(px(2), amber)
            }
            clipToOutline = true
            alpha = 0.92f
            elevation = px(8).toFloat()
        }

        bubbleLayoutParams = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = screenW - sizePx - px(8)
            y = px(220)
        }

        var originX = 0
        var originY = 0
        var downX = 0f
        var downY = 0f

        view.setOnTouchListener { target, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    originX = bubbleLayoutParams.x
                    originY = bubbleLayoutParams.y
                    downX = ev.rawX
                    downY = ev.rawY
                    target.alpha = 1.0f
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    bubbleLayoutParams.x = originX + (ev.rawX - downX).toInt()
                    bubbleLayoutParams.y = originY + (ev.rawY - downY).toInt()
                    if (target.isAttachedToWindow) wm.updateViewLayout(target, bubbleLayoutParams)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    target.alpha = 0.92f
                    val dragged = abs(ev.rawX - downX) > px(8) || abs(ev.rawY - downY) > px(8)
                    if (!dragged) {
                        togglePanel()
                    } else {
                        val mid = screenW / 2
                        bubbleLayoutParams.x = if (ev.rawX < mid) px(8) else screenW - sizePx - px(8)
                        if (target.isAttachedToWindow) wm.updateViewLayout(target, bubbleLayoutParams)
                    }
                    true
                }
                else -> true
            }
        }

        bubbleView = view
        wm.addView(view, bubbleLayoutParams)
    }

    private fun togglePanel() {
        if (panelView != null) dismissPanel() else openPanel()
    }

    private fun dismissPanel() {
        pollActive.set(false)
        uiHandler.removeCallbacksAndMessages(null)
        statsView = null
        shizukuChip = null
        rootChip = null
        panelView?.let { if (it.isAttachedToWindow) wm.removeView(it) }
        panelView = null
    }

    private fun openPanel() {
        if (!Settings.canDrawOverlays(this)) return
        dismissPanel()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(16), px(16), px(12))
            background = cardDrawable(obsidian, 20, accentCyan)
            elevation = px(12).toFloat()
        }

        root.addView(
            TextView(this).apply {
                text = "NAITIKx OVERLAY"
                textSize = 18f
                setTextColor(amber)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, px(2), 0, px(10))
            }
        )

        val meter = TextView(this).apply {
            text = "Collecting telemetry..."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(px(12), px(10), px(12), px(10))
            background = cardDrawable(slate, 12, amber)
        }
        root.addView(
            meter,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = px(10) }
        )
        statsView = meter

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val actions: List<Pair<String, () -> Unit>> = listOf(
            "Launch Free Fire MAX" to {
                dismissPanel()
                launchGame("com.dts.freefiremax")
            },
            "Launch Minecraft" to {
                dismissPanel()
                launchGame("com.mojang.minecraftpe")
            },
            "Gaming Dashboard" to {
                dismissPanel()
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            (if (timerActive) "Stop Gaming Timer" else "Start Gaming Timer") to {
                val svc = Intent(this, GamingTimerOverlay::class.java)
                if (timerActive) {
                    stopService(svc)
                } else {
                    startService(svc)
                }
                timerActive = !timerActive
                dismissPanel()
            },
            (if (crosshairActive) "Crosshair: ON" else "Crosshair: OFF") to {
                val svc = Intent(this, GamingCrosshair::class.java)
                if (!crosshairActive && Settings.canDrawOverlays(this)) {
                    startService(svc)
                    crosshairActive = true
                } else {
                    stopService(svc)
                    crosshairActive = false
                }
                dismissPanel()
            },
            "Touch Settings" to {
                dismissPanel()
                GamingTouchSettings(this).openDeveloperSettings()
            },
            "Display Settings" to {
                dismissPanel()
                runCatching {
                    startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            },
            "Do Not Disturb" to {
                dismissPanel()
                GamingDND(this).openDNDSettings()
            }
        )

        rootChip = addActionRow(list, rootChipText()) { toggleRoot() }
        shizukuChip = addActionRow(list, shizukuChipText()) { toggleShizuku() }
        actions.forEach { (label, fn) -> addActionRow(list, label, fn) }

        val capHeight = (resources.displayMetrics.heightPixels * 0.45f).toInt()
        root.addView(
            ScrollView(this).apply {
                isVerticalScrollBarEnabled = true
                addView(list)
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, capHeight)
                .apply { bottomMargin = px(10) }
        )

        addActionRow(root, "Close") { dismissPanel() }

        val params = WindowManager.LayoutParams(
            px(292),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }

        panelView = root
        wm.addView(root, params)
        startPolling()
    }

    private fun rootChipText() = if (rootModeOn) "Root: ON" else "Root: OFF"

    private fun shizukuChipText() = when {
        shizukuModeOn -> "Shizuku: ON"
        binderAlive() -> "Shizuku: READY"
        else -> "Shizuku: OFFLINE"
    }

    private fun updateModeChips() {
        rootChip?.text = rootChipText()
        shizukuChip?.text = shizukuChipText()
    }

    private fun binderAlive(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    private fun shizukuGranted(): Boolean = runCatching {
        if (Shizuku.isPreV11()) true
        else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    private fun refreshShizukuBinding(announce: Boolean) {
        if (!binderAlive()) shizukuModeOn = false
        updateModeChips()
        if (announce && binderAlive()) toast("Shizuku binder active")
    }

    private fun toggleShizuku() {
        if (shizukuModeOn) {
            shizukuModeOn = false
            updateModeChips()
            toast("Shizuku mode off")
            return
        }
        if (!binderAlive()) {
            shizukuModeOn = false
            updateModeChips()
            toast("Start Shizuku first")
            return
        }
        if (!shizukuGranted()) {
            runCatching { Shizuku.requestPermission(shizukuPermRequestId) }
            return
        }
        shizukuModeOn = true
        rootModeOn = false
        updateModeChips()
        ioPool.execute {
            val user = execShizuku("cmd activity get-current-user")
            if (user != null) uiHandler.post { toast("Shizuku user: $user") }
        }
    }

    private fun execShizuku(cmd: String): String? {
        if (!shizukuModeOn || !binderAlive() || !shizukuGranted()) return null
        return runCatching {
            val m = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val proc = m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
            val out = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            if (proc.waitFor() == 0) out.trim() else null
        }.getOrNull()
    }

    private fun toggleRoot() {
        if (rootModeOn) {
            rootModeOn = false
            rootStateText = "Root: OFF"
            updateModeChips()
            toast("Root mode off")
            return
        }
        ioPool.execute {
            val ok = execRoot("id")?.contains("uid=0") == true
            uiHandler.post {
                rootModeOn = ok
                if (ok) shizukuModeOn = false
                rootStateText = if (ok) "Root: GRANTED" else "Root: DENIED"
                updateModeChips()
                toast(rootStateText)
            }
        }
    }

    private fun execRoot(cmd: String): String? = runCatching {
        val proc = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
        if (proc.waitFor() == 0) out.trim() else null
    }.getOrNull()

    private fun startPolling() {
        pollActive.set(true)
        ioPool.execute {
            val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            val hz = wm.defaultDisplay?.refreshRate?.toInt() ?: 60

            while (pollActive.get()) {
                val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
                val usedMb = (mem.totalMem - mem.availMem) / (1024 * 1024)
                val totalMb = mem.totalMem / (1024 * 1024)
                val batt = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val temp = (batt?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
                val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) pm.currentThermalStatus else -1
                val rtt = probeRtt("1.1.1.1", 443, 900)
                val mode = when {
                    rootModeOn -> "ROOT"
                    shizukuModeOn && binderAlive() -> "SHIZUKU"
                    else -> "NORMAL"
                }
                val text = "Mode: $mode | ${hz}Hz\nRAM: $usedMb/$totalMb MB | Temp: ${temp}C\nThermal: $thermal | RTT: ${rtt?.let { "${it}ms" } ?: "N/A"}\n$rootStateText"
                uiHandler.post { if (pollActive.get()) statsView?.text = text }
                try {
                    Thread.sleep(1500L)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
    }

    private fun probeRtt(host: String, port: Int, timeoutMs: Int): Long? = runCatching {
        val t0 = System.nanoTime()
        Socket().use { it.connect(InetSocketAddress(host, port), timeoutMs) }
        (System.nanoTime() - t0) / 1_000_000
    }.getOrNull()

    private fun launchGame(pkg: String) {
        if (shizukuModeOn && binderAlive() && shizukuGranted()) {
            ioPool.execute {
                val ok = execShizuku("monkey -p $pkg -c android.intent.category.LAUNCHER 1") != null
                uiHandler.post { if (ok) toast("Launched via Shizuku") else launchFallback(pkg) }
            }
            return
        }
        launchFallback(pkg)
    }

    private fun launchFallback(pkg: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { startActivity(intent) }
            return
        }
        runCatching {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun addActionRow(parent: LinearLayout, label: String, onTap: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(14), px(13), px(10), px(13))
            background = cardDrawable(slate, 12, accentCyan)
            isClickable = true
            setOnClickListener { onTap() }
        }.also { row ->
            parent.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = px(8) }
            )
        }

    override fun onDestroy() {
        pollActive.set(false)
        unbindShizukuEvents()
        dismissPanel()
        ioPool.shutdownNow()
        bubbleView?.let { if (it.isAttachedToWindow) wm.removeView(it) }
        bubbleView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
