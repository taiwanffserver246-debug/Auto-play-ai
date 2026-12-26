package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AxionRepository
import com.example.engine.PianoPlaybackEngine
import com.example.engine.PlaybackState
import com.example.engine.PlaybackStatus
import com.example.engine.RobloxSheetParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Foreground Service managing the movable SYSTEM_ALERT_WINDOW floating piano controller.
 * Provides Play/Pause, Stop, Speed (0.5x-2.0x), Transpose, Current Note, Progress Bar,
 * authorized Roblox Read Box trigger, Minimize pill toggle, and Close button.
 */
class FloatingPlayerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var engine: PianoPlaybackEngine
    private lateinit var repository: AxionRepository

    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isMinimized = false
    private var overlayOpacity = 0.94f

    // Overlay widgets updated reactively from PlaybackState
    private var expandedContainer: LinearLayout? = null
    private var minimizedContainer: LinearLayout? = null
    private var noteBadgeText: TextView? = null
    private var sheetTitleText: TextView? = null
    private var statusDotView: View? = null
    private var progressBar: ProgressBar? = null
    private var playPauseBtn: TextView? = null
    private var speedLabel: TextView? = null
    private var transposeLabel: TextView? = null
    private var miniNoteText: TextView? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        engine = PianoPlaybackEngine.getInstance(applicationContext)
        repository = AxionRepository.getInstance(applicationContext)

        createNotificationChannel()
        startForegroundCompat(buildNotification(engine.state.value))

        serviceScope.launch {
            repository.settings.collectLatest { settings ->
                overlayOpacity = settings.floatingOpacity
                overlayView?.alpha = overlayOpacity
                if (settings.floatingCompactMode && !isMinimized) {
                    applyMinimizedState(true)
                }
            }
        }

        serviceScope.launch {
            engine.state.collectLatest { state ->
                updateOverlayUi(state)
                updateNotification(state)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PLAY_PAUSE -> engine.togglePlayPause()
            ACTION_STOP_PLAYBACK -> engine.stop(recordHistory = true)
            ACTION_SHOW, null -> {
                if (!Settings.canDrawOverlays(this)) {
                    engine.setStatusMessage("Grant Display Over Other Apps permission first")
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (overlayView == null) {
                    showFloatingOverlay()
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        removeFloatingOverlay()
        engine.setFloatingActive(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showFloatingOverlay() {
        try {
            val view = buildOverlayHierarchy()
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(20)
                y = dp(120)
            }

            overlayView = view
            layoutParams = params
            view.alpha = overlayOpacity
            attachDragListener(view)
            windowManager.addView(view, params)
            engine.setFloatingActive(true)
            updateOverlayUi(engine.state.value)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to add floating window overlay", e)
            engine.setStatusMessage("Floating window blocked by system: ${e.localizedMessage}")
            stopSelf()
        }
    }

    private fun removeFloatingOverlay() {
        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
                // Already removed
            }
        }
        overlayView = null
        layoutParams = null
    }

    private fun buildOverlayHierarchy(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Expanded Control Panel
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            minimumWidth = dp(268)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#E60D0D18"))
                setStroke(dp(1), Color.parseColor("#6600E5FF"))
            }
        }

        // Header Row: status dot, title, minimize, close
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusDotView = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(9), dp(9)).apply {
                marginEnd = dp(8)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#00E5FF"))
            }
        }
        sheetTitleText = TextView(this).apply {
            text = "AXION Piano AI"
            setTextColor(Color.parseColor("#F4F5FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val minBtn = makeChipButton("—", "#212136", "#9EA2BC") {
            applyMinimizedState(true)
        }
        val closeBtn = makeChipButton("✕", "#381014", "#FF5252") {
            stopSelf()
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).marginStart = dp(4)
        }

        header.addView(statusDotView)
        header.addView(sheetTitleText)
        header.addView(minBtn)
        header.addView(closeBtn)

        // Current Note + Progress Bar
        val noteRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(6))
        }
        noteBadgeText = TextView(this).apply {
            text = "—"
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            minWidth = dp(64)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#0A2E38"))
                setStroke(dp(1), Color.parseColor("#8800E5FF"))
            }
        }
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progress = 0
            layoutParams = LinearLayout.LayoutParams(0, dp(6), 1f).apply {
                marginStart = dp(10)
            }
        }
        noteRow.addView(noteBadgeText)
        noteRow.addView(progressBar)

        // Primary Transport Row: Play/Pause, Stop, Read Box
        val transportRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(6))
        }
        playPauseBtn = makeActionButton("PLAY", "#00E5FF", "#06060B") {
            engine.togglePlayPause()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1.2f)
        }
        val stopBtn = makeActionButton("STOP", "#28143E", "#C77DFF") {
            engine.stop(recordHistory = true)
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 0.9f).apply {
                marginStart = dp(6)
            }
        }
        val readBoxBtn = makeActionButton("READ", "#1A2233", "#F4F5FA") {
            val svc = AxionAccessibilityService.instance
            if (svc == null) {
                engine.setStatusMessage("Enable AXION Accessibility Service to read Roblox box")
            } else {
                val raw = svc.readVisibleRobloxPasteBox()
                if (raw.isNullOrBlank()) {
                    engine.setStatusMessage("No visible paste box found")
                } else {
                    val parsed = RobloxSheetParser.parse(raw, fallbackTitle = "Roblox Box Sheet")
                    if (parsed.events.isNotEmpty()) {
                        engine.setLastReadBoxText(raw)
                        engine.loadParsedSheet(0L, parsed.title, parsed.events, "Roblox Box")
                    } else {
                        engine.setStatusMessage("Box read, no playable notes detected")
                    }
                }
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 0.9f).apply {
                marginStart = dp(6)
            }
        }
        transportRow.addView(playPauseBtn)
        transportRow.addView(stopBtn)
        transportRow.addView(readBoxBtn)

        // Speed & Transpose Stepper Row
        val tuneRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val spdMinus = makeChipButton("−", "#1E1E30", "#00E5FF") { engine.adjustSpeed(-0.1f) }
        speedLabel = TextView(this).apply {
            text = "1.0x"
            setTextColor(Color.parseColor("#F4F5FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(dp(6), 0, dp(6), 0)
        }
        val spdPlus = makeChipButton("+", "#1E1E30", "#00E5FF") { engine.adjustSpeed(0.1f) }

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }

        val trMinus = makeChipButton("♭", "#1E1E30", "#C77DFF") { engine.adjustTranspose(-1) }
        transposeLabel = TextView(this).apply {
            text = "T:0"
            setTextColor(Color.parseColor("#F4F5FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(dp(6), 0, dp(6), 0)
        }
        val trPlus = makeChipButton("♯", "#1E1E30", "#C77DFF") { engine.adjustTranspose(1) }

        tuneRow.addView(spdMinus)
        tuneRow.addView(speedLabel)
        tuneRow.addView(spdPlus)
        tuneRow.addView(spacer)
        tuneRow.addView(trMinus)
        tuneRow.addView(transposeLabel)
        tuneRow.addView(trPlus)

        card.addView(header)
        card.addView(noteRow)
        card.addView(transportRow)
        card.addView(tuneRow)

        // Minimized Floating Pill
        val mini = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(24).toFloat()
                setColor(Color.parseColor("#EB0D0D18"))
                setStroke(dp(1), Color.parseColor("#AA9D4EDD"))
            }
            setOnClickListener { applyMinimizedState(false) }
        }
        miniNoteText = TextView(this).apply {
            text = "AXION • —"
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.MONOSPACE
        }
        mini.addView(miniNoteText)

        expandedContainer = card
        minimizedContainer = mini
        root.addView(card)
        root.addView(mini)
        return root
    }

    private fun applyMinimizedState(minimize: Boolean) {
        isMinimized = minimize
        expandedContainer?.visibility = if (minimize) View.GONE else View.VISIBLE
        minimizedContainer?.visibility = if (minimize) View.VISIBLE else View.GONE
        overlayView?.let {
            try {
                windowManager.updateViewLayout(it, layoutParams)
            } catch (_: Exception) {
            }
        }
    }

    private fun updateOverlayUi(state: PlaybackState) {
        sheetTitleText?.text = state.sheetTitle
        noteBadgeText?.text = state.currentRawToken
        miniNoteText?.text = "AXION • ${state.currentRawToken}"
        progressBar?.progress = (state.progress * 1000).toInt()
        speedLabel?.text = String.format(Locale.US, "%.1fx", state.speed)
        transposeLabel?.text = if (state.transpose > 0) "T:+${state.transpose}" else "T:${state.transpose}"

        val isPlaying = state.status == PlaybackStatus.PLAYING
        playPauseBtn?.text = if (isPlaying) "PAUSE" else "PLAY"

        val dotColor = when {
            isPlaying -> Color.parseColor("#00E676")
            state.status == PlaybackStatus.PAUSED -> Color.parseColor("#FFB300")
            state.robloxDetected -> Color.parseColor("#00E5FF")
            else -> Color.parseColor("#9D4EDD")
        }
        (statusDotView?.background as? GradientDrawable)?.setColor(dotColor)
    }

    private fun makeActionButton(label: String, bgHex: String, fgHex: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(fgHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor(bgHex))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun makeChipButton(label: String, bgHex: String, fgHex: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(fgHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(28))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor(bgHex))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun attachDragListener(target: View) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        target.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = lp.x
                    initialY = lp.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 6 || kotlin.math.abs(dy) > 6) {
                        moved = true
                        lp.x = initialX + dx
                        lp.y = initialY + dy
                        try {
                            windowManager.updateViewLayout(target, lp)
                        } catch (_: Exception) {
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved && isMinimized) {
                        applyMinimizedState(false)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_player),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_player_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(state: PlaybackState): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val toggleIntent = PendingIntent.getService(
            this, 1,
            Intent(this, FloatingPlayerService::class.java).apply { action = ACTION_TOGGLE_PLAY_PAUSE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val closeIntent = PendingIntent.getService(
            this, 2,
            Intent(this, FloatingPlayerService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val playLabel = if (state.status == PlaybackStatus.PLAYING) "Pause" else "Play"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("AXION Piano AI • ${state.sheetTitle}")
            .setContentText("Note: ${state.currentRawToken} | ${String.format(Locale.US, "%.1fx", state.speed)} | T:${state.transpose}")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, playLabel, toggleIntent)
            .addAction(0, "Close", closeIntent)
            .build()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(state: PlaybackState) {
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        private const val TAG = "FloatingPlayerService"
        private const val CHANNEL_ID = "axion_floating_player"
        private const val NOTIFICATION_ID = 4401

        const val ACTION_SHOW = "com.example.action.SHOW_FLOATING"
        const val ACTION_STOP_SERVICE = "com.example.action.STOP_FLOATING_SERVICE"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.action.TOGGLE_PLAY_PAUSE"
        const val ACTION_STOP_PLAYBACK = "com.example.action.STOP_PLAYBACK"

        fun startOverlay(context: Context) {
            val intent = Intent(context, FloatingPlayerService::class.java).apply {
                action = ACTION_SHOW
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopOverlay(context: Context) {
            val intent = Intent(context, FloatingPlayerService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            context.startService(intent)
        }
    }
}
