package com.example.hearingsupport.domain.repository

data class HearingTest(
    val id: Long,
    val userId: Long,
    val startedAt: Long,
    val finishedAt: Long,
    val thresholds: List<HearingThreshold>
)