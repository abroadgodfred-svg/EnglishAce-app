package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class TtsStatus {
    INITIALIZING,
    READY,
    UNAVAILABLE
}

class OfflinePronouncer(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var currentAccent: String = "US"

    private val _status = MutableStateFlow(TtsStatus.INITIALIZING)
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext) { initStatus ->
                if (initStatus == TextToSpeech.SUCCESS) {
                    applyLocale(currentAccent)
                    tts?.setSpeechRate(0.92f)
                    _status.value = TtsStatus.READY
                } else {
                    _status.value = TtsStatus.UNAVAILABLE
                }
            }
        } catch (_: Exception) {
            _status.value = TtsStatus.UNAVAILABLE
        }
    }

    fun setAccent(accent: String) {
        currentAccent = accent
        if (_status.value == TtsStatus.READY) {
            applyLocale(accent)
        }
    }

    private fun applyLocale(accent: String) {
        val locale = if (accent == "UK") Locale.UK else Locale.US
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.US)
        }
    }

    fun speak(text: String) {
        if (_status.value != TtsStatus.READY || text.isBlank()) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ace_${text.hashCode()}")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
