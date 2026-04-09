package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.db.UserDao
import com.example.hearingsupport.data.local.db.UserEntity
import com.example.hearingsupport.data.security.PasswordHasher
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.User
import com.example.hearingsupport.domain.repository.UserRepository
import javax.inject.Inject

class LocalUserRepository @Inject constructor(
    private val userDao: UserDao,
    private val sessionRepository: SessionRepository,
    private val hasher: PasswordHasher
) : UserRepository {

    override suspend fun register(email: String, username: String, password: String): Long {
        val e = email.trim().lowercase()
        if (e.isBlank()) throw IllegalStateException("Введите email")
        val existing = userDao.findByEmail(e)
        if (existing != null) throw IllegalStateException("Аккаунт с таким email уже существует")

        val now = System.currentTimeMillis()
        val id = userDao.insert(
            UserEntity(
                email = e,
                username = username.trim(),
                passwordHash = hasher.hash(password),
                createdAt = now
            )
        )

        sessionRepository.setCurrentUserId(id)
        return id
    }

    override suspend fun login(email: String, password: String): Long {
        val e = email.trim().lowercase()
        val user = userDao.findByEmail(e) ?: throw IllegalStateException("User not found")
        val hash = hasher.hash(password)
        if (user.passwordHash != hash) throw IllegalStateException("Wrong password")

        sessionRepository.setCurrentUserId(user.id)
        return user.id
    }

    override suspend fun getUser(id: Long): User? {
        val u = userDao.findById(id) ?: return null
        return User(
            id = u.id,
            username = u.username,
            email = u.email
        )
    }

    override suspend fun updateProfile(id: Long, username: String, email: String) {
        userDao.updateProfile(
            id = id,
            username = username.trim(),
            email = email.trim().lowercase()
        )
    }

    override suspend fun existsByEmail(email: String): Boolean {
        return userDao.findByEmail(email.trim().lowercase()) != null
    }
}