package com.example.ui

import android.app.Application
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PilotApplication
import com.example.agent.PilotAgentController
import com.example.cloud.CloudSyncRepository
import com.example.core.ConfirmationLevel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.core.DrawStroke
import com.example.core.OverlayUiState
import com.example.core.PilotPreferences
import com.example.core.ThemeMode
import com.example.core.WorkMode
import com.example.data.AppProfileEntity
import com.example.data.ContextMemoryEntity
import com.example.data.MacroEntity
import com.example.data.SafetyLogEntity
import com.example.data.TaskHistoryEntity
import com.example.media.AudioWakeController
import com.example.overlay.OverlayStateBus
import com.example.overlay.PilotOverlayService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PilotViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PilotApplication
    private val prefsRepo = app.preferencesRepository
    private val pilotRepo = app.pilotRepository
    private val cloudRepo = CloudSyncRepository(application)

    val preferences: StateFlow<PilotPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PilotPreferences())

    val overlayState: StateFlow<OverlayUiState> = OverlayStateBus.state

    val tasks: StateFlow<List<TaskHistoryEntity>> = pilotRepo.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val macros: StateFlow<List<MacroEntity>> = pilotRepo.macros
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val safetyLogs: StateFlow<List<SafetyLogEntity>> = pilotRepo.safetyLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appProfiles: StateFlow<List<AppProfileEntity>> = pilotRepo.appProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contextMemory: StateFlow<List<ContextMemoryEntity>> = pilotRepo.contextMemory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val audioController: AudioWakeController = AudioWakeController(
        context = application,
        onWakePhraseDetected = {
            OverlayStateBus.updateState { it.copy(isBubbleExpanded = true) }
        },
        onCommandUtterance = { spoken ->
            submitCommand(spoken)
        }
    )

    private val agentController: PilotAgentController = PilotAgentController(
        context = application,
        repository = pilotRepo,
        audioController = audioController,
        scope = viewModelScope
    )

    init {
        viewModelScope.launch {
            preferences.collectLatest { prefs ->
                OverlayStateBus.setWorkMode(prefs.workMode)
                audioController.setLanguage(prefs.language)
                audioController.setWakePhrase(prefs.wakeWord)
            }
        }
        viewModelScope.launch {
            OverlayStateBus.userTouchInterrupt.collectLatest { reason ->
                agentController.onUserTouchInterrupt(reason)
            }
        }
        viewModelScope.launch {
            OverlayStateBus.confirmationResponses.collectLatest { (reqId, approved) ->
                agentController.resolveConfirmation(reqId, approved)
            }
        }
        viewModelScope.launch {
            OverlayStateBus.commandRequests.collectLatest { cmd ->
                submitCommand(cmd)
            }
        }
        viewModelScope.launch {
            OverlayStateBus.resumeRequests.collectLatest { shouldResume ->
                if (shouldResume) {
                    agentController.resumePausedTask(preferences.value)
                } else {
                    agentController.cancelCurrentTask(showResume = false)
                }
            }
        }
        viewModelScope.launch {
            OverlayStateBus.modeToggleRequests.collectLatest {
                toggleWorkMode()
            }
        }
    }

    fun startVoiceListening() {
        audioController.startCommandListening(preferences.value.language)
    }

    fun toggleWakeWordListening(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWakeWordListeningEnabled(enabled)
            if (enabled) {
                audioController.startWakeWordLoop(preferences.value.wakeWord)
            } else {
                audioController.stopListening()
            }
        }
    }

    fun submitCommand(command: String) {
        val strokes = overlayState.value.userStrokes
        val drawingContext = if (strokes.isNotEmpty()) {
            val allPts = strokes.flatMap { it.points }
            val minX = allPts.minOf { it.x }
            val maxX = allPts.maxOf { it.x }
            val minY = allPts.minOf { it.y }
            val maxY = allPts.maxOf { it.y }
            OverlayStateBus.clearUserStrokes()
            OverlayStateBus.updateState { it.copy(drawModeEnabled = false) }
            "x=${"%.2f".format(minX)}..${"%.2f".format(maxX)}, y=${"%.2f".format(minY)}..${"%.2f".format(maxY)}"
        } else ""

        agentController.submitCommand(command, preferences.value, drawingContext)
        if (Firebase.auth.currentUser != null) {
            viewModelScope.launch {
                cloudRepo.saveTask(
                    command = command,
                    summary = "Bulut kaydı oluşturuldu.",
                    stepsSummary = "",
                    status = "RUNNING"
                )
            }
        }
    }

    fun stopAutomation() {
        agentController.onUserTouchInterrupt("Kullanıcı durdur butonuna bastı")
    }

    fun cancelAll() {
        agentController.cancelCurrentTask(showResume = false)
    }

    fun resumeAutomation() {
        agentController.resumePausedTask(preferences.value)
    }

    fun respondConfirmation(requestId: String, approved: Boolean) {
        OverlayStateBus.emitConfirmationResponse(requestId, approved)
    }

    fun toggleDrawMode() {
        OverlayStateBus.updateState { it.copy(drawModeEnabled = !it.drawModeEnabled) }
    }

    fun addUserStroke(stroke: DrawStroke) {
        OverlayStateBus.addUserStroke(stroke)
    }

    fun clearUserStrokes() {
        OverlayStateBus.clearUserStrokes()
    }

    fun toggleBubbleExpanded() {
        OverlayStateBus.updateState { it.copy(isBubbleExpanded = !it.isBubbleExpanded) }
    }

    fun toggleSystemOverlayService() {
        val ctx = getApplication<Application>()
        val isRunning = overlayState.value.isSystemOverlayRunning
        val intent = Intent(ctx, PilotOverlayService::class.java)
        if (isRunning) {
            intent.action = PilotOverlayService.ACTION_STOP
            ctx.startService(intent)
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
        }
    }

    fun toggleWorkMode() {
        viewModelScope.launch {
            val current = prefsRepo.preferencesFlow.first().workMode
            val next = if (current == WorkMode.ON_SCREEN) WorkMode.BACKGROUND else WorkMode.ON_SCREEN
            prefsRepo.setWorkMode(next)
        }
    }

    fun setWorkMode(mode: WorkMode) { viewModelScope.launch { prefsRepo.setWorkMode(mode) } }
    fun setWakeWord(word: String) { viewModelScope.launch { prefsRepo.setWakeWord(word) } }
    fun setConfirmationLevel(level: ConfirmationLevel) { viewModelScope.launch { prefsRepo.setConfirmationLevel(level) } }
    fun setLanguage(lang: String) { viewModelScope.launch { prefsRepo.setLanguage(lang) } }
    fun setVoiceOutputEnabled(enabled: Boolean) { viewModelScope.launch { prefsRepo.setVoiceOutputEnabled(enabled) } }
    fun setVisualFeedbackEnabled(enabled: Boolean) { viewModelScope.launch { prefsRepo.setVisualFeedbackEnabled(enabled) } }
    fun setCursorColor(argb: Long) { viewModelScope.launch { prefsRepo.setCursorColor(argb) } }
    fun setCursorSize(dp: Float) { viewModelScope.launch { prefsRepo.setCursorSize(dp) } }
    fun setAnimationSpeed(ms: Int) { viewModelScope.launch { prefsRepo.setAnimationSpeed(ms) } }
    fun setLoggingEnabled(enabled: Boolean) { viewModelScope.launch { prefsRepo.setLoggingEnabled(enabled) } }
    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { prefsRepo.setThemeMode(mode) } }
    fun completeOnboarding() { viewModelScope.launch { prefsRepo.setOnboardingComplete(true) } }
    fun setScreenReaderMode(enabled: Boolean) { viewModelScope.launch { prefsRepo.setScreenReaderMode(enabled) } }
    fun setBatterySaverEnabled(enabled: Boolean) { viewModelScope.launch { prefsRepo.setBatterySaverEnabled(enabled) } }
    fun setCarVoiceOnlyMode(enabled: Boolean) { viewModelScope.launch { prefsRepo.setCarVoiceOnlyMode(enabled) } }
    fun toggleTrustedApp(pkg: String) { viewModelScope.launch { prefsRepo.toggleTrustedApp(pkg) } }

    fun deleteTask(id: Long) { viewModelScope.launch { pilotRepo.deleteTask(id) } }
    fun addMacro(name: String, trigger: String, command: String) {
        viewModelScope.launch {
            pilotRepo.addMacro(name, trigger, command)
            if (Firebase.auth.currentUser != null) {
                cloudRepo.saveMacro(name, trigger, command)
            }
        }
    }
    fun deleteMacro(id: Long) { viewModelScope.launch { pilotRepo.deleteMacro(id) } }
    fun clearSafetyLogs() { viewModelScope.launch { pilotRepo.clearSafetyLogs() } }
    fun addContextMemory(key: String, value: String, category: String) {
        viewModelScope.launch {
            pilotRepo.addContextMemory(key, value, category)
            if (Firebase.auth.currentUser != null) {
                cloudRepo.saveMemory(key, value, category)
            }
        }
    }
    fun deleteContextMemory(id: Long) { viewModelScope.launch { pilotRepo.deleteContextMemory(id) } }
    fun saveAppProfile(profile: AppProfileEntity) {
        viewModelScope.launch { pilotRepo.saveAppProfile(profile) }
    }

    fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(getApplication())

    override fun onCleared() {
        audioController.release()
        super.onCleared()
    }
}
