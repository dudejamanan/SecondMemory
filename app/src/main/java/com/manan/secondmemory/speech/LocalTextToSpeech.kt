package com.manan.secondmemory.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

class LocalTextToSpeech(
    context: Context
) : TextToSpeech.OnInitListener {

    private val textToSpeech =
        TextToSpeech(context, this)

    private var initialized = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            initialized = true

            textToSpeech.language = Locale.US
            textToSpeech.setSpeechRate(1.0f)
        }
    }

    suspend fun speak(text: String): Result<Unit> =
        suspendCancellableCoroutine { continuation ->

            if (!initialized) {
                continuation.resume(
                    Result.failure(
                        IllegalStateException(
                            "Text-to-Speech is not initialized"
                        )
                    )
                )
                return@suspendCancellableCoroutine
            }

            val requestedUtteranceId =
                "second_memory_${System.currentTimeMillis()}"

            textToSpeech.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {

                    override fun onStart(
                        utteranceId: String?
                    ) {
                    }

                    override fun onDone(
                        utteranceId: String?
                    ) {
                        if (
                            utteranceId == requestedUtteranceId &&
                            continuation.isActive
                        ) {
                            continuation.resume(
                                Result.success(Unit)
                            )
                        }
                    }

                    override fun onError(
                        utteranceId: String?
                    ) {
                        if (
                            utteranceId == requestedUtteranceId &&
                            continuation.isActive
                        ) {
                            continuation.resume(
                                Result.failure(
                                    Exception(
                                        "Text-to-Speech error"
                                    )
                                )
                            )
                        }
                    }
                }
            )

            val result =
                textToSpeech.speak(
                    text,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    requestedUtteranceId
                )

            if (
                result == TextToSpeech.ERROR &&
                continuation.isActive
            ) {
                continuation.resume(
                    Result.failure(
                        Exception(
                            "Text-to-Speech failed to start"
                        )
                    )
                )
            }

            continuation.invokeOnCancellation {
                textToSpeech.stop()
            }
        }

    fun stop() {
        textToSpeech.stop()
    }

    fun shutdown() {
        textToSpeech.stop()
        textToSpeech.shutdown()
    }
}