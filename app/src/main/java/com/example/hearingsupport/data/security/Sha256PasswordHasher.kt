package com.example.hearingsupport.data.security

import java.security.MessageDigest
import javax.inject.Inject

class Sha256PasswordHasher @Inject constructor() : PasswordHasher {
    override fun hash(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}