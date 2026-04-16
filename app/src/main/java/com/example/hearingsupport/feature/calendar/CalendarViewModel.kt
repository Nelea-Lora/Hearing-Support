package com.example.hearingsupport.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.repository.HearingTest
import com.example.hearingsupport.domain.repository.HearingTestRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val hearingTestRepository: HearingTestRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val tests = MutableStateFlow<List<CalendarTestUi>>(emptyList())
    private val selectedDate = MutableStateFlow<LocalDate?>(null)
    private val yearMonth = MutableStateFlow(YearMonth.now())
    private val isLoading = MutableStateFlow(true)

    val uiState: StateFlow<CalendarUiState> =
        combine(tests, selectedDate, yearMonth, isLoading) { tests, selectedDate, yearMonth, isLoading ->
            CalendarUiState(
                yearMonth = yearMonth,
                markedDates = tests.map { it.date }.toSet(),
                selectedDate = selectedDate,
                selectedTests = tests
                    .filter { it.date == selectedDate }
                    .sortedByDescending { it.finishedAt },
                isLoading = isLoading
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            CalendarUiState(isLoading = true)
        )

    init {
        viewModelScope.launch {
            sessionRepository.currentUserId
                .filterNotNull()
                .collect { userId ->
                    isLoading.value = true

                    val loaded = hearingTestRepository.listTests(userId)
                        .sortedByDescending { it.finishedAt }
                        .map { it.toUi() }
                    val today = LocalDate.now(ZoneId.systemDefault())

                    tests.value = loaded

                    val firstDate = loaded.firstOrNull()?.date
                    selectedDate.value = firstDate ?: today
                    yearMonth.value = YearMonth.from(firstDate ?: today)

                    isLoading.value = false
                }
        }
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        yearMonth.value = YearMonth.from(date)
    }

    fun previousMonth() {
        yearMonth.value = yearMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        yearMonth.value = yearMonth.value.plusMonths(1)
    }

    private fun HearingTest.toUi(): CalendarTestUi {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(finishedAt).atZone(zone).toLocalDate()
        val avgGain = thresholds
            .map { it.lowerGain.toDouble() }
            .average()
            .toFloat()
            .takeIf { thresholds.isNotEmpty() }
            ?: 0f

        return CalendarTestUi(
            id = id,
            date = date,
            startedAt = startedAt,
            finishedAt = finishedAt,
            avgLowerGain = avgGain,
            thresholds = thresholds.map {
                CalendarThresholdUi(
                    frequencyHz = it.frequencyHz,
                    lowerGain = it.lowerGain,
                    upperGain = it.upperGain
                )
            }
        )
    }
}
