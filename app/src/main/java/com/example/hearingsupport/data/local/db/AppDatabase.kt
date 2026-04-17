package com.example.hearingsupport.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserEntity::class, HearingTestEntity::class, HearingThresholdEntity::class,
        UserHearingProfileEntity::class, KeywordEntity::class, SituationEntity::class,
        ContactEntity::class, TrackedSoundEntity::class],
    version = 12
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun hearingTestDao(): HearingTestDao
    abstract fun hearingProfileDao(): HearingProfileDao
    abstract fun keywordDao(): KeywordDao
    abstract fun trackedSoundDao(): TrackedSoundDao
    abstract fun situationDao(): SituationDao
    abstract fun contactsDao(): ContactsDao
}
