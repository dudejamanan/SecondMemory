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

    suspend fun remember(text: String): Result<Unit> {

        return try {

            val memory = Memory(
                text = text,
                type = "note",
                timestamp = System.currentTimeMillis()
            )

            repository.insertMemory(memory)

            Result.success(Unit)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    suspend fun answerQuestion(
        question: String
    ): Result<String> {

        return try {

            val memories =
                repository.getAllMemories()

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

            Answer the user's question using
            only the memories below.

            Memories:
            $memoryContext

            User question:
            $question

            Give a short, natural answer.
            Do not invent information.
        """.trimIndent()

            llm.generateResponse(prompt)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }
    fun speak(text: String) {

        tts.speak(text)
    }
}