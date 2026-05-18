package com.example.hearingsupport.di

import android.content.Context
import com.example.hearingsupport.data.local.datastore.SafeListeningStore
import com.example.hearingsupport.data.local.datastore.SessionStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SessionModule {

    @Provides
    @Singleton
    fun provideSessionStore(@ApplicationContext context: Context): SessionStore =
        SessionStore(context)

    @Provides
    @Singleton
    fun provideSafeListeningStore(@ApplicationContext context: Context): SafeListeningStore =
        SafeListeningStore(context)
}
