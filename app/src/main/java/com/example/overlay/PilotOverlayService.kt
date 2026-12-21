package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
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
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.AssistantState
import com.example.core.OverlayUiState
import com.example.core.PilotConfig
import com.example.core.StepStatus
import com.example.core.WorkMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Skydive-style persistent Foreground Service hosting:
 * 1. Draggable edge-snapping floating bubble (with long-press mode switch)
 * 2. Expandable mini panel (live transcript, step plan, stop, mode switch, approvals)
 * 3. Transparent pass-through visual feedback canvas (virtual cursor, ripple, highlight, swipe arrow)
 */
class PilotOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager

    private var bubbleView: View? = null
    private var bubbleDot: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var miniPanelView: LinearLayout? = null
    private var miniPanelParams: WindowManager.LayoutParams? = null
    private var feedbackCanvasView: OverlayFeedbackView? = null

    private var panelStatusText: TextView? = null
    private var panelTranscriptText: TextView? = null
    private var panelStepsText: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForegroundSafely()

        if (Settings.canDrawOverlays(this)) {
            attachFeedbackOverlay()
            attachFloatingBubble()
            OverlayStateBus.updateState { it.copy(isSystemOverlayRunning = true) }
        } else {
            Log.w(TAG, "SYSTEM_ALERT_WINDOW not granted; running notification-only.")
        }

        scope.launch {
            OverlayStateBus.state.collectLatest { state ->
                renderBubbleState(state)
                feedbackCanvasView?.updateOverlayState(state)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_MODE -> {
                OverlayStateBus.emitModeToggle()
            }
        }
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PilotOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        val modeIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, PilotOverlayService::class.java).apply { action = ACTION_TOGGLE_MODE },
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, PilotConfig.CHANNEL_OVERLAY)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("${PilotConfig.APP_NAME} aktif")
            .setContentText(PilotConfig.SLOGAN_TR)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, getString(R.string.notif_toggle_mode_action), modeIntent)
            .addAction(0, getString(R.string.notif_stop_action), stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                PilotConfig.NOTIF_ID_OVERLAY,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(PilotConfig.NOTIF_ID_OVERLAY, notification)
        }
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun attachFeedbackOverlay() {
        val view = OverlayFeedbackView(this)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        feedbackCanvasView = view
        try {
            windowManager.addView(view, params)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to attach feedback overlay", e)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachFloatingBubble() {
        val dp = { v: Int ->
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#EE0D1420"))
                setStroke(dp(2), Color.parseColor("#22D3EE"))
            }
            elevation = dp(8).toFloat()
        }

        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#22D3EE"))
            }
        }
        container.addView(dot, LinearLayout.LayoutParams(dp(16), dp(16)))
        bubbleDot = dot

        val params = WindowManager.LayoutParams(
            dp(54),
            dp(54),
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = resources.displayMetrics.widthPixels - dp(70)
            y = resources.displayMetrics.heightPixels / 3
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        var downTime = 0L

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    downTime = System.currentTimeMillis()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    windowManager.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val holdMs = System.currentTimeMillis() - downTime
                    if (!moved && holdMs >= 550L) {
                        // Long-press toggles Background / On-Screen mode
                        OverlayStateBus.emitModeToggle()
                    } else if (!moved) {
                        toggleMiniPanel()
                    } else {
                        // Snap to nearest horizontal screen edge
                        val screenW = resources.displayMetrics.widthPixels
                        params.x = if (params.x + container.width / 2 < screenW / 2) dp(12) else screenW - dp(66)
                        windowManager.updateViewLayout(container, params)
                    }
                    true
                }
                else -> false
            }
        }

        bubbleView = container
        bubbleParams = params
        try {
            windowManager.addView(container, params)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to attach floating bubble", e)
        }
    }

    private fun toggleMiniPanel() {
        val existing = miniPanelView
        if (existing != null) {
            windowManager.removeView(existing)
            miniPanelView = null
            return
        }

        val dp = { v: Int ->
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#F20D1420"))
                setStroke(dp(1), Color.parseColor("#24344E"))
            }
        }

        val statusTv = TextView(this).apply {
            setTextColor(Color.parseColor("#22D3EE"))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            text = "${PilotConfig.APP_NAME} • Hazır"
        }
        val transcriptTv = TextView(this).apply {
            setTextColor(Color.parseColor("#EAF2FA"))
            textSize = 13f
            setPadding(0, dp(6), 0, dp(6))
            text = "Komut bekleniyor…"
        }
        val stepsTv = TextView(this).apply {
            setTextColor(Color.parseColor("#94A8C4"))
            textSize = 12f
            setPadding(0, 0, 0, dp(8))
        }

        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            val stopBtn = Button(this@PilotOverlayService).apply {
                text = "Durdur"
                setOnClickListener {
                    OverlayStateBus.emitUserTouchInterrupt("Baloncuktan durduruldu")
                }
            }
            val modeBtn = Button(this@PilotOverlayService).apply {
                text = "Mod"
                setOnClickListener {
                    OverlayStateBus.emitModeToggle()
                }
            }
            addView(stopBtn, LinearLayout.LayoutParams(0, dp(48), 1f))
            addView(modeBtn, LinearLayout.LayoutParams(0, dp(48), 1f))
        }

        panel.addView(statusTv)
        panel.addView(transcriptTv)
        panel.addView(stepsTv)
        panel.addView(actionsRow)

        panelStatusText = statusTv
        panelTranscriptText = transcriptTv
        panelStepsText = stepsTv

        val params = WindowManager.LayoutParams(
            resources.displayMetrics.widthPixels - dp(48),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(90)
        }

        miniPanelView = panel
        miniPanelParams = params
        try {
            windowManager.addView(panel, params)
            renderBubbleState(OverlayStateBus.state.value)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show mini panel", e)
        }
    }

    private fun renderBubbleState(state: OverlayUiState) {
        val colorHex = when (state.assistantState) {
            AssistantState.IDLE -> "#38BDF8"
            AssistantState.LISTENING -> "#22D3EE"
            AssistantState.THINKING -> "#06B6D4"
            AssistantState.ACTING -> "#10B981"
            AssistantState.WAITING_CONFIRMATION -> "#F59E0B"
            AssistantState.STOPPED, AssistantState.ERROR -> "#F43F5E"
        }
        val color = Color.parseColor(colorHex)

        val bgDot = bubbleDot?.background as? GradientDrawable
        bgDot?.setColor(color)

        val isBgMode = state.workMode == WorkMode.BACKGROUND
        bubbleView?.alpha = if (isBgMode) 0.45f else 1.0f
        feedbackCanvasView?.visibility = if (isBgMode) View.GONE else View.VISIBLE

        panelStatusText?.text = "${PilotConfig.APP_NAME} • ${state.assistantState.name}"
        panelStatusText?.setTextColor(color)
        panelTranscriptText?.text = state.transcript.ifBlank {
            state.spokenReply.ifBlank { "Komut bekleniyor…" }
        }
        panelStepsText?.text = if (state.steps.isEmpty()) {
            ""
        } else {
            state.steps.joinToString("\n") { step ->
                val mark = when (step.status) {
                    StepStatus.COMPLETED -> "✓"
                    StepStatus.RUNNING -> "●"
                    StepStatus.FAILED -> "✕"
                    else -> "○"
                }
                "$mark ${step.index}. ${step.title}"
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        listOf(bubbleView, miniPanelView, feedbackCanvasView).forEach { v ->
            if (v != null) {
                try {
                    windowManager.removeView(v)
                } catch (_: Exception) {
                }
            }
        }
        OverlayStateBus.updateState { it.copy(isSystemOverlayRunning = false) }
        super.onDestroy()
    }

    private class OverlayFeedbackView(context: Context) : View(context) {
        private var currentState: OverlayUiState = OverlayUiState()
        private val cursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#22D3EE")
        }
        private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#9922D3EE")
        }
        private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.parseColor("#22D3EE")
        }
        private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#DD083344")
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
        }

        fun updateOverlayState(state: OverlayUiState) {
            currentState = state
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            currentState.activeHighlight?.let { hl ->
                val rect = RectF(
                    hl.boundsNormalized.left * w,
                    hl.boundsNormalized.top * h,
                    hl.boundsNormalized.right * w,
                    hl.boundsNormalized.bottom * h
                )
                canvas.drawRoundRect(rect, 20f, 20f, boxPaint)
                if (hl.label.isNotBlank()) {
                    val tw = textPaint.measureText(hl.label)
                    val tagRect = RectF(
                        rect.left,
                        (rect.top - 50f).coerceAtLeast(16f),
                        rect.left + tw + 28f,
                        (rect.top - 4f).coerceAtLeast(62f)
                    )
                    canvas.drawRoundRect(tagRect, 12f, 12f, labelBgPaint)
                    canvas.drawText(hl.label, tagRect.left + 14f, tagRect.bottom - 14f, textPaint)
                }
            }

            currentState.activeSwipe?.let { sw ->
                canvas.drawLine(
                    sw.fromNormalizedX * w,
                    sw.fromNormalizedY * h,
                    sw.toNormalizedX * w,
                    sw.toNormalizedY * h,
                    ripplePaint
                )
            }

            if (currentState.cursorVisible) {
                val cx = currentState.cursorX * w
                val cy = currentState.cursorY * h
                canvas.drawCircle(cx, cy, 20f, cursorPaint)
                canvas.drawCircle(cx, cy, 40f, ripplePaint)
            }
        }
    }

    companion object {
        private const val TAG = "PilotOverlay"
        const val ACTION_STOP = "com.example.overlay.STOP"
        const val ACTION_TOGGLE_MODE = "com.example.overlay.TOGGLE_MODE"
    }
}
