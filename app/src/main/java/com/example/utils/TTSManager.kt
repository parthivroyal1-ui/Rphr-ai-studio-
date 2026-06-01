package com.example.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class TTSManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val TAG = "TTSManager"
    private var pendingText: String? = null
    private var pendingLanguage: String? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TTS", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            Log.d(TAG, "TTS successfully initialized")
            // Set default language
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e(TAG, "English language is not supported or missing data")
            }
            
            // Speak if there was a pending call
            pendingText?.let { text ->
                speak(text, pendingLanguage ?: "en")
                pendingText = null
                pendingLanguage = null
            }
        } else {
            Log.e(TAG, "TTS Initialization failed!")
        }
    }

    fun speak(text: String, language: String) {
        if (!isInitialized) {
            pendingText = text
            pendingLanguage = language
            Log.w(TAG, "TTS not initialized yet, queueing speech text")
            return
        }

        try {
            val locale = if (language == "te") {
                Locale("te", "IN") // Telugu
            } else {
                Locale.US
            }

            val result = tts?.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "Language $language is not supported, falling back to US English")
                tts?.setLanguage(Locale.US)
            }

            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "FlowAIVoiceover")
        } catch (e: Exception) {
            Log.e(TAG, "Error trying to speak", e)
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping TTS", e)
        }
    }

    fun shutdown() {
        try {
            tts?.shutdown()
        } catch (e: Exception) {
            Log.e(TAG, "Error shutting down TTS", e)
        }
    }
}
