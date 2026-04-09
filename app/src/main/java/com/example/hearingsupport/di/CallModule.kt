package com.example.hearingsupport.di

import com.example.hearingsupport.data.auth.FirebaseAuthSessionProvider
import com.example.hearingsupport.data.remote.AppAwareCallCoordinator
import com.example.hearingsupport.data.remote.DefaultAgoraCallManager
import com.example.hearingsupport.data.remote.LocalizedIncomingCallNotifier
import com.example.hearingsupport.data.repository.FirestoreCallSignalingRepository
import com.example.hearingsupport.data.repository.FirestoreUsersDirectoryRepository
import com.example.hearingsupport.domain.call.AgoraCallManager
import com.example.hearingsupport.domain.call.AuthSessionProvider
import com.example.hearingsupport.domain.call.CallCoordinator
import com.example.hearingsupport.domain.call.IncomingCallNotifier
import com.example.hearingsupport.domain.call.UsersDirectoryRepository
import com.example.hearingsupport.domain.repository.CallSignalingRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CallFirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return FirebaseAuth.getInstance()
    }

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance()
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CallBindModule {

    @Binds
    @Singleton
    abstract fun bindCallCoordinator(
        impl: AppAwareCallCoordinator
    ): CallCoordinator

    @Binds
    @Singleton
    abstract fun bindCallSignalingRepository(
        impl: FirestoreCallSignalingRepository
    ): CallSignalingRepository

    @Binds
    @Singleton
    abstract fun bindUsersDirectoryRepository(
        impl: FirestoreUsersDirectoryRepository
    ): UsersDirectoryRepository

    @Binds
    @Singleton
    abstract fun bindAuthSessionProvider(
        impl: FirebaseAuthSessionProvider
    ): AuthSessionProvider

    @Binds
    @Singleton
    abstract fun bindAgoraCallManager(
        impl: DefaultAgoraCallManager
    ): AgoraCallManager

    @Binds
    @Singleton
    abstract fun bindIncomingCallNotifier(
        impl: LocalizedIncomingCallNotifier
    ): IncomingCallNotifier
}
