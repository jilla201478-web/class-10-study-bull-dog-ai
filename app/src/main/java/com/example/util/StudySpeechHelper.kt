package com.example.util

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.model.IndianLanguage
import com.example.data.model.IndianLanguages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Lightweight on-device TextToSpeech reader tuned to all 22 official Indian languages
 * (+ Indian English), gracefully falling back to en-IN/en if a regional voice pack
 * isn't installed on the device.
 */
class StudySpeechHelper(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var activeLanguage: IndianLanguage = IndianLanguages.ENGLISH

    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isReady = true
                applyLocale(activeLanguage)
                tts?.setSpeechRate(0.96f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (_speakingId.value == utteranceId) {
                            _speakingId.value = null
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (_speakingId.value == utteranceId) {
                            _speakingId.value = null
                        }
                    }
                })
            }
        }
    }

    fun setLanguage(language: IndianLanguage) {
        activeLanguage = language
        if (isReady) {
            applyLocale(language)
        }
    }

    private fun applyLocale(language: IndianLanguage) {
        val targetLocale = Locale.forLanguageTag(language.bcp47Tag)
        val result = tts?.setLanguage(targetLocale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val indiaFallback = Locale.forLanguageTag("en-IN")
            val fb = tts?.setLanguage(indiaFallback)
            if (fb == TextToSpeech.LANG_MISSING_DATA || fb == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.ENGLISH)
            }
        }
    }

    fun toggleSpeak(id: String, rawMarkdown: String) {
        if (_speakingId.value == id) {
            stop()
            return
        }
        if (!isReady) return
        applyLocale(activeLanguage)
        val cleanText = rawMarkdown
            .replace(Regex("[#*`|]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3600)
        if (cleanText.isEmpty()) return

        tts?.stop()
        val utteranceId = id.ifBlank { UUID.randomUUID().toString() }
        _speakingId.value = utteranceId
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        tts?.stop()
        _speakingId.value = null
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
    }
}

fun shareStudyText(context: Context, title: String, body: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n\n$body\n\n— Shared from Bulldog AI")
    }
    val chooser = Intent.createChooser(sendIntent, "Share via")
    context.startActivity(chooser)
}
