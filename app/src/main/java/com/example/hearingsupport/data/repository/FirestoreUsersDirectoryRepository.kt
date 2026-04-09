package com.example.hearingsupport.data.repository

import com.example.hearingsupport.domain.call.AppUserDirectory
import com.example.hearingsupport.domain.call.UsersDirectoryRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirestoreUsersDirectoryRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : UsersDirectoryRepository {

    override suspend fun upsertUser(
        userId: String,
        name: String,
        email: String
    ) {
        val payload = hashMapOf(
            "userId" to userId,
            "name" to name.trim(),
            "email" to email.trim().lowercase()
        )

        firestore.collection("users")
            .document(userId)
            .set(payload, SetOptions.merge())
            .await()
    }

    override suspend fun findUserByEmail(email: String): AppUserDirectory? {
        val normalizedEmail = email.trim().lowercase()

        val snapshot = firestore.collection("users")
            .whereEqualTo("email", normalizedEmail)
            .limit(1)
            .get()
            .await()

        val doc = snapshot.documents.firstOrNull() ?: return null

        return AppUserDirectory(
            userId = doc.id,
            name = doc.getString("name").orEmpty(),
            email = doc.getString("email").orEmpty()
        )
    }

    override suspend fun findUserById(userId: String): AppUserDirectory? {
        val doc = firestore.collection("users")
            .document(userId)
            .get()
            .await()

        if (!doc.exists()) return null

        return AppUserDirectory(
            userId = doc.id,
            name = doc.getString("name").orEmpty(),
            email = doc.getString("email").orEmpty()
        )
    }
}