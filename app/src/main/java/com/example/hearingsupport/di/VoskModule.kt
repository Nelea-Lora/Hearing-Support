package com.example.hearingsupport.di

import android.content.Context
import com.example.hearingsupport.feature.audio.vosk.VoskModelProvider
import com.example.hearingsupport.feature.audio.vosk.VoskRecognizerFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object VoskModule {

    @Provides
    @Singleton
    fun provideVoskModelProvider(@ApplicationContext context: Context): VoskModelProvider {
        return VoskModelProvider(context, "vosk-model-small-ru-0.22")
    }

    @Provides
    @Singleton
    fun provideVoskRecognizerFactory(): VoskRecognizerFactory {
        return VoskRecognizerFactory()
    }
}