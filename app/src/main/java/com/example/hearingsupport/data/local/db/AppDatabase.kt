package com.example.hearingsupport.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserEntity::class, HearingTestEntity::class, HearingThresholdEntity::class,
        UserHearingProfileEntity::class],
    version = 3
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun hearingTestDao(): HearingTestDao
    abstract fun hearingProfileDao(): HearingProfileDao
}