package com.example.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.core.AssistantState
import com.example.core.PilotConfig
import com.example.core.ScreenSnapshot
import com.example.core.UiNodeInfo
import com.example.overlay.OverlayStateBus
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

/**
 * Primary perception & action layer for Pilot.
 *
 * Synthetic vs User Touch Discrimination:
 * - Before dispatching any automated gesture, [isSyntheticGestureActive] is set true and
 *   [lastSyntheticGestureMs] is stamped.
 * - Real user touch/click events arriving outside the active synthetic window (and while
 *   automation is running) trigger an immediate emergency halt: gesture cancellation,
 *   queue freeze, haptic pulse, and a "Devam edeyim mi?" prompt via [OverlayStateBus].
 */
class PilotAccessibilityService : AccessibilityService() {

    private val isSyntheticGestureActive = AtomicBoolean(false)
    private val lastSyntheticGestureMs = AtomicLong(0L)
    private val automationRunning = AtomicBoolean(false)

    private val sensitiveCardRegex = Regex("\\b(?:\\d[ -]*?){13,19}\\b")
    private val sensitiveKeywords = listOf(
        "şifre", "password", "parola", "otp", "doğrulama kodu", "verification code",
        "cvv", "cvc", "kart no", "card number", "iban", "pin kodu", "sms kodu"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        OverlayStateBus.updateState { it.copy(isAccessibilityConnected = true) }
        Log.d(TAG, "PilotAccessibilityService connected")
        captureUiSnapshot()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instanceRef = null
        OverlayStateBus.updateState { it.copy(isAccessibilityConnected = false) }
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString().orEmpty()

        // Ignore Pilot's own overlay window events so model never reacts to its own cursor/bubble.
        if (pkg == packageName) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_TOUCH_INTERACTION_START,
            AccessibilityEvent.TYPE_VIEW_CLICKED,
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (automationRunning.get() && isLikelyUserTouch()) {
                    Log.w(TAG, "Real user touch detected during automation ($pkg) -> INSTANT STOP")
                    triggerInstantStop("Kullanıcı ekrana dokundu")
                } else {
                    captureUiSnapshot()
                }
            }
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                captureUiSnapshot()
            }
            else -> Unit
        }
    }

    override fun onInterrupt() {
        triggerInstantStop("Erişilebilirlik servisi kesintiye uğradı")
    }

    fun setAutomationRunning(running: Boolean) {
        automationRunning.set(running)
    }

    private fun isLikelyUserTouch(): Boolean {
        if (isSyntheticGestureActive.get()) return false
        val elapsed = System.currentTimeMillis() - lastSyntheticGestureMs.get()
        return elapsed > PilotConfig.SYNTHETIC_GESTURE_GRACE_MS
    }

    private fun triggerInstantStop(reason: String) {
        automationRunning.set(false)
        vibrateShort()
        OverlayStateBus.updateState {
            it.copy(
                assistantState = AssistantState.STOPPED,
                showResumePrompt = true,
                transcript = "Durduruldu: $reason"
            )
        }
        OverlayStateBus.emitUserTouchInterrupt(reason)
    }

    private fun vibrateShort() {
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(60L)
            }
        } catch (_: Exception) {
        }
    }

    /**
     * Reads the active window UI tree into a lightweight semantic representation,
     * masking password, OTP, and card-number fields locally before leaving the device.
     */
    fun captureUiSnapshot(): ScreenSnapshot {
        val root = rootInActiveWindow ?: return ScreenSnapshot(
            packageName = "unknown",
            windowTitle = "",
            nodes = emptyList(),
            sensitiveFieldDetected = false
        ).also { OverlayStateBus.updateSnapshot(it) }

        val dm = resources.displayMetrics
        val width = dm.widthPixels.coerceAtLeast(1)
        val height = dm.heightPixels.coerceAtLeast(1)
        val pkg = root.packageName?.toString().orEmpty()
        val nodes = mutableListOf<UiNodeInfo>()
        var sensitiveFound = false
        var counter = 0

        fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 14 || counter >= 60) return
            val nodePkg = node.packageName?.toString().orEmpty()
            // Never ingest Pilot's own overlay UI nodes.
            if (nodePkg == packageName && depth > 0) return

            val rect = Rect()
            node.getBoundsInScreen(rect)
            val rawText = node.text?.toString().orEmpty()
            val rawDesc = node.contentDescription?.toString().orEmpty()
            val hint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                node.hintText?.toString().orEmpty()
            } else ""

            val combined = "$rawText $rawDesc $hint".lowercase()
            val isSensitive = node.isPassword ||
                sensitiveCardRegex.containsMatchIn(rawText) ||
                sensitiveKeywords.any { kw -> combined.contains(kw) }

            if (isSensitive) {
                sensitiveFound = true
            }

            val interesting = node.isClickable || node.isEditable ||
                rawText.isNotBlank() || rawDesc.isNotBlank() || isSensitive

            if (interesting && rect.width() > 8 && rect.height() > 8) {
                val role = node.className?.toString()?.substringAfterLast('.') ?: "View"
                nodes.add(
                    UiNodeInfo(
                        id = "n${++counter}",
                        role = role,
                        text = if (isSensitive) "[MASKELİ]" else rawText,
                        contentDescription = if (isSensitive) "[MASKELİ]" else rawDesc,
                        bounds = RectF(
                            rect.left.toFloat() / width,
                            rect.top.toFloat() / height,
                            rect.right.toFloat() / width,
                            rect.bottom.toFloat() / height
                        ),
                        isClickable = node.isClickable,
                        isEditable = node.isEditable,
                        isSensitive = isSensitive
                    )
                )
            }

            for (i in 0 until node.childCount) {
                traverse(node.getChild(i), depth + 1)
            }
        }

        traverse(root, 0)
        val snapshot = ScreenSnapshot(
            packageName = pkg,
            windowTitle = nodes.firstOrNull { it.text.isNotBlank() }?.text.orEmpty(),
            nodes = nodes,
            sensitiveFieldDetected = sensitiveFound,
            isFlagSecure = pkg.contains("bank", ignoreCase = true) && nodes.isEmpty(),
            widthPx = width,
            heightPx = height
        )
        OverlayStateBus.updateSnapshot(snapshot)
        return snapshot
    }

    suspend fun performNormalizedTap(nx: Float, ny: Float): Boolean {
        val dm = resources.displayMetrics
        val px = (nx.coerceIn(0.02f, 0.98f) * dm.widthPixels)
        val py = (ny.coerceIn(0.02f, 0.98f) * dm.heightPixels)

        OverlayStateBus.showCursor(nx, ny)
        OverlayStateBus.triggerRipple(nx, ny)

        val path = Path().apply { moveTo(px, py) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 65L)
        return dispatchSyntheticGesture(GestureDescription.Builder().addStroke(stroke).build())
    }

    suspend fun performNormalizedSwipe(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        durationMs: Long = 320L
    ): Boolean {
        val dm = resources.displayMetrics
        val sx = x1.coerceIn(0.05f, 0.95f) * dm.widthPixels
        val sy = y1.coerceIn(0.05f, 0.95f) * dm.heightPixels
        val ex = x2.coerceIn(0.05f, 0.95f) * dm.widthPixels
        val ey = y2.coerceIn(0.05f, 0.95f) * dm.heightPixels

        OverlayStateBus.showSwipe(x1, y1, x2, y2)

        val path = Path().apply {
            moveTo(sx, sy)
            lineTo(ex, ey)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(150L, 900L))
        return dispatchSyntheticGesture(GestureDescription.Builder().addStroke(stroke).build())
    }

    suspend fun performScroll(direction: String): Boolean {
        return when (direction.lowercase()) {
            "up", "yukarı" -> performNormalizedSwipe(0.5f, 0.30f, 0.5f, 0.78f, 340L)
            "left", "sol" -> performNormalizedSwipe(0.22f, 0.5f, 0.80f, 0.5f, 300L)
            "right", "sağ" -> performNormalizedSwipe(0.80f, 0.5f, 0.22f, 0.5f, 300L)
            else -> performNormalizedSwipe(0.5f, 0.78f, 0.5f, 0.28f, 340L)
        }
    }

    fun performTypeText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstEditable(root)
            ?: return false

        if (focused.isPassword) {
            Log.w(TAG, "Refused automated typing into password field")
            return false
        }

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        markSyntheticAction()
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun findFirstEditable(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        node ?: return null
        if (node.isEditable) return node
        for (i in 0 until node.childCount) {
            findFirstEditable(node.getChild(i))?.let { return it }
        }
        return null
    }

    fun performBackAction(): Boolean {
        markSyntheticAction()
        return performGlobalAction(GLOBAL_ACTION_BACK)
    }

    fun performHomeAction(): Boolean {
        markSyntheticAction()
        return performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun markSyntheticAction() {
        lastSyntheticGestureMs.set(System.currentTimeMillis())
    }

    private suspend fun dispatchSyntheticGesture(gesture: GestureDescription): Boolean =
        suspendCancellableCoroutine { cont ->
            isSyntheticGestureActive.set(true)
            lastSyntheticGestureMs.set(System.currentTimeMillis())
            val dispatched = dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        lastSyntheticGestureMs.set(System.currentTimeMillis())
                        isSyntheticGestureActive.set(false)
                        if (cont.isActive) cont.resume(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        lastSyntheticGestureMs.set(System.currentTimeMillis())
                        isSyntheticGestureActive.set(false)
                        if (cont.isActive) cont.resume(false)
                    }
                },
                null
            )
            if (!dispatched) {
                isSyntheticGestureActive.set(false)
                if (cont.isActive) cont.resume(false)
            }
        }

    /**
     * User-requested screenshot action (NOT used for perception loop!).
     * Saves PNG to Pictures/Screenshots via MediaStore and exposes preview thumbnail.
     */
    suspend fun takeUserScreenshot(saveToGallery: Boolean = true): Result<Bitmap> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return Result.failure(UnsupportedOperationException("Android 11+ gereklidir."))
        }
        return suspendCancellableCoroutine { cont ->
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(result: ScreenshotResult) {
                        val hwBuffer = result.hardwareBuffer
                        val colorSpace = result.colorSpace
                        val bitmap = Bitmap.wrapHardwareBuffer(hwBuffer, colorSpace)
                            ?.copy(Bitmap.Config.ARGB_8888, false)
                        hwBuffer.close()
                        if (bitmap == null) {
                            if (cont.isActive) cont.resume(Result.failure(IllegalStateException("Ekran görüntüsü boş")))
                            return
                        }
                        if (saveToGallery) {
                            saveBitmapToGallery(bitmap)
                        }
                        OverlayStateBus.updateState { it.copy(lastScreenshotBitmap = bitmap) }
                        if (cont.isActive) cont.resume(Result.success(bitmap))
                    }

                    override fun onFailure(errorCode: Int) {
                        val msg = if (errorCode == ERROR_TAKE_SCREENSHOT_SECURE_WINDOW) {
                            "Bu ekran FLAG_SECURE ile korunuyor, görüntü alınamadı."
                        } else {
                            "Ekran görüntüsü alınamadı (kod: $errorCode)."
                        }
                        if (cont.isActive) cont.resume(Result.failure(IllegalStateException(msg)))
                    }
                }
            )
        }
    }

    private fun saveBitmapToGallery(bitmap: Bitmap) {
        try {
            val filename = "Pilot_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Screenshots")
                }
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
            contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving screenshot to gallery", e)
        }
    }

    companion object {
        private const val TAG = "PilotA11y"

        @Volatile
        private var instanceRef: WeakReference<PilotAccessibilityService>? = null

        val instance: PilotAccessibilityService?
            get() = instanceRef?.get()
    }
}
