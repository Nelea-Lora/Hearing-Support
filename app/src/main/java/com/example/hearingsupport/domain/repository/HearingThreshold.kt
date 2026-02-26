package com.example.hearingsupport.domain.repository

data class HearingThreshold(
    val frequencyHz: Int,
    val lowerGain: Float,
    val upperGain: Float
)