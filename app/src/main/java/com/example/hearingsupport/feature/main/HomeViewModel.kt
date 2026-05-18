package com.example.hearingsupport.feature.main

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.repository.SafeListeningRepository
import com.example.hearingsupport.domain.repository.SafeListeningStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class HomeViewModel @Inject constructor(
    safeListeningRepository: SafeListeningRepository
) : ViewModel() {
    val safeListening: StateFlow<SafeListeningUi?> = safeListeningRepository.stats
        .map { stats ->
            if (!stats.hasListeningData) {
                null
            } else {
                stats.toUi()
            }
        }
        .onEach { safeListeningState ->
            Log.d("HomeViewModel", "safeListeningState=$safeListeningState")
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private fun SafeListeningStats.toUi(): SafeListeningUi {
        val currentDb = lastEstimatedDbA?.roundToInt() ?: 0
        val remainingSeconds = when {
            currentDb >= 95 -> SAFE_SECONDS_100 - listeningSeconds100
            currentDb >= 85 -> SAFE_SECONDS_90 - listeningSeconds90
            else -> SAFE_SECONDS_80 - listeningSeconds80
        }.coerceAtLeast(0L)

        return SafeListeningUi(
            currentLevelText = "$currentDb дБ",
            remainingTimeText = formatDuration(remainingSeconds)
        )
    }

    private fun formatDuration(totalSeconds: Long): String {
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L

        return when {
            hours > 0L && minutes > 0L -> "$hours ч $minutes мин"
            hours > 0L -> "$hours ч"
            else -> "$minutes мин"
        }
    }

    private companion object {
        const val SAFE_SECONDS_80 = 40L * 60L * 60L
        const val SAFE_SECONDS_90 = 4L * 60L * 60L
        const val SAFE_SECONDS_100 = 24L * 60L
    }
}

data class SafeListeningUi(
    val currentLevelText: String,
    val remainingTimeText: String
)
