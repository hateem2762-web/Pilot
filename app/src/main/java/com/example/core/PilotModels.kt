package com.example.core

import android.graphics.Bitmap
import android.graphics.RectF

enum class AssistantState {
    IDLE,
    LISTENING,
    THINKING,
    ACTING,
    WAITING_CONFIRMATION,
    STOPPED,
    ERROR
}

enum class WorkMode {
    BACKGROUND,
    ON_SCREEN
}

enum class ConfirmationLevel {
    ALWAYS_ASK,
    CRITICAL_ONLY,
    TRUSTED_APPS_SKIP
}

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class StepStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
    SKIPPED
}

enum class ActionRisk {
    VISUAL_ONLY,
    LOW,
    CRITICAL,
    BLOCKED_SENSITIVE
}

data class TaskStep(
    val index: Int,
    val title: String,
    val toolName: String = "",
    val status: StepStatus = StepStatus.PENDING,
    val detail: String = ""
)

data class UiNodeInfo(
    val id: String,
    val role: String,
    val text: String,
    val contentDescription: String,
    val bounds: RectF,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val isSensitive: Boolean = false
) {
    fun toCompactPromptLine(): String {
        val label = when {
            isSensitive -> "[MASKELİ-HASSAS-ALAN]"
            text.isNotBlank() -> text.take(80)
            contentDescription.isNotBlank() -> contentDescription.take(80)
            else -> ""
        }
        val flags = buildList {
            if (isClickable) add("tıklanabilir")
            if (isEditable) add("yazılabilir")
            if (isSensitive) add("HASSAS")
        }.joinToString(",")
        return "[$id] $role \"$label\" (${bounds.centerX().toInt()},${bounds.centerY().toInt()}) {$flags}"
    }
}

data class ScreenSnapshot(
    val packageName: String,
    val windowTitle: String,
    val nodes: List<UiNodeInfo>,
    val sensitiveFieldDetected: Boolean,
    val isFlagSecure: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis(),
    val widthPx: Int = 1080,
    val heightPx: Int = 2400
) {
    fun toPromptSummary(): String {
        if (isFlagSecure) {
            return "Uygulama: $packageName | UYARI: FLAG_SECURE korumalı ekran, içerik gizli."
        }
        val sb = StringBuilder()
        sb.appendLine("Uygulama: $packageName | Başlık: $windowTitle | Hassas Alan: $sensitiveFieldDetected")
        nodes.take(45).forEach { node ->
            sb.appendLine(node.toCompactPromptLine())
        }
        return sb.toString()
    }
}

data class HighlightBox(
    val id: String,
    val boundsNormalized: RectF,
    val label: String,
    val colorArgb: Long = 0xFF22D3EEL
)

data class SwipeVisual(
    val fromNormalizedX: Float,
    val fromNormalizedY: Float,
    val toNormalizedX: Float,
    val toNormalizedY: Float,
    val timestampMs: Long = System.currentTimeMillis()
)

data class RippleEffect(
    val normalizedX: Float,
    val normalizedY: Float,
    val timestampMs: Long = System.currentTimeMillis()
)

data class DrawStrokePoint(val x: Float, val y: Float)

data class DrawStroke(
    val points: List<DrawStrokePoint>
)

data class ConfirmationRequest(
    val id: String,
    val actionTitle: String,
    val summaryText: String,
    val toolName: String,
    val targetPackage: String,
    val riskReason: String
)

data class PilotToolCall(
    val tool: String,
    val label: String = "",
    val appName: String = "",
    val text: String = "",
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val toX: Float = 0.5f,
    val toY: Float = 0.3f,
    val direction: String = "down",
    val boundsLeft: Float = 0.2f,
    val boundsTop: Float = 0.3f,
    val boundsRight: Float = 0.8f,
    val boundsBottom: Float = 0.45f,
    val waitMs: Long = 400L,
    val saveToGallery: Boolean = true,
    val steps: List<String> = emptyList(),
    val confirmationMessage: String = "",
    val summary: String = ""
)

data class PilotPreferences(
    val workMode: WorkMode = WorkMode.ON_SCREEN,
    val wakeWord: String = PilotConfig.DEFAULT_WAKE_WORD,
    val confirmationLevel: ConfirmationLevel = ConfirmationLevel.CRITICAL_ONLY,
    val language: String = "tr",
    val voiceOutputEnabled: Boolean = true,
    val wakeWordListeningEnabled: Boolean = false,
    val visualFeedbackEnabled: Boolean = true,
    val cursorColorArgb: Long = 0xFF22D3EEL,
    val cursorSizeDp: Float = 26f,
    val animationSpeedMs: Int = 320,
    val loggingEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val onboardingComplete: Boolean = false,
    val screenReaderMode: Boolean = false,
    val batterySaverEnabled: Boolean = true,
    val carVoiceOnlyMode: Boolean = false,
    val trustedApps: Set<String> = setOf("com.google.android.keep", "com.spotify.music")
)

data class OverlayUiState(
    val assistantState: AssistantState = AssistantState.IDLE,
    val workMode: WorkMode = WorkMode.ON_SCREEN,
    val transcript: String = "",
    val spokenReply: String = "",
    val activeCommand: String = "",
    val steps: List<TaskStep> = emptyList(),
    val cursorX: Float = 0.5f,
    val cursorY: Float = 0.5f,
    val cursorVisible: Boolean = false,
    val isTypingActive: Boolean = false,
    val typingPreviewText: String = "",
    val activeHighlight: HighlightBox? = null,
    val activeSwipe: SwipeVisual? = null,
    val activeRipple: RippleEffect? = null,
    val drawModeEnabled: Boolean = false,
    val userStrokes: List<DrawStroke> = emptyList(),
    val pendingConfirmation: ConfirmationRequest? = null,
    val showResumePrompt: Boolean = false,
    val sensitiveInputNotice: String? = null,
    val lastScreenshotBitmap: Bitmap? = null,
    val isBubbleExpanded: Boolean = false,
    val isSystemOverlayRunning: Boolean = false,
    val isScreenCaptureActive: Boolean = false,
    val isAccessibilityConnected: Boolean = false,
    val isOnline: Boolean = true,
    val errorMessage: String? = null
)
