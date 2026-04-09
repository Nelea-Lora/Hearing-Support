package com.example.hearingsupport.domain.repository

data class ContactModel(
    val id: Long,
    val userId: String,
    val name: String,
    val email: String
)