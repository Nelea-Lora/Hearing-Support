package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.db.HearingTestDao
import com.example.hearingsupport.data.local.db.HearingTestEntity
import com.example.hearingsupport.data.local.db.HearingThresholdEntity
import com.example.hearingsupport.data.local.mappers.toDomain
import com.example.hearingsupport.domain.repository.HearingTest
import com.example.hearingsupport.domain.repository.HearingTestRepository
import com.example.hearingsupport.domain.repository.HearingThreshold
import javax.inject.Inject

class LocalHearingTestRepository @Inject constructor(
    private val dao: HearingTestDao
) : HearingTestRepository {

    override suspend fun saveTest(
        userId: Long,
        startedAt: Long,
        finishedAt: Long,
        thresholds: List<HearingThreshold>
    ): Long {
        val avgGain = thresholds
            .map { it.lowerGain.toDouble() }
            .average()
            .toFloat()
            .takeIf { thresholds.isNotEmpty() }

        val test = HearingTestEntity(
            userId = userId,
            startedAt = startedAt,
            finishedAt = finishedAt,
            avgGain = avgGain
        )

        val items = thresholds.map {
            HearingThresholdEntity(
                testId = 0,
                frequencyHz = it.frequencyHz,
                lowerGain = it.lowerGain,
                upperGain = it.upperGain
            )
        }

        return dao.insertFull(test, items)
    }

    override suspend fun listTests(userId: Long): List<HearingTest> =
        dao.listTestsWithThresholds(userId).map { it.toDomain() }
}