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
            Toast.makeText(this, "Shizuku service stop ho gayi.", Toast.
                           
