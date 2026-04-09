package com.example.hearingsupport.data.auth


import com.example.hearingsupport.domain.call.AuthSessionProvider
import com.google.firebase.auth.FirebaseAuth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthSessionProvider @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : AuthSessionProvider {

    override fun currentUserId(): String? {
        return firebaseAuth.currentUser?.uid
    }

    override fun currentDisplayName(): String? {
        return firebaseAuth.currentUser?.displayName
            ?: firebaseAuth.currentUser?.email
    }
}