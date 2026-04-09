package com.example.hearingsupport.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserEntity::class, HearingTestEntity::class, HearingThresholdEntity::class,
        UserHearingProfileEntity::class, KeywordEntity::class, SituationEntity::class, ContactEntity::class],
    version = 10
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun hearingTestDao(): HearingTestDao
    abstract fun hearingProfileDao(): HearingProfileDao
    abstract fun keywordDao(): KeywordDao
    abstract fun situationDao(): SituationDao
    abstract fun contactsDao(): ContactsDao
}