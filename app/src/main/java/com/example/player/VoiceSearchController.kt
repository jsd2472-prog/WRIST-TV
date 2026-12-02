package com.example.player

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.model.VoiceSearchState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceSearchController(
    private val context: Context,
    private val onTranscriptCandidates: (List<String>) -> Unit,
    private val onListeningEnded: () -> Unit
) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow<VoiceSearchState>(VoiceSearchState.Idle)
    val state: StateFlow<VoiceSearchState> = _state.asStateFlow()

    fun isDirectRecognizerAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun buildRecognizerIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a channel name or number")
        }
    }

    fun startListening() {
        if (!isDirectRecognizerAvailable()) {
            _state.value = VoiceSearchState.Error(
                message = "Speech service unavailable",
                isPermissionDenied = false
            )
            onListeningEnded()
            return
        }

        stopListeningInternal(resetState = false)

        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = VoiceSearchState.Listening()
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                val current = _state.value
                if (current is VoiceSearchState.Listening) {
                    _state.value = current.copy(rmsDb = rmsdB)
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                val partial = (_state.value as? VoiceSearchState.Listening)?.partialTranscript.orEmpty()
                if (partial.isNotBlank()) {
                    _state.value = VoiceSearchState.Processing(partial)
                }
            }

            override fun onError(error: Int) {
                onListeningEnded()
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try again"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission required"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech service offline"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy"
                    else -> "Voice search failed"
                }
                _state.value = VoiceSearchState.Error(
                    message = msg,
                    isPermissionDenied = error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                )
            }

            override fun onResults(results: Bundle?) {
                onListeningEnded()
                val matches = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                if (matches.isEmpty()) {
                    _state.value = VoiceSearchState.Error("Didn't catch that. Try again")
                } else {
                    onTranscriptCandidates(matches)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                val current = _state.value
                if (current is VoiceSearchState.Listening && partial.isNotBlank()) {
                    _state.value = current.copy(partialTranscript = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        _state.value = VoiceSearchState.Listening()
        runCatching {
            recognizer.startListening(buildRecognizerIntent())
        }.onFailure {
            onListeningEnded()
            _state.value = VoiceSearchState.Error("Unable to start microphone")
        }
    }

    fun showPermissionDenied() {
        onListeningEnded()
        _state.value = VoiceSearchState.Error(
            message = "Mic permission needed for voice search",
            isPermissionDenied = true
        )
    }

    fun showError(message: String) {
        onListeningEnded()
        _state.value = VoiceSearchState.Error(message = message)
    }

    fun cancel() {
        stopListeningInternal(resetState = true)
        onListeningEnded()
    }

    private fun stopListeningInternal(resetState: Boolean) {
        speechRecognizer?.let { recognizer ->
            runCatching {
                recognizer.cancel()
                recognizer.destroy()
            }
        }
        speechRecognizer = null
        if (resetState) {
            _state.value = VoiceSearchState.Idle
        }
    }

    fun release() {
        stopListeningInternal(resetState = true)
    }
}
