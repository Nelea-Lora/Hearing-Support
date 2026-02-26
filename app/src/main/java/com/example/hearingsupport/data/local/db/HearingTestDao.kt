package com.example.hearingsupport.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface HearingTestDao {
    @Insert
    suspend fun insertTest(test: HearingTestEntity): Long

    @Insert
    suspend fun insertThresholds(items: List<HearingThresholdEntity>)

    @Transaction
    suspend fun insertFull(test: HearingTestEntity, thresholds: List<HearingThresholdEntity>): Long {
        val testId = insertTest(test)
        insertThresholds(thresholds.map { it.copy(testId = testId) })
        return testId
    }

    @Query("SELECT * FROM hearing_tests WHERE userId = :userId ORDER BY finishedAt DESC")
    suspend fun listTests(userId: Long): List<HearingTestEntity>

    @Transaction
    @Query("SELECT * FROM hearing_tests WHERE userId = :userId ORDER BY finishedAt DESC")
    suspend fun listTestsWithThresholds(userId: Long): List<HearingTestWithThresholdsEntity>

    @Transaction
    @Query("SELECT * FROM hearing_tests WHERE id = :testId LIMIT 1")
    suspend fun getTestWithThresholds(testId: Long): HearingTestWithThresholdsEntity?
}