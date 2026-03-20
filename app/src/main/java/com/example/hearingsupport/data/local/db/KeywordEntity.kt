package com.example.hearingsupport.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "keywords")
data class KeywordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val phrase: String,
    val enabled: Boolean,
    val sensitivity: Int,
    val gainDb: Float,
    val boostDurationMs: Long,
    val notifyMode: Int,
    val notifyVibrate: Boolean,
    val notifySoundUri: String?,
    val situationId: Long?,
    val createdAt: Long,
    val updatedAt: Long
)