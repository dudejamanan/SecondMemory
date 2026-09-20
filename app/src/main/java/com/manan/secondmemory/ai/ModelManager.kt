package com.manan.secondmemory.ai

import android.content.Context

class ModelManager(
    context: Context
) {

    private val localLLM =
        LocalLLM(context)

    private val embeddingModel =
        EmbeddingModel(context)

    suspend fun initialize(): Result<Unit> {

        val llmResult =
            localLLM.initialize()

        if (llmResult.isFailure) {
            return Result.failure(
                llmResult.exceptionOrNull()
                    ?: Exception(
                        "Failed to initialize Qwen"
                    )
            )
        }

        val embeddingResult =
            embeddingModel.initialize()

        if (embeddingResult.isFailure) {
            return Result.failure(
                embeddingResult.exceptionOrNull()
                    ?: Exception(
                        "Failed to initialize EmbeddingGemma"
                    )
            )
        }

        return Result.success(Unit)
    }

    fun getLLM(): LocalLLM {
        return localLLM
    }

    fun getEmbeddingModel(): EmbeddingModel {
        return embeddingModel
    }

    fun close() {
        localLLM.close()
        embeddingModel.close()
    }
}