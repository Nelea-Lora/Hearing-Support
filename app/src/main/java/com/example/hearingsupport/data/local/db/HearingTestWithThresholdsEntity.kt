package com.example.hearingsupport.data.local.db

import androidx.room.Embedded
import androidx.room.Relation

data class HearingTestWithThresholdsEntity(
    @Embedded val test: HearingTestEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "testId"
    )
    val thresholds: List<HearingThresholdEntity>
)