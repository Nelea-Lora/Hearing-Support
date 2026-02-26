package com.example.hearingsupport.di

import android.content.Context
import com.example.hearingsupport.data.local.datastore.SessionStore
import com.example.hearingsupport.data.repository.LocalSessionRepository
import com.example.hearingsupport.domain.repository.SessionRepository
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
}
