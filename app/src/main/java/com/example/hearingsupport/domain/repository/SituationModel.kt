package com.example.hearingsupport.domain.repository

data class SituationModel(
    val id: Long,
    val userId: Long,
    val title: String,
    val volume: Float,
    val enabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)