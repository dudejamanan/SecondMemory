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
                    ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    ALTER TABLE memories
                    ADD COLUMN supersededById INTEGER
                    """.trimIndent()
                )
            }
        }
    private val MIGRATION_2_3 =
        object : Migration(2, 3) {

            override fun migrate(
                database: SupportSQLiteDatabase
            ) {

                database.execSQL(
                    """
                ALTER TABLE memories
                ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1
                """.trimIndent()
                )

                database.execSQL(
                    """
                ALTER TABLE memories
                ADD COLUMN supersededById INTEGER
                """.trimIndent()
                )
            }
        }
    @Volatile
    private var INSTANCE: MemoryDatabase? = null

    fun getDatabase(
        context: Context
    ): MemoryDatabase {

        return INSTANCE
            ?: synchronized(this) {

                INSTANCE
                    ?: Room.databaseBuilder(
                        context.applicationContext,
                        MemoryDatabase::class.java,
                        "second_memory.db"
                    )
                        .addMigrations(
                            MIGRATION_1_2,
                            MIGRATION_2_3
                        )
                        .build()
                        .also {
                            INSTANCE = it
                        }
            }
    }
}