package com.example.media

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.core.AssistantState
import com.example.overlay.OverlayStateBus
import java.util.Locale

/**
 * Handles voice input (on-device SpeechRecognizer for wake word & command capture)
 * and barge-in capable TextToSpeech playback (stops immediately when user speaks).
 */
class AudioWakeController(
    private val context: Context,
    private val onWakePhraseDetected: () -> Unit,
    private val onCommandUtterance: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var activeLanguageTag = "tr-TR"
    private var isWakeListeningMode = false
    private var targetWakePhrase = "hey pilot"

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                setLanguage("tr")
            }
        }
    }

    fun setLanguage(langCode: String) {
        activeLanguageTag = if (langCode.startsWith("en")) "en-US" else "tr-TR"
        if (ttsReady) {
            tts?.language = if (langCode.startsWith("en")) Locale.ENGLISH else Locale("tr", "TR")
        }
    }

    fun setWakePhrase(phrase: String) {
        targetWakePhrase = phrase.trim().lowercase()
    }

    /**
     * Speaks a concise summary to the user; automatically stops previous speech for barge-in.
     */
    fun speak(text: String, enabled: Boolean = true) {
        if (!enabled || !ttsReady || text.isBlank()) return
        stopSpeaking()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pilot_${System.currentTimeMillis()}")
    }

    /** Immediately halts TTS output (barge-in or touch-to-stop). */
    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    /**
     * Starts a single command listening turn via Android SpeechRecognizer.
     * Halts TTS immediately so user can interrupt (barge-in).
     */
    fun startCommandListening(languageCode: String = "tr") {
        stopSpeaking()
        setLanguage(languageCode)
        isWakeListeningMode = false
        OverlayStateBus.updateState {
            it.copy(
                assistantState = AssistantState.LISTENING,
                transcript = "Dinliyorum…"
            )
        }
        startRecognizerInternal(preferOffline = false)
    }

    /**
     * Starts lightweight on-device wake word monitoring.
     * Uses EXTRA_PREFER_OFFLINE so wake word detection runs locally before opening a session.
     */
    fun startWakeWordLoop(wakePhrase: String) {
        setWakePhrase(wakePhrase)
        isWakeListeningMode = true
        startRecognizerInternal(preferOffline = true)
    }

    fun stopListening() {
        isWakeListeningMode = false
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private fun startRecognizerInternal(preferOffline: Boolean) {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                OverlayStateBus.updateState {
                    it.copy(errorMessage = "Bu cihazda konuşma tanıma servisi kullanılamıyor.")
                }
                return
            }
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {
                        // Barge-in: user started talking -> cut TTS immediately
                        stopSpeaking()
                    }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {
                        Log.w(TAG, "SpeechRecognizer error=$error wakeMode=$isWakeListeningMode")
                        if (!isWakeListeningMode) {
                            if (OverlayStateBus.state.value.assistantState == AssistantState.LISTENING) {
                                OverlayStateBus.setAssistantState(AssistantState.IDLE)
                            }
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            .orEmpty()
                        val text = matches.firstOrNull().orEmpty().trim()
                        if (text.isBlank()) return

                        if (isWakeListeningMode) {
                            if (text.lowercase().contains(targetWakePhrase)) {
                                Log.d(TAG, "Wake phrase detected: $text")
                                onWakePhraseDetected()
                                val trailing = text.lowercase()
                                    .substringAfter(targetWakePhrase, "")
                                    .trim()
                                if (trailing.isNotBlank()) {
                                    onCommandUtterance(trailing)
                                } else {
                                    startCommandListening(activeLanguageTag)
                                }
                            }
                        } else {
                            OverlayStateBus.updateState { it.copy(transcript = text) }
                            onCommandUtterance(text)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        if (!isWakeListeningMode) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                .orEmpty()
                            if (partial.isNotBlank()) {
                                OverlayStateBus.updateState { it.copy(transcript = partial) }
                            }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLanguageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                if (preferOffline) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        tts?.shutdown()
        tts = null
    }

    companion object {
        private const val TAG = "AudioWake"
    }
}
