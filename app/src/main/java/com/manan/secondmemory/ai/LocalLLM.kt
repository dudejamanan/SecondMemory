package com.manan.secondmemory.ai

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalLLM(
    private val context: Context
) {

    companion object {
        private const val MODEL_FILE = "Qwen.task"
        private const val MAX_TOKENS = 256
    }

    private var llmInference: LlmInference? = null

    suspend fun initialize(): Result<Unit> {

        return withContext(Dispatchers.IO) {

            try {

                // Model should already exist in app private storage.
                val modelFile = File(
                    context.filesDir,
                    MODEL_FILE
                )

                if (!modelFile.exists()) {
                    return@withContext Result.failure(
                        Exception(
                            "Model file not found: ${modelFile.absolutePath}"
                        )
                    )
                }

                if (modelFile.length() == 0L) {
                    return@withContext Result.failure(
                        Exception("Model file is empty")
                    )
                }

                val options =
                    LlmInference.LlmInferenceOptions
                        .builder()
                        .setModelPath(modelFile.absolutePath)
                        .setMaxTokens(MAX_TOKENS)
                        .build()

                llmInference =
                    LlmInference.createFromOptions(
                        context,
                        options
                    )

                Result.success(Unit)

            } catch (e: Exception) {

                Result.failure(
                    Exception(
                        "${e.javaClass.simpleName}: ${e.message}",
                        e
                    )
                )
            }
        }
    }

    suspend fun generateResponse(
        prompt: String
    ): Result<String> {

        return withContext(Dispatchers.Default) {

            try {

                val inference =
                    llmInference
                        ?: return@withContext Result.failure(
                            IllegalStateException(
                                "LLM is not initialized"
                            )
                        )

                val sessionOptions =
                    LlmInferenceSession
                        .LlmInferenceSessionOptions
                        .builder()
                        .setTemperature(0.7f)
                        .setTopK(40)
                        .setTopP(0.9f)
                        .build()

                val session =
                    LlmInferenceSession.createFromOptions(
                        inference,
                        sessionOptions
                    )

                session.addQueryChunk(prompt)

                val response =
                    session.generateResponse()

                session.close()

                Result.success(response)

            } catch (e: Exception) {

                Result.failure(
                    Exception(
                        "${e.javaClass.simpleName}: ${e.message}",
                        e
                    )
                )
            }
        }
    }

    fun close() {

        llmInference?.close()
        llmInference = null
    }
}