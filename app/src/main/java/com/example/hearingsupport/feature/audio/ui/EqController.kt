package com.example.hearingsupport.feature.audio.ui

import android.media.audiofx.Equalizer
import kotlin.math.abs

data class EqBandUi(
    val frequencyHz: Int,
    val boostDb: Int
)

class EqController {
    private var eq: Equalizer? = null

    fun attach(audioSessionId: Int) {
        release()
        eq = Equalizer(0, audioSessionId).apply {
            enabled = true
        }
    }

    fun apply(profile: List<EqBandUi>) {
        val e = eq ?: return
        val bands = e.numberOfBands.toInt()
        if (bands <= 0) return

        val range = e.bandLevelRange
        val minLevel = range[0].toInt()
        val maxLevel = range[1].toInt()

        val levels = IntArray(bands)

        for (p in profile) {
            val band = e.getBand((p.frequencyHz * 1000)).toInt()
            val levelMb = (p.boostDb * 100).coerceIn(minLevel, maxLevel)
            if (abs(levelMb) > abs(levels[band])) levels[band] = levelMb
        }

        for (b in 0 until bands) {
            e.setBandLevel(b.toShort(), levels[b].toShort())
        }
    }

    fun release() {
        eq?.release()
        eq = null
    }
}
