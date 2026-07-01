package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

class SpeechToTextHelper(
    private val context: Context,
    private val onResults: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onPartialResults: (String) -> Unit = {},
    private val onRmsChanged: (Float) -> Unit = {},
    private val onWakeWordDetected: () -> Unit = {}
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private val recognizerIntent: Intent
    private var isWakeWordMode = false
    private val handler = Handler(Looper.getMainLooper())

    init {
        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("hi", "IN").toString()) // Hinglish support
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        initializeRecognizer()
    }

    private fun initializeRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            try {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            Log.d("STT", "Ready for speech (WakeWord=$isWakeWordMode)")
                        }

                        override fun onBeginningOfSpeech() {
                            Log.d("STT", "Beginning of speech")
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            this@SpeechToTextHelper.onRmsChanged(rmsdB)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            Log.d("STT", "End of speech")
                        }

                        override fun onError(error: Int) {
                            val errorMessage = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                                SpeechRecognizer.ERROR_CLIENT -> "Client-side error"
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                                SpeechRecognizer.ERROR_NETWORK -> "Network error"
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                                SpeechRecognizer.ERROR_NO_MATCH -> "No speech match found"
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy"
                                SpeechRecognizer.ERROR_SERVER -> "Server-side error"
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
                                else -> "Unknown speech error: $error"
                            }
                            Log.e("STT", "Error ($error): $errorMessage")

                            if (isWakeWordMode) {
                                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                                    try {
                                        speechRecognizer?.cancel()
                                    } catch (e: Exception) {
                                        Log.e("STT", "Error calling cancel", e)
                                    }
                                }
                                if (error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                                    restartWakeWordListening()
                                } else {
                                    isWakeWordMode = false
                                    this@SpeechToTextHelper.onError(errorMessage)
                                }
                            } else {
                                this@SpeechToTextHelper.onError(errorMessage)
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (isWakeWordMode) {
                                if (!matches.isNullOrEmpty()) {
                                    val matchedText = matches[0]
                                    Log.d("STT", "Wake-word candidate: $matchedText")
                                    val lowercase = matchedText.lowercase(Locale.ROOT)
                                    if (lowercase.contains("pihu") || lowercase.contains("pehu") || lowercase.contains("peehu") || lowercase.contains("puhu") || lowercase.contains("piu") || lowercase.contains("peeyu")) {
                                        Log.d("STT", "Wake-word triggered!")
                                        isWakeWordMode = false
                                        onWakeWordDetected()
                                        return
                                    }
                                }
                                restartWakeWordListening()
                            } else {
                                if (!matches.isNullOrEmpty()) {
                                    this@SpeechToTextHelper.onResults(matches[0])
                                } else {
                                    this@SpeechToTextHelper.onError("No voice results found")
                                }
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (!isWakeWordMode && !matches.isNullOrEmpty()) {
                                this@SpeechToTextHelper.onPartialResults(matches[0])
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }
            } catch (e: Exception) {
                Log.e("STT", "Failed to create SpeechRecognizer", e)
                speechRecognizer = null
            }
        } else {
            Log.w("STT", "Speech recognition not available on this device")
        }
    }

    private fun restartWakeWordListening() {
        if (!isWakeWordMode) return
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            if (isWakeWordMode) {
                Log.d("STT", "Restarting wake-word listening intent...")
                startListening()
            }
        }, 400)
    }

    fun startWakeWordDetection() {
        Log.d("STT", "Enabling wake-word mode")
        isWakeWordMode = true
        startListening()
    }

    fun stopWakeWordDetection() {
        Log.d("STT", "Disabling wake-word mode")
        isWakeWordMode = false
        handler.removeCallbacksAndMessages(null)
        stopListening()
    }

    fun startListeningForQuery() {
        Log.d("STT", "Enabling query mode")
        isWakeWordMode = false
        handler.removeCallbacksAndMessages(null)
        startListening()
    }

    fun startListening() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.RECORD_AUDIO
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            Log.w("STT", "Cannot start listening: RECORD_AUDIO permission not granted")
            if (isWakeWordMode) {
                // Keep wake word mode enabled but wait for permission
                restartWakeWordListening()
            } else {
                onError("Microphone permission is required.")
            }
            return
        }

        if (speechRecognizer == null) {
            initializeRecognizer()
        }
        if (speechRecognizer != null) {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.startListening(recognizerIntent)
            } catch (e: Exception) {
                Log.e("STT", "Failed to start listening", e)
                if (!isWakeWordMode) {
                    onError("Failed to start voice recognizer: ${e.localizedMessage}")
                } else {
                    restartWakeWordListening()
                }
            }
        } else {
            if (!isWakeWordMode) {
                onError("Speech engine not available on this device. Please use typing.")
            }
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.e("STT", "Failed to stop listening", e)
        }
    }

    fun destroy() {
        isWakeWordMode = false
        handler.removeCallbacksAndMessages(null)
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.e("STT", "Failed to destroy SpeechRecognizer", e)
        }
        speechRecognizer = null
    }
}
