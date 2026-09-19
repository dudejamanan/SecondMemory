package com.manan.secondmemory.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface MemoryDao {

    @Insert
    suspend fun insert(memory: Memory)

    @Query("SELECT * FROM memories ORDER BY timestamp DESC")
    suspend fun getAll(): List<Memory>

    @Query("""
        SELECT * FROM memories
        WHERE text LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
    """)
    suspend fun search(query: String): List<Memory>

    @Query("""
        SELECT * FROM memories
        ORDER BY timestamp DESC
        LIMIT 1
    """)
    suspend fun getLatestMemory(): Memory?
}