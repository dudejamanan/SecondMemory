package com.manan.secondmemory.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseProvider {

    private val MIGRATION_1_2 =
        object : Migration(1, 2) {

            override fun migrate(
                database: SupportSQLiteDatabase
            ) {

                database.execSQL(
                    """
                    ALTER TABLE memories
                    ADD COLUMN embedding BLOB
                    """.trimIndent()
                )
            }
        }

    @Volatile
    private var INSTANCE: MemoryDatabase? = null

    fun getDatabase(
        context: Context
    ): MemoryDatabase {

        return INSTANCE ?: synchronized(this) {

            INSTANCE ?: Room
                .databaseBuilder(
                    context.applicationContext,
                    MemoryDatabase::class.java,
                    "second_memory.db"
                )
                .addMigrations(MIGRATION_1_2)
                .build()
                .also {
                    INSTANCE = it
                }
        }
    }
}