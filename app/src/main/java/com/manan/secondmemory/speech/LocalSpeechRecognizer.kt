package com.manan.secondmemory.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class LocalSpeechRecognizer(
    private val context: Context
) {

    private var recognizer: SpeechRecognizer? = null

    fun startListening(
        onStatus: (String) -> Unit,
        onResult: (String) -> Unit
    ) {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            onStatus("On-device STT API unavailable")
            return
        }

        val available =
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

        if (!available) {
            onStatus("❌ On-device STT NOT available")
            return
        }

        onStatus("✅ On-device STT available. Listening...")

        recognizer?.destroy()

        recognizer =
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)

        recognizer?.setRecognitionListener(
            object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    onStatus("🎙️ Speak now...")
                }

                override fun onBeginningOfSpeech() {
                    onStatus("🎙️ Listening...")
                }

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    onStatus("Processing...")
                }

                override fun onError(error: Int) {
                    onStatus("STT error: $error")

                    recognizer?.cancel()
                }
                override fun onResults(results: Bundle?) {
                    val matches =
                        results?.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        )

                    if (!matches.isNullOrEmpty()) {
                        onResult(matches[0])
                    } else {
                        onStatus("No speech detected")
                    }
                }

                override fun onPartialResults(
                    partialResults: Bundle?
                ) {}

                override fun onEvent(
                    eventType: Int,
                    params: Bundle?
                ) {}
            }
        )

        val intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {

                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )

                putExtra(
                    RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                    false
                )
            }

        recognizer?.startListening(intent)
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
    }
}