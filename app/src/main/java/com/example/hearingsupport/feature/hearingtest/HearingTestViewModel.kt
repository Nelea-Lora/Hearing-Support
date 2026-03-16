package com.example.hearingsupport.feature.hearingtest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.calculator.HearingProfileCalculator
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.HearingTestRepository
import com.example.hearingsupport.domain.repository.HearingThreshold
import com.example.hearingsupport.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HearingThresholdUi(
    val frequencyHz: Int,
    val lowerGain: Float,
    val upperGain: Float
)

data class HearingTestUiState(
    val frequencies: List<Int> = listOf(
        125, 250, 500, 750,
        1000, 1500, 2000, 3000,
        4000, 6000, 8000, 10000, 12000
    ),
    val isRunning: Boolean = false,
    val stepIndex: Int = 0,
    val total: Int = 0,
    val currentGain: Float = 0.05f,
    val countdown: Int = 0,
    val isTonePlaying: Boolean = false,
    val thresholds: List<HearingThresholdUi> = emptyList()
) {
    val currentFreq: Int? get() = frequencies.getOrNull(stepIndex)
}

sealed class HearingTestEvent {
    data object Start : HearingTestEvent()
    data object Stop : HearingTestEvent()
    data object Heard : HearingTestEvent()
}

@HiltViewModel
class HearingTestViewModel @Inject constructor(
    private val repo: HearingTestRepository,
    private val profileRepository: HearingProfileRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val player = TonePlayer()

    private val minGain = 0.05f
    private val maxGain = 0.35f
    private val toneMs = 2000L
    private val pauseMs = 700L
    private val tickMs = 50L

    private val initialGain = 0.2f
    private val stepUp = 0.02f
    private val stepDown = 0.01f

    private var job: Job? = null
    private var heardFlag = false
    private var userId: Long? = null
    private var savedOnce = false
    private var startedAtMs: Long = 0L

    private val _state = MutableStateFlow(
        HearingTestUiState(
            total = 6,
            currentGain = minGain
        )
    )
    val state: StateFlow<HearingTestUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRepository.currentUserId.collect { id ->
                userId = id
            }
        }
    }

    fun onEvent(e: HearingTestEvent) {
        when (e) {
            HearingTestEvent.Start -> start()
            HearingTestEvent.Stop -> stop()
            HearingTestEvent.Heard -> heard()
        }
    }

    private fun start() {
        if (_state.value.isRunning) return
        savedOnce = false
        heardFlag = false
        startedAtMs = System.currentTimeMillis()
        _state.update {
            it.copy(
                isRunning = true,
                stepIndex = 0,
                total = it.frequencies.size,
                currentGain = minGain,
                countdown = 0,
                isTonePlaying = false,
                thresholds = emptyList()
            )
        }
        job?.cancel()
        job = viewModelScope.launch { runTest() }
    }

    private fun stop() {
        job?.cancel()
        job = null
        heardFlag = false
        player.stop()
        startedAtMs = 0L
        _state.update { it.copy(isRunning = false, stepIndex = 0, countdown = 0, isTonePlaying = false, currentGain = minGain) }
    }

    private fun heard() {
        if (!_state.value.isRunning) return
        if (!_state.value.isTonePlaying) return
        heardFlag = true
    }

    private suspend fun testFrequency(freq: Int): Pair<Float, Float> {
        var gain = initialGain
        var lowerFound = false
        var lowerThreshold = minGain
        var upperThreshold = maxGain

        while (_state.value.isRunning) {
            heardFlag = false
            _state.update { it.copy(isTonePlaying = true, currentGain = gain) }
            player.start(freq, gain)

            var elapsed = 0L
            while (_state.value.isRunning && elapsed < toneMs && !heardFlag) {
                delay(tickMs)
                elapsed += tickMs
            }

            player.stop()
            _state.update { it.copy(isTonePlaying = false) }

            if (!_state.value.isRunning) break

            if (heardFlag) {
                lowerThreshold = gain
                lowerFound = true
                gain = (gain - stepDown).coerceAtLeast(minGain)
            } else {
                if (!lowerFound) {
                    gain = (gain + stepUp).coerceAtMost(maxGain)
                } else {
                    upperThreshold = gain
                    break
                }
            }

            pauseWithCountdown()
        }

        return lowerThreshold to upperThreshold
    }

    private suspend fun runTest() {
        while (_state.value.isRunning) {
            val freq = _state.value.currentFreq ?: break
            val result = testFrequency(freq)
            _state.update { st ->
                st.copy(
                    thresholds = st.thresholds + HearingThresholdUi(
                        frequencyHz = freq,
                        lowerGain = result.first,
                        upperGain = result.second
                    )
                )
            }
            if (!advanceFrequency()) break
        }
        finishAndSave()
    }

    private suspend fun pauseWithCountdown() {
        var left = pauseMs
        while (_state.value.isRunning && left > 0L) {
            val sec = ((left + 999L) / 1000L).toInt()
            _state.update { it.copy(countdown = sec) }
            delay(200L)
            left -= 200L
        }
        _state.update { it.copy(countdown = 0) }
    }

    private fun advanceFrequency(): Boolean {
        val s = _state.value
        val next = s.stepIndex + 1
        return if (next >= s.frequencies.size) {
            false
        } else {
            _state.update { it.copy(stepIndex = next, currentGain = minGain, countdown = 0, isTonePlaying = false) }
            true
        }
    }

    private suspend fun finishAndSave() {
        if (savedOnce) return
        savedOnce = true

        player.stop()
        _state.update {
            it.copy(
                isRunning = false,
                countdown = 0,
                isTonePlaying = false,
                stepIndex = 0,
                currentGain = minGain
            )
        }

        val uid = userId ?: return
        val finishedAtMs = System.currentTimeMillis()
        val realStartedAt = startedAtMs.takeIf { it > 0L } ?: finishedAtMs

        val thresholds = _state.value.thresholds.map {
            HearingThreshold(
                frequencyHz = it.frequencyHz,
                lowerGain = it.lowerGain,
                upperGain = it.upperGain
            )
        }

        repo.saveTest(
            userId = uid,
            startedAt = realStartedAt,
            finishedAt = finishedAtMs,
            thresholds = thresholds
        )

        val profile = HearingProfileCalculator.thresholdsToProfile(thresholds)
        profileRepository.saveProfile(uid, profile)
        startedAtMs = 0L
    }

    override fun onCleared() {
        job?.cancel()
        player.release()
        super.onCleared()
    }

}
