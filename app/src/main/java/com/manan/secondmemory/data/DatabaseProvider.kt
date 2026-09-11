package com.manan.secondmemory.data

import android.content.Context
import androidx.room.Room

object DatabaseProvider {

    @Volatile
    private var INSTANCE: MemoryDatabase? = null

    fun getDatabase(context: Context): MemoryDatabase {
        return INSTANCE ?: synchronized(this) {

            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                MemoryDatabase::class.java,
                "second_memory.db"
            ).build().also {
                INSTANCE = it
            }
        }
    }
}