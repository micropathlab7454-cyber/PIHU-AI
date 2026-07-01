package com.example.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class TextToSpeechHelper(
    private val context: Context,
    private val onStart: () -> Unit = {},
    private val onDone: () -> Unit = {},
    private val onError: (String) -> Unit = {}
) {
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // Try setting language to Hindi first, fallback to Indian English, then US English
                val languages = listOf(
                    Locale("hi", "IN"), // Hindi (India)
                    Locale("en", "IN"), // English (India)
                    Locale.US
                )

                var languageSet = false
                for (lang in languages) {
                    val result = tts?.setLanguage(lang)
                    if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                        Log.d("TTS", "Language set successful: ${lang.displayName}")
                        languageSet = true
                        break
                    }
                }

                if (!languageSet) {
                    tts?.language = Locale.US
                    Log.w("TTS", "Could not set Hindi or Indian English, fell back to US English")
                }

                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        onStart()
                    }

                    override fun onDone(utteranceId: String?) {
                        onDone()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        onError("Synthesis error")
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        val message = "TTS Error code: $errorCode"
                        Log.e("TTS", message)
                        onError(message)
                    }
                })

                isInitialized = true
            } else {
                Log.e("TTS", "Initialization failed with status: $status")
                onError("TTS initialization failed")
            }
        }
    }

    fun speak(text: String) {
        if (!isInitialized) {
            Log.w("TTS", "Speak called but TTS not initialized yet")
            return
        }

        // Clean text from markdown elements like *, #, etc. before speaking
        val cleanText = text
            .replace(Regex("\\*\\*?"), "") // Remove asterisks
            .replace(Regex("#+ "), "")      // Remove headers
            .replace(Regex("`"), "")        // Remove backticks
            .replace(Regex("\\[.*?\\]\\(.*?\\)"), "") // Remove markdown links

        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "PIHU_SPEECH_ID")
    }

    fun stop() {
        if (isInitialized) {
            tts?.stop()
        }
    }

    fun destroy() {
        if (tts != null) {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (e: Exception) {
                Log.e("TTS", "Error shutting down TTS", e)
            }
            tts = null
        }
        isInitialized = false
    }
}
