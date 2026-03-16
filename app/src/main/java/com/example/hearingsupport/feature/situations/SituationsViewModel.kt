package com.example.hearingsupport.feature.situations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.SituationModel
import com.example.hearingsupport.domain.repository.SituationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SituationCardUi(
    val id: Long,
    val title: String,
    val volume: Float,
    val specialWordsCount: Int,
    val enabled: Boolean
)

@HiltViewModel
class SituationsViewModel @Inject constructor(
    private val repository: SituationRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val items: StateFlow<List<SituationCardUi>> =
        sessionRepository.currentUserId
            .filterNotNull()
            .flatMapLatest { userId ->
                repository.observe(userId).map { list ->
                    list.map { it.toUi() }
                }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                emptyList()
            )

    fun addSituation(title: String) {
        val value = title.trim()
        if (value.isBlank()) return

        viewModelScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch
            repository.add(userId, value)
        }
    }

    fun setEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(id, enabled)
        }
    }

    fun setVolume(id: Long, volume: Float) {
        viewModelScope.launch {
            repository.setVolume(id, volume)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    private fun SituationModel.toUi(): SituationCardUi {
        return SituationCardUi(
            id = id,
            title = title,
            volume = volume,
            specialWordsCount = 0,
            enabled = enabled
        )
    }
}