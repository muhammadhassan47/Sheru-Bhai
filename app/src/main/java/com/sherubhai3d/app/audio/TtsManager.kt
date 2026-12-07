package com.sherubhai3d.app.audio

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Wraps Android TextToSpeech so Leo can read out any text the user types,
 * in a funny high-pitched voice. Also used for Leo's spoken reactions
 * when he is poked (head, belly, paw, tail).
 *
 * [onSpeakingChanged] is always invoked on the main thread, so it is safe
 * to drive Compose state from it. It fires when Leo starts and stops
 * talking, which is what animates his mouth.
 */
class TtsManager(context: Context) {

    private var tts: TextToSpeech? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    var isReady = false
        private set

    var onSpeakingChanged: ((Boolean) -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.US)
                isReady = result == TextToSpeech.LANG_AVAILABLE ||
                    result == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                    result == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post { onSpeakingChanged?.invoke(true) }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { onSpeakingChanged?.invoke(false) }
                    }

                    override fun onError(utteranceId: String?) {
                        mainHandler.post { onSpeakingChanged?.invoke(false) }
                    }
                })
            }
        }
    }

    var volume: Float = 1.0f

    /** Speak [text] out loud. Higher [pitch] = funnier, more cartoon-like. */
    fun speak(text: String, pitch: Float = 1.5f, rate: Float = 0.95f) {
        val engine = tts ?: return
        if (!isReady || text.isBlank()) return
        engine.setPitch(pitch)
        engine.setSpeechRate(rate)
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "leo-utterance")
    }

    fun stop() {
        tts?.stop()
        mainHandler.post { onSpeakingChanged?.invoke(false) }
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
    }
}
