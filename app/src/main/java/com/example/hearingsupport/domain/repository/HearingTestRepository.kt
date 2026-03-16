package com.example.hearingsupport.domain.repository

interface HearingTestRepository {
    suspend fun saveTest(
        userId: Long,
        startedAt: Long,
        finishedAt: Long,
        thresholds: List<HearingThreshold>
    ): Long

    suspend fun listTests(userId: Long): List<HearingTest>
}