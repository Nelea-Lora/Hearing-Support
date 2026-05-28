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

    @Query("SELECT DISTINCT userId FROM hearing_tests")
    suspend fun listUserIdsWithTests(): List<Long>

    @Query("SELECT id FROM hearing_tests WHERE userId = :userId AND finishedAt < :finishedBefore")
    suspend fun findTestIdsFinishedBefore(userId: Long, finishedBefore: Long): List<Long>

    @Query("SELECT id FROM hearing_tests WHERE userId = :userId ORDER BY finishedAt DESC LIMIT -1 OFFSET :keepCount")
    suspend fun findTestIdsBeyondKeepLimit(userId: Long, keepCount: Int): List<Long>

    @Query("DELETE FROM hearing_thresholds WHERE testId IN (:testIds)")
    suspend fun deleteThresholdsByTestIds(testIds: List<Long>): Int

    @Query("DELETE FROM hearing_tests WHERE id IN (:testIds)")
    suspend fun deleteTestsByIds(testIds: List<Long>): Int

    @Query("DELETE FROM hearing_thresholds WHERE testId NOT IN (SELECT id FROM hearing_tests)")
    suspend fun deleteOrphanThresholds(): Int

    @Query("SELECT id FROM hearing_tests WHERE userId = :userId ORDER BY finishedAt DESC LIMIT 1")
    suspend fun findLatestTestId(userId: Long): Long?

    @Transaction
    suspend fun pruneTests(
        userId: Long,
        keepCount: Int,
        finishedBefore: Long
    ): Int {
        val latestTestId = findLatestTestId(userId)
        val expiredIds = findTestIdsFinishedBefore(userId, finishedBefore)
        val overflowIds = findTestIdsBeyondKeepLimit(userId, keepCount)

        val testIdsToDelete = (expiredIds + overflowIds)
            .distinct()
            .filter { it != latestTestId }

        if (testIdsToDelete.isEmpty()) {
            return 0
        }

        deleteThresholdsByTestIds(testIdsToDelete)
        return deleteTestsByIds(testIdsToDelete)
    }
}
