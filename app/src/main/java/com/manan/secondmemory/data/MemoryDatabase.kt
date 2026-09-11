package com.manan.secondmemory.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Memory::class],
    version = 1,
    exportSchema = false
)
abstract class MemoryDatabase : RoomDatabase() {

    abstract fun memoryDao(): MemoryDao
}