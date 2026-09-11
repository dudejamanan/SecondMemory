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
}