package com.example.hearingsupport.data.remote

data class ContactDto(
    val id: Long,
    val ownerUserId: String,
    val userId: String,
    val name: String,
    val email: String
)