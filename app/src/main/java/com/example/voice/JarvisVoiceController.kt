package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class VoiceState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isSpeechAvailable: Boolean = false,
    val isTtsReady: Boolean = false,
    val partialTranscript: String = "",
    val rmsDb: Float = 0f,
    val lastError: String? = null
)

class JarvisVoiceController(
    context: Context,
    private val onFinalTranscript: (String) -> Unit
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null

    private val _state = MutableStateFlow(
        VoiceState(isSpeechAvailable = SpeechRecognizer.isRecognitionAvailable(appContext))
    )
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    init {
        textToSpeech = try {
            TextToSpeech(appContext, this)
        } catch (_: Exception) {
            null
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale("hi", "IN"))
                ?: textToSpeech?.setLanguage(Locale.US)
            val ok = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _state.value = _state.value.copy(isSpeaking = true)
                }

                override fun onDone(utteranceId: String?) {
                    _state.value = _state.value.copy(isSpeaking = false)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.value = _state.value.copy(isSpeaking = false)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _state.value = _state.value.copy(isSpeaking = false)
                }
            })
            _state.value = _state.value.copy(isTtsReady = ok)
        } else {
            _state.value = _state.value.copy(isTtsReady = false)
        }
    }

    fun startListening() {
        mainHandler.post {
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                _state.value = _state.value.copy(
                    isSpeechAvailable = false,
                    lastError = "Speech recognition service is unavailable on this device."
                )
                return@post
            }
            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                        setRecognitionListener(createListener())
                    }
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                _state.value = _state.value.copy(
                    isListening = true,
                    partialTranscript = "",
                    lastError = null
                )
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isListening = false,
                    lastError = e.localizedMessage ?: "Unable to start microphone."
                )
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
                // Ignore stop errors when recognizer is already idle.
            }
            _state.value = _state.value.copy(isListening = false, rmsDb = 0f)
        }
    }

    fun speak(text: String, rate: Float = 1.0f, pitch: Float = 0.95f) {
        if (!_state.value.isTtsReady || text.isBlank()) return
        val cleanText = text
            .replace("[SAMPLE RESPONSE]", "Sample response.")
            .replace("•", "")
            .trim()
        textToSpeech?.apply {
            setSpeechRate(rate.coerceIn(0.6f, 1.5f))
            setPitch(pitch.coerceIn(0.6f, 1.4f))
            speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        }
    }

    fun stopSpeaking() {
        try {
            textToSpeech?.stop()
        } catch (_: Exception) {
            // Safe fallback.
        }
        _state.value = _state.value.copy(isSpeaking = false)
    }

    fun clearError() {
        _state.value = _state.value.copy(lastError = null)
    }

    fun release() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (_: Exception) {
            }
            try {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
                textToSpeech = null
            } catch (_: Exception) {
            }
        }
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(isListening = true, lastError = null)
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _state.value = _state.value.copy(rmsDb = normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _state.value = _state.value.copy(isListening = false, rmsDb = 0f)
        }

        override fun onError(error: Int) {
            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during speech recognition."
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Please try again."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy."
                else -> "Speech recognition unavailable right now."
            }
            _state.value = _state.value.copy(
                isListening = false,
                rmsDb = 0f,
                lastError = message
            )
        }

        override fun onResults(results: Bundle?) {
            val spoken = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            _state.value = _state.value.copy(
                isListening = false,
                rmsDb = 0f,
                partialTranscript = ""
            )
            if (spoken.isNotBlank()) {
                onFinalTranscript(spoken)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            _state.value = _state.value.copy(partialTranscript = partial)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
