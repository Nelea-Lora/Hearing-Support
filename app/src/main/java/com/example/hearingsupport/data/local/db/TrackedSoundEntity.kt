package com.example.hearingsupport.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tracked_sounds",
    indices = [
        Index(value = ["userId", "soundLabel"], unique = true)
    ]
)
data class TrackedSoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val soundLabel: String,
    val isEnabled: Boolean,
    val notifyMode: Int,
    val gainDb: Float
)
