package com.manan.secondmemory.assistant

import com.manan.secondmemory.ai.LocalLLM
import com.manan.secondmemory.data.Memory
import com.manan.secondmemory.data.MemoryRepository
import com.manan.secondmemory.speech.LocalTextToSpeech

class MemoryAssistant(
    private val repository: MemoryRepository,
    private val llm: LocalLLM,
    private val tts: LocalTextToSpeech
) {

    /**
     * Stores a piece of text as a memory.
     */
    suspend fun remember(text: String): Result<Unit> {

        return try {

            if (text.isBlank()) {
                return Result.failure(
                    IllegalArgumentException(
                        "Cannot save an empty memory"
                    )
                )
            }

            val memory = Memory(
                text = text.trim(),
                type = "note",
                timestamp = System.currentTimeMillis()
            )

            repository.insertMemory(memory)

            Result.success(Unit)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    /**
     * Answers a question using memories stored in Room.
     */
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

            val memories =
                repository.retrieveRelevantMemories(question)

            if (memories.isEmpty()) {

                return Result.success(
                    "I don't have any memories yet."
                )
            }

            val memoryContext =
                memories.joinToString("\n") {
                    "- ${it.text}"
                }

            val prompt = """
                You are Second Memory, a private
                personal memory assistant.

                Your job is to answer the user's
                question using ONLY the memories
                provided below.

                Do not invent facts.

                Memories:
                $memoryContext

                User question:
                ${question.trim()}

                Give a short, natural answer.
            """.trimIndent()

            llm.generateResponse(prompt)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    /**
     * Speaks an answer through local Android TTS.
     */
    fun speak(text: String) {

        if (text.isNotBlank()) {
            tts.speak(text)
        }
    }
}