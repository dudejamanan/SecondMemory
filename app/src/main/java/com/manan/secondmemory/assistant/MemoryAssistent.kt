package com.manan.secondmemory.assistant

import com.manan.secondmemory.ai.EmbeddingModel
import com.manan.secondmemory.ai.LocalLLM
import com.manan.secondmemory.data.Memory
import com.manan.secondmemory.data.MemoryRepository
import com.manan.secondmemory.speech.LocalTextToSpeech

class MemoryAssistant(
    private val repository: MemoryRepository,
    private val embeddingModel: EmbeddingModel,
    private val llm: LocalLLM,
    private val tts: LocalTextToSpeech
) {

    suspend fun remember(
        text: String
    ): Result<Unit> {

        return try {

            if (text.isBlank()) {
                return Result.failure(
                    IllegalArgumentException(
                        "Cannot save an empty memory"
                    )
                )
            }

            val cleanText = text.trim()

            /*
             * Generate embedding for the new memory.
             */
            val embeddingResult =
                embeddingModel.embed(
                    text = cleanText,
                    isQuery = false
                )

            if (embeddingResult.isFailure) {

                return Result.failure(
                    embeddingResult.exceptionOrNull()
                        ?: Exception(
                            "Failed to generate memory embedding"
                        )
                )
            }

            val embedding =
                embeddingResult.getOrThrow()

            val embeddingBytes =
                com.manan.secondmemory.ai.VectorSerializer
                    .floatArrayToByteArray(
                        embedding
                    )

            /*
             * Look for semantically related
             * existing memories.
             */
            val relatedMemories =
                repository.semanticSearch(
                    query = cleanText,
                    embeddingModel = embeddingModel,
                    topK = 3
                )

            /*
             * Insert the new memory first.
             */
            val newMemory =
                Memory(
                    text = cleanText,
                    type = "note",
                    timestamp =
                        System.currentTimeMillis(),
                    embedding = embeddingBytes,
                    isActive = true
                )

            val newMemoryId =
                repository.insertMemory(
                    newMemory
                )

            /*
             * If an existing memory is strongly
             * related, mark it as superseded.
             */
            val previousMemory =
                relatedMemories.firstOrNull {
                    it.similarity >= 0.65f
                }

            if (previousMemory != null) {

                repository.markMemoryAsSuperseded(
                    oldMemoryId =
                        previousMemory.memory.id,

                    newMemoryId =
                        newMemoryId
                )
            }

            Result.success(Unit)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    suspend fun answerQuestion(
        question: String
    ): Result<String> {

        return try {

            if (question.isBlank()) {
                return Result.failure(
                    IllegalArgumentException(
                        "Question cannot be empty"
                    )
                )
            }

            /*
             * Step 1:
             * Find memories semantically related
             * to the user's question.
             */
            val searchResults =
                repository.semanticSearch(
                    query = question.trim(),
                    embeddingModel = embeddingModel,
                    topK = 5
                )

            /*
             * Ignore memories that are too weakly
             * related to the question.
             *
             * This is an initial experimental threshold.
             */
            val relevantResults =
                searchResults.filter {
                    it.similarity >= 0.50f
                }

            if (relevantResults.isEmpty()) {

                return Result.success(
                    "I don't have any relevant memories about that."
                )
            }

            /*
             * Step 2:
             * Build the context that will be given
             * to Qwen.
             */
            val memoryContext =
                relevantResults
                    .mapIndexed { index, result ->

                        "${index + 1}. " +
                                result.memory.text

                    }
                    .joinToString("\n")

            /*
             * Step 3:
             * Ask Qwen to answer ONLY from the
             * retrieved memories.
             */
            val prompt =
                """
    You are Second Memory, a personal memory assistant.

    Your job is to answer the user's question
    using the retrieved memories.

    IMPORTANT RULES:

    1. If a memory directly answers the question,
       answer directly using that memory.

    2. Do not require the memory to contain the
       exact same words as the user's question.
       Understand the meaning of the question.

    3. Do not invent information that is not present
       in the retrieved memories.

    4. If multiple memories contain conflicting
       information, explicitly mention the conflict
       instead of choosing randomly.

    5. Only say "I don't know" when the retrieved
       memories genuinely do not contain enough
       information to answer the question.

    Retrieved memories:
    $memoryContext

    User question:
    ${question.trim()}

    Answer directly and naturally.
    Keep the answer short.
    """.trimIndent()

            /*
             * Step 4:
             * Send retrieved context to local Qwen.
             */
            llm.generateResponse(prompt)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    suspend fun speak(text: String): Result<Unit> {
        if (text.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Cannot speak empty text")
            )
        }

        return tts.speak(text)
    }
}