package com.example.voicepay.voice

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.util.Log
import androidx.annotation.StringRes
import java.io.File
import java.util.Locale

/**
 * Speaks replies aloud. Plays the backend's `tts_audio` (base64 MP3) when it sends some;
 * if it is empty (the backend's TTS failed) reads the text with the phone's own text-to-speech.
 * Call from the main thread.
 */
class SpeechPlayer(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pending: Pair<String, Locale>? = null
    private var player: MediaPlayer? = null

    fun speak(text: String, locale: Locale, ttsAudioBase64: String = "") {
        stop()
        if (ttsAudioBase64.isNotBlank() && playAudio(ttsAudioBase64)) return
        if (text.isBlank()) return

        val engine = tts ?: TextToSpeech(appContext, this).also { tts = it }
        if (ttsReady) speakNow(engine, text, locale) else pending = text to locale
    }

    /**
     * Speaks one of the app's own messages (for replies the backend does not voice, such as an
     * unknown contact). App strings are English for now, so they are read with an English voice.
     */
    fun speakAppText(@StringRes id: Int, vararg args: Any) {
        speak(appContext.getString(id, *args), Locale.forLanguageTag("en-IN"))
    }

    fun stop() {
        pending = null
        tts?.stop()
        player?.release()
        player = null
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (!ttsReady) Log.w(TAG, "Text-to-speech unavailable (status $status)")
        val (text, locale) = pending ?: return
        pending = null
        tts?.takeIf { ttsReady }?.let { speakNow(it, text, locale) }
    }

    private fun speakNow(engine: TextToSpeech, text: String, locale: Locale) {
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.forLanguageTag("en-IN"))
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voicepay-reply")
    }

    private fun playAudio(base64: String): Boolean = try {
        val file = File(appContext.cacheDir, "reply_audio")
        file.writeBytes(Base64.decode(base64, Base64.DEFAULT))
        player = MediaPlayer().apply {
            setDataSource(file.path)
            setOnCompletionListener { it.release(); if (player === it) player = null }
            prepare()
            start()
        }
        true
    } catch (e: Exception) {
        Log.w(TAG, "Could not play tts_audio, falling back to on-device speech", e)
        player?.release()
        player = null
        false
    }

    private companion object {
        const val TAG = "SpeechPlayer"
    }
}
