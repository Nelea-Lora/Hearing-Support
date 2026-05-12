package com.example.hearingsupport.feature.soundsettings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.TrackedSoundItem
import com.example.hearingsupport.domain.repository.TrackedSoundNotifyMode
import com.example.hearingsupport.domain.repository.TrackedSoundRepository
import com.example.hearingsupport.feature.audio.yamnet.YamnetSoundCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SoundSettingsViewModel @Inject constructor(
    private val repository: TrackedSoundRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages

    val items: StateFlow<List<TrackedSoundUi>> =
        sessionRepository.currentUserId
            .filterNotNull()
            .flatMapLatest { userId ->
                repository.observe(userId).map { tracked ->
                    toUi(tracked)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addSound(soundLabel: String) {
        viewModelScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch
            val existing = items.value.firstOrNull { it.soundLabel == soundLabel }

            if (existing?.isAdded == true) {
                repository.save(
                    userId,
                    TrackedSoundItem(
                        id = existing.id,
                        userId = userId,
                        soundLabel = existing.soundLabel,
                        isEnabled = true,
                        notifyMode = existing.notifyMode,
                        gainDb = existing.gainDb
                    )
                )
                _messages.emit("\u0417\u0432\u0443\u043a \u0443\u0436\u0435 \u0434\u043e\u0431\u0430\u0432\u043b\u0435\u043d")
                return@launch
            }

            repository.save(
                userId,
                TrackedSoundItem(
                    id = 0,
                    userId = userId,
                    soundLabel = soundLabel,
                    isEnabled = true,
                    notifyMode = TrackedSoundNotifyMode.MESSAGE,
                    gainDb = DEFAULT_SOUND_GAIN_DB
                )
            )
            _messages.emit("\u0417\u0432\u0443\u043a \u0434\u043e\u0431\u0430\u0432\u043b\u0435\u043d")
        }
    }

    fun setEnabled(soundLabel: String, isEnabled: Boolean) {
        update(soundLabel) { item ->
            item.copy(isEnabled = isEnabled)
        }
    }

    fun setNotifyMode(soundLabel: String, notifyMode: Int) {
        update(soundLabel) { item ->
            item.copy(notifyMode = notifyMode)
        }
    }

    fun setGainDb(soundLabel: String, gainDb: Float) {
        update(soundLabel) { item ->
            item.copy(gainDb = gainDb.coerceIn(MIN_SOUND_GAIN_DB, MAX_SOUND_GAIN_DB))
        }
    }

    private fun update(soundLabel: String, transform: (TrackedSoundItem) -> TrackedSoundItem) {
        viewModelScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch
            val current = items.value.firstOrNull { it.soundLabel == soundLabel && it.isAdded } ?: return@launch

            repository.save(
                userId,
                transform(
                    TrackedSoundItem(
                        id = current.id,
                        userId = userId,
                        soundLabel = current.soundLabel,
                        isEnabled = current.isEnabled,
                        notifyMode = current.notifyMode,
                        gainDb = current.gainDb
                    )
                )
            )
        }
    }

    private fun toUi(tracked: List<TrackedSoundItem>): List<TrackedSoundUi> {
        val trackedByLabel = tracked.associateBy { it.soundLabel }

        return YamnetSoundCatalog.items.map { catalogItem ->
            val savedItem = trackedByLabel[catalogItem.soundLabel]

            TrackedSoundUi(
                id = savedItem?.id ?: 0,
                soundLabel = catalogItem.soundLabel,
                title = catalogItem.title,
                description = catalogItem.description,
                isAdded = savedItem != null,
                isEnabled = savedItem?.isEnabled ?: true,
                notifyMode = savedItem?.notifyMode ?: TrackedSoundNotifyMode.MESSAGE,
                gainDb = savedItem?.gainDb ?: DEFAULT_SOUND_GAIN_DB
            )
        }
    }

    private companion object {
        const val MIN_SOUND_GAIN_DB = -12f
        const val MAX_SOUND_GAIN_DB = 12f
        const val DEFAULT_SOUND_GAIN_DB = 6f
    }
}
