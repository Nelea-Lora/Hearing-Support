package com.example.hearingsupport.data.security

interface PasswordHasher {
    fun hash(password: String): String
}