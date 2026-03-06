package com.example.hearingsupport.data.local.mappers

import com.example.hearingsupport.data.local.db.HearingTestWithThresholdsEntity
import com.example.hearingsupport.data.local.db.UserHearingProfileEntity
import com.example.hearingsupport.domain.repository.HearingEqBand
import com.example.hearingsupport.domain.repository.HearingTest
import com.example.hearingsupport.domain.repository.HearingThreshold
import com.example.hearingsupport.feature.audio.ui.EqBandUi

fun HearingTestWithThresholdsEntity.toDomain(): HearingTest =
    HearingTest(
        id = test.id,
        userId = test.userId,
        startedAt = test.startedAt,
        finishedAt = test.finishedAt,
        thresholds = thresholds.map { HearingThreshold(it.frequencyHz, it.lowerGain, it.upperGain) }
    )
fun UserHearingProfileEntity.toDomain() =
    HearingEqBand(
        frequencyHz = frequencyHz,
        boostDb = boostDb
    )

fun HearingEqBand.toUi() =
    EqBandUi(
        frequencyHz = frequencyHz,
        boostDb = boostDb
    )
fun EqBandUi.toDomain() =
    HearingEqBand(frequencyHz, boostDb)