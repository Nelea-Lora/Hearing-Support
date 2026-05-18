package com.example.hearingsupport.di

import android.content.Context
import androidx.room.Room
import com.example.hearingsupport.data.local.db.AppDatabase
import com.example.hearingsupport.data.local.db.ContactsDao
import com.example.hearingsupport.data.local.db.HearingProfileDao
import com.example.hearingsupport.data.local.db.HearingTestDao
import com.example.hearingsupport.data.local.db.KeywordDao
import com.example.hearingsupport.data.local.db.SituationDao
import com.example.hearingsupport.data.local.db.TrackedSoundDao
import com.example.hearingsupport.data.local.db.UserDao
import com.example.hearingsupport.data.repository.DataStoreSafeListeningRepository
import com.example.hearingsupport.data.repository.LocalContactsRepository
import com.example.hearingsupport.data.repository.LocalHearingProfileRepository
import com.example.hearingsupport.data.repository.LocalHearingTestRepository
import com.example.hearingsupport.data.repository.LocalKeywordRepository
import com.example.hearingsupport.data.repository.LocalSessionRepository
import com.example.hearingsupport.data.repository.LocalSituationRepository
import com.example.hearingsupport.data.repository.LocalTrackedSoundRepository
import com.example.hearingsupport.data.repository.LocalUserRepository
import com.example.hearingsupport.data.security.PasswordHasher
import com.example.hearingsupport.data.security.Sha256PasswordHasher
import com.example.hearingsupport.domain.repository.ContactsRepository
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.HearingTestRepository
import com.example.hearingsupport.domain.repository.KeywordRepository
import com.example.hearingsupport.domain.repository.SafeListeningRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.SituationRepository
import com.example.hearingsupport.domain.repository.TrackedSoundRepository
import com.example.hearingsupport.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DbModule {

    @Provides
    @Singleton
    fun provideDb(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "app.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideUserDao(db: AppDatabase): UserDao = db.userDao()


    @Provides
    fun provideHearingTestDao(db: AppDatabase): HearingTestDao = db.hearingTestDao()

    @Provides
    fun provideHearingProfileDao(db: AppDatabase): HearingProfileDao = db.hearingProfileDao()

    @Provides
    fun provideKeywordDao(db: AppDatabase): KeywordDao = db.keywordDao()

    @Provides
    fun provideTrackedSoundDao(db: AppDatabase): TrackedSoundDao = db.trackedSoundDao()

    @Provides
    fun provideSituationDao(db: AppDatabase): SituationDao = db.situationDao()

    @Provides
    fun provideContactsDao(db: AppDatabase): ContactsDao = db.contactsDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepoModule {

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: LocalUserRepository): UserRepository

    @Binds
    @Singleton
    abstract fun bindSessionRepository(impl: LocalSessionRepository): SessionRepository

    @Binds
    @Singleton
    abstract fun bindPasswordHasher(impl: Sha256PasswordHasher): PasswordHasher

    @Binds
    @Singleton
    abstract fun bindHearingTestRepository(impl: LocalHearingTestRepository): HearingTestRepository

    @Binds
    @Singleton
    abstract fun bindHearingProfileRepository(impl: LocalHearingProfileRepository): HearingProfileRepository

    @Binds
    @Singleton
    abstract fun bindKeywordRepository(impl: LocalKeywordRepository): KeywordRepository

    @Binds
    @Singleton
    abstract fun bindSituationRepository(impl: LocalSituationRepository): SituationRepository

    @Binds
    @Singleton
    abstract fun bindTrackedSoundRepository(impl: LocalTrackedSoundRepository): TrackedSoundRepository

    @Binds
    @Singleton
    abstract fun bindContactsRepository(impl: LocalContactsRepository): ContactsRepository

    @Binds
    @Singleton
    abstract fun bindSafeListeningRepository(impl: DataStoreSafeListeningRepository): SafeListeningRepository
}
