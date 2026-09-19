package com.manan.secondmemory.ai

import android.content.Context
import com.google.ai.edge.localagents.rag.models.EmbedData
import com.google.ai.edge.localagents.rag.models.EmbeddingRequest
import com.google.ai.edge.localagents.rag.models.GemmaEmbeddingModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.withContext
import java.io.File

class EmbeddingModel(
    private val context: Context
) {

    companion object {
        private const val MODEL_FILE = "EmbeddingGemma.tflite"
        private const val TOKENIZER_FILE = "sentencepiece.model"
    }

    private var model: GemmaEmbeddingModel? = null

    suspend fun initialize(): Result<Unit> {

        return withContext(Dispatchers.IO) {

            try {

                val modelFile = File(
                    context.filesDir,
                    "embedding/$MODEL_FILE"
                )

                val tokenizerFile = File(
                    context.filesDir,
                    "embedding/$TOKENIZER_FILE"
                )

                if (!modelFile.exists()) {
                    return@withContext Result.failure(
                        Exception(
                            "EmbeddingGemma model not found: " +
                                    modelFile.absolutePath
                        )
                    )
                }

                if (!tokenizerFile.exists()) {
                    return@withContext Result.failure(
                        Exception(
                            "SentencePiece model not found: " +
                                    tokenizerFile.absolutePath
                        )
                    )
                }

                if (modelFile.length() == 0L) {
                    return@withContext Result.failure(
                        Exception("EmbeddingGemma model is empty")
                    )
                }

                if (tokenizerFile.length() == 0L) {
                    return@withContext Result.failure(
                        Exception("SentencePiece model is empty")
                    )
                }

                model = GemmaEmbeddingModel(
                    modelFile.absolutePath,
                    tokenizerFile.absolutePath,
                    false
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

    suspend fun embed(
        text: String,
        isQuery: Boolean = false
    ): Result<FloatArray> {

        return withContext(Dispatchers.Default) {

            try {

                if (text.isBlank()) {
                    return@withContext Result.failure(
                        IllegalArgumentException(
                            "Cannot embed empty text"
                        )
                    )
                }

                val embeddingModel =
                    model
                        ?: return@withContext Result.failure(
                            IllegalStateException(
                                "Embedding model is not initialized"
                            )
                        )

                val embedData =
                    EmbedData.create(
                        text.trim(),
                        if (isQuery) {
                            EmbedData.TaskType.RETRIEVAL_QUERY
                        } else {
                            EmbedData.TaskType.RETRIEVAL_DOCUMENT
                        },
                        isQuery
                    )

                val request =
                    EmbeddingRequest.create(
                        listOf(embedData)
                    )

                val embeddings =
                    embeddingModel
                        .getEmbeddings(request)
                        .await()

                if (embeddings.isEmpty()) {
                    return@withContext Result.failure(
                        Exception(
                            "Embedding model returned an empty vector"
                        )
                    )
                }

                val vector =
                    FloatArray(embeddings.size)

                embeddings.forEachIndexed { index, value ->
                    vector[index] = value
                }

                Result.success(vector)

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
        model = null
    }
}