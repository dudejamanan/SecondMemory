package com.manan.secondmemory.data

import com.manan.secondmemory.ai.CosineSimilarity
import com.manan.secondmemory.ai.EmbeddingModel
import com.manan.secondmemory.ai.VectorSerializer

class MemoryRepository(
    private val memoryDao: MemoryDao
) {

    suspend fun insertMemory(
        memory: Memory
    ): Long {
        return memoryDao.insert(memory)
    }


    suspend fun markMemoryAsSuperseded(
        oldMemoryId: Long,
        newMemoryId: Long
    ) {
        memoryDao.markAsSuperseded(
            oldMemoryId = oldMemoryId,
            newMemoryId = newMemoryId
        )
    }

    suspend fun getAllMemories(): List<Memory> {
        return memoryDao.getAll()
    }

    suspend fun searchMemories(
        query: String
    ): List<Memory> {
        return memoryDao.search(query)
    }

    suspend fun retrieveRelevantMemories(
        query: String
    ): List<Memory> {

        val words = query
            .lowercase()
            .split(Regex("\\W+"))
            .filter { it.length >= 3 }
            .distinct()

        val results =
            mutableListOf<Memory>()

        for (word in words) {

            val matches =
                memoryDao.search(word)

            results.addAll(matches)
        }

        return results
            .distinctBy { it.id }
            .take(5)
    }

    suspend fun getLatestMemory(): Memory? {
        return memoryDao.getLatestMemory()
    }

    suspend fun semanticSearch(
        query: String,
        embeddingModel: EmbeddingModel,
        topK: Int = 5
    ): List<SemanticSearchResult> {

        if (query.isBlank()) {
            return emptyList()
        }

        val queryEmbeddingResult =
            embeddingModel.embed(
                text = query.trim(),
                isQuery = true
            )

        if (queryEmbeddingResult.isFailure) {

            throw queryEmbeddingResult
                .exceptionOrNull()
                ?: Exception(
                    "Failed to generate query embedding"
                )
        }

        val queryVector =
            queryEmbeddingResult.getOrThrow()

        val memories =
            memoryDao.getAll()

        return memories
            .mapNotNull { memory ->

                val embeddingBytes =
                    memory.embedding
                        ?: return@mapNotNull null

                try {

                    val memoryVector =
                        VectorSerializer
                            .byteArrayToFloatArray(
                                embeddingBytes
                            )

                    if (
                        memoryVector.size !=
                        queryVector.size
                    ) {
                        return@mapNotNull null
                    }

                    val similarity =
                        CosineSimilarity.calculate(
                            queryVector,
                            memoryVector
                        )

                    SemanticSearchResult(
                        memory = memory,
                        similarity = similarity
                    )

                } catch (e: Exception) {

                    null
                }
            }
            .sortedByDescending {
                it.similarity
            }
            .take(topK)
    }
}