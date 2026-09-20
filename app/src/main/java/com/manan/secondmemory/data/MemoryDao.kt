package com.manan.secondmemory.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface MemoryDao {

    @Insert
    suspend fun insert(
        memory: Memory
    ): Long

    @Query("""
        SELECT * FROM memories
        WHERE isActive = 1
        ORDER BY timestamp DESC
    """)
    suspend fun getAll(): List<Memory>

    @Query("""
        SELECT * FROM memories
        WHERE isActive = 1
        AND text LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
    """)
    suspend fun search(
        query: String
    ): List<Memory>

    @Query("""
        SELECT * FROM memories
        ORDER BY timestamp DESC
        LIMIT 1
    """)
    suspend fun getLatestMemory(): Memory?

    @Query("""
        UPDATE memories
        SET isActive = 0,
            supersededById = :newMemoryId
        WHERE id = :oldMemoryId
    """)
    suspend fun markAsSuperseded(
        oldMemoryId: Long,
        newMemoryId: Long
    )

    @Query("""
        SELECT * FROM memories
        WHERE id = :id
        LIMIT 1
    """)
    suspend fun getById(
        id: Long
    ): Memory?
}