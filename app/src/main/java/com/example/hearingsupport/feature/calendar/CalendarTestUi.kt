package com.example.hearingsupport.feature.calendar

import java.time.LocalDate

data class CalendarTestUi(
    val id: Long,
    val date: LocalDate,
    val startedAt: Long,
    val finishedAt: Long,
    val avgLowerGain: Float,
    val thresholds: List<CalendarThresholdUi>
)