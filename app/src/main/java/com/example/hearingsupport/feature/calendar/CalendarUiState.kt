package com.example.hearingsupport.feature.calendar

import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val yearMonth: YearMonth = YearMonth.now(),
    val markedDates: Set<LocalDate> = emptySet(),
    val selectedDate: LocalDate? = null,
    val selectedTests: List<CalendarTestUi> = emptyList(),
    val isLoading: Boolean = false
)