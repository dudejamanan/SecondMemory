package com.manan.secondmemory.data

class MemoryRepository(
    private val memoryDao: MemoryDao
) {

    suspend fun insertMemory(memory: Memory) {
        memoryDao.insert(memory)
    }

    suspend fun getAllMemories(): List<Memory> {
        return memoryDao.getAll()
    }

    suspend fun searchMemories(query: String): List<Memory> {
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

        val results = mutableListOf<Memory>()

        for (word in words) {

            val matches =
                memoryDao.search(word)

            results.addAll(matches)
        }

        return results
            .distinctBy { it.id }
            .take(5)
    }
}