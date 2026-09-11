package com.manan.secondmemory.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class LocalTextToSpeech(
    context: Context
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null

    private var initialized = false

    init {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {

        if (status == TextToSpeech.SUCCESS) {

            val result =
                tts?.setLanguage(Locale.US)

            if (
                result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            ) {

                initialized = true
            }
        }
    }

    fun speak(text: String) {

        if (!initialized) {
            return
        }

        tts?.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "second_memory_speech"
        )
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        initialized = false
    }
}