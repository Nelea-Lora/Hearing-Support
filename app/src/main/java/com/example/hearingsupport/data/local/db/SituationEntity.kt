package com.example.hearingsupport.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "situations")
data class SituationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val volume: Float,
    val enabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)