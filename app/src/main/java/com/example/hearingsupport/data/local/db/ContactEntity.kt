package com.example.hearingsupport.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val ownerUserId: String,
    val userId: String,
    val name: String,
    val email: String
)