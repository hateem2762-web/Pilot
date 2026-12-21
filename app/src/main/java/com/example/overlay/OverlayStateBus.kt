package com.example.overlay

import android.graphics.Bitmap
import android.graphics.RectF
import com.example.core.AssistantState
import com.example.core.ConfirmationRequest
import com.example.core.DrawStroke
import com.example.core.HighlightBox
import com.example.core.OverlayUiState
import com.example.core.RippleEffect
import com.example.core.ScreenSnapshot
import com.example.core.SwipeVisual
import com.example.core.TaskStep
import com.example.core.WorkMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Process-wide reactive bus bridging AccessibilityService, ScreenCaptureService,
 * PilotOverlayService, PilotAgentController, and Jetpack Compose UI.
 */
object OverlayStateBus {

    private val _state = MutableStateFlow(OverlayUiState())
    val state: StateFlow<OverlayUiState> = _state.asStateFlow()

    private val _latestSnapshot = MutableStateFlow<ScreenSnapshot?>(null)
    val latestSnapshot: StateFlow<ScreenSnapshot?> = _latestSnapshot.asStateFlow()

    private val _latestDiffFrame = MutableStateFlow<Bitmap?>(null)
    val latestDiffFrame: StateFlow<Bitmap?> = _latestDiffFrame.asStateFlow()

    // Instant interruption events (touch-to-stop, barge-in, user confirmation)
    private val _userTouchInterrupt = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val userTouchInterrupt: SharedFlow<String> = _userTouchInterrupt.asSharedFlow()

    private val _confirmationResponses = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 4)
    val confirmationResponses: SharedFlow<Pair<String, Boolean>> = _confirmationResponses.asSharedFlow()

    private val _commandRequests = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val commandRequests: SharedFlow<String> = _commandRequests.asSharedFlow()

    private val _resumeRequests = MutableSharedFlow<Boolean>(extraBufferCapacity = 2)
    val resumeRequests: SharedFlow<Boolean> = _resumeRequests.asSharedFlow()

    private val _modeToggleRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val modeToggleRequests: SharedFlow<Unit> = _modeToggleRequests.asSharedFlow()

    fun updateState(transform: (OverlayUiState) -> OverlayUiState) {
        _state.update(transform)
    }

    fun setAssistantState(newState: AssistantState) {
        _state.update { it.copy(assistantState = newState) }
    }

    fun setWorkMode(mode: WorkMode) {
        _state.update { it.copy(workMode = mode) }
    }

    fun setSteps(steps: List<TaskStep>) {
        _state.update { it.copy(steps = steps) }
    }

    fun showCursor(nx: Float, ny: Float) {
        _state.update {
            it.copy(
                cursorX = nx.coerceIn(0.04f, 0.96f),
                cursorY = ny.coerceIn(0.04f, 0.96f),
                cursorVisible = true
            )
        }
    }

    fun triggerRipple(nx: Float, ny: Float) {
        _state.update {
            it.copy(
                cursorX = nx.coerceIn(0.04f, 0.96f),
                cursorY = ny.coerceIn(0.04f, 0.96f),
                cursorVisible = true,
                activeRipple = RippleEffect(nx.coerceIn(0.04f, 0.96f), ny.coerceIn(0.04f, 0.96f))
            )
        }
    }

    fun showHighlight(bounds: RectF, label: String, colorArgb: Long = 0xFF22D3EEL) {
        _state.update {
            it.copy(
                activeHighlight = HighlightBox(
                    id = "${System.currentTimeMillis()}",
                    boundsNormalized = bounds,
                    label = label,
                    colorArgb = colorArgb
                )
            )
        }
    }

    fun showSwipe(x1: Float, y1: Float, x2: Float, y2: Float) {
        _state.update {
            it.copy(
                activeSwipe = SwipeVisual(
                    fromNormalizedX = x1.coerceIn(0.05f, 0.95f),
                    fromNormalizedY = y1.coerceIn(0.05f, 0.95f),
                    toNormalizedX = x2.coerceIn(0.05f, 0.95f),
                    toNormalizedY = y2.coerceIn(0.05f, 0.95f)
                )
            )
        }
    }

    fun clearTransientVisuals() {
        _state.update {
            it.copy(
                activeHighlight = null,
                activeSwipe = null,
                activeRipple = null,
                isTypingActive = false,
                typingPreviewText = ""
            )
        }
    }

    fun setPendingConfirmation(req: ConfirmationRequest?) {
        _state.update {
            it.copy(
                pendingConfirmation = req,
                assistantState = if (req != null) AssistantState.WAITING_CONFIRMATION else it.assistantState
            )
        }
    }

    fun addUserStroke(stroke: DrawStroke) {
        _state.update { it.copy(userStrokes = it.userStrokes + stroke) }
    }

    fun clearUserStrokes() {
        _state.update { it.copy(userStrokes = emptyList()) }
    }

    fun updateSnapshot(snapshot: ScreenSnapshot) {
        _latestSnapshot.value = snapshot
    }

    fun updateDiffFrame(bitmap: Bitmap) {
        _latestDiffFrame.value = bitmap
    }

    fun emitUserTouchInterrupt(reason: String) {
        _userTouchInterrupt.tryEmit(reason)
    }

    fun emitConfirmationResponse(requestId: String, approved: Boolean) {
        _confirmationResponses.tryEmit(requestId to approved)
    }

    fun emitCommand(command: String) {
        _commandRequests.tryEmit(command)
    }

    fun emitResumeDecision(resume: Boolean) {
        _resumeRequests.tryEmit(resume)
    }

    fun emitModeToggle() {
        _modeToggleRequests.tryEmit(Unit)
    }
}
