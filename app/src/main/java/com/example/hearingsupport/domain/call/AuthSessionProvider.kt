package com.example.hearingsupport.domain.call

interface AuthSessionProvider {
    fun currentUserId(): String?
    fun currentDisplayName(): String?
}