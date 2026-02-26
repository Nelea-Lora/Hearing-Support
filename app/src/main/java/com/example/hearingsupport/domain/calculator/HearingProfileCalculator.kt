package com.example.hearingsupport.domain.calculator

import com.example.hearingsupport.domain.repository.HearingEqBand
import com.example.hearingsupport.domain.repository.HearingThreshold

object HearingProfileCalculator {
    fun thresholdsToProfile(
        thresholds: List<HearingThreshold>,
        referenceGain: Float = 0.05f
    ): List<HearingEqBand> =
        thresholds.map {
            val ratio = it.lowerGain / referenceGain
            val db = 20 * kotlin.math.log10(ratio.toDouble())
            HearingEqBand(
                frequencyHz = it.frequencyHz,
                boostDb = db.toInt().coerceIn(0, 15)
            )
        }
}