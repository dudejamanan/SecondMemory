package com.manan.secondmemory.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memories")
data class Memory(

    @field:PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val text: String,

    val type: String,

    val timestamp: Long,

    val embedding: ByteArray? = null,

    val isActive: Boolean = true,

    val supersededById: Long? = null
)