package com.example.hearingsupport.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarScreen(
    onOpenDrawer: () -> Unit,
    vm: CalendarViewModel = hiltViewModel()
) {
    val uiState = vm.uiState.collectAsStateWithLifecycle().value

    val monthNames = remember {
        listOf(
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
        )
    }

    val scrollState = rememberScrollState()
    val weeks = remember(uiState.yearMonth) { buildMonthWeeks(uiState.yearMonth) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2B2B2B), Color(0xFF8A8A8A))
                )
            )
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, bottom = 22.dp)
                .verticalScroll(scrollState)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(38.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF111111), Color(0xFFBEBEBE))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                        tint = Color.White
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "Календарь",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.96f),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = vm::previousMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                tint = Color(0xFF111111)
                            )
                        }

                        Text(
                            text = "${monthNames[uiState.yearMonth.monthValue - 1]} ${uiState.yearMonth.year}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF111111),
                            textAlign = TextAlign.Center
                        )

                        IconButton(onClick = vm::nextMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF111111)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { d ->
                            Text(
                                text = d,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF111111).copy(alpha = 0.55f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        weeks.forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                week.forEach { day ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(62.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (day == null) {
                                            Spacer(modifier = Modifier.size(1.dp))
                                        } else {
                                            val date = uiState.yearMonth.atDay(day)
                                            val hasTest = uiState.markedDates.contains(date)
                                            val selected = uiState.selectedDate == date

                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .border(
                                                        width = if (selected) 2.dp else 1.dp,
                                                        color = when {
                                                            selected -> Color(0xFF111111)
                                                            hasTest -> Color(0xFF111111).copy(alpha = 0.12f)
                                                            else -> Color.Transparent
                                                        },
                                                        shape = RoundedCornerShape(16.dp)
                                                    )
                                                    .background(
                                                        when {
                                                            selected -> Color(0xFF111111)
                                                            hasTest -> Color(0xFF111111).copy(alpha = 0.10f)
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .clickable {
                                                        vm.selectDate(date)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = day.toString(),
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (selected) Color.White else Color(0xFF111111)
                                                    )

                                                    if (hasTest) {
                                                        Text(
                                                            text = "Тест",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (selected) Color.White.copy(alpha = 0.85f) else Color(0xFF111111).copy(alpha = 0.65f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Информация о тесте",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 2.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.selectedTests.isEmpty()) {
                SelectedDateStatusCard(selectedDate = uiState.selectedDate)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    uiState.selectedTests.forEach { test ->
                        SelectedTestCard(test = test)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySelectedDateCard(selectedDate: LocalDate?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color.White.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Выберите дату с тестом в календаре",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF111111).copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SelectedDateStatusCard(selectedDate: LocalDate?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color.White.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (selectedDate == null) {
                    "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u0434\u0430\u0442\u0443 \u0432 \u043a\u0430\u043b\u0435\u043d\u0434\u0430\u0440\u0435"
                } else {
                    "\u041d\u0435\u0442 \u0434\u0430\u043d\u043d\u044b\u0445 \u0437\u0430 \u0432\u044b\u0431\u0440\u0430\u043d\u043d\u0443\u044e \u0434\u0430\u0442\u0443"
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF111111).copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SelectedTestCard(
    test: CalendarTestUi
) {
    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.forLanguageTag("ru"))
    }
    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("ru"))
    }

    val finished = Instant.ofEpochMilli(test.finishedAt).atZone(ZoneId.systemDefault())
    val started = Instant.ofEpochMilli(test.startedAt).atZone(ZoneId.systemDefault())

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color.White.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF111111).copy(alpha = 0.06f),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color(0xFF111111).copy(alpha = 0.8f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Был тест",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF111111)
                    )
                    Text(
                        text = finished.format(dateFormatter),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF111111).copy(alpha = 0.60f)
                    )
                }
            }

            InfoRow(
                icon = Icons.Outlined.Schedule,
                title = "Время",
                value = "${started.format(timeFormatter)} - ${finished.format(timeFormatter)}"
            )

            InfoRow(
                icon = Icons.Outlined.GraphicEq,
                title = "Средний порог усиления",
                value = formatGain(test.avgLowerGain)
            )

            InfoRow(
                icon = Icons.Outlined.Check,
                title = "Проверено частот",
                value = test.thresholds.size.toString()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Результаты по частотам",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF111111)
                )

                test.thresholds.forEach { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF111111).copy(alpha = 0.04f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.frequencyHz} Гц",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF111111)
                            )
                            Text(
                                text = "${formatGain(item.lowerGain)} / ${formatGain(item.upperGain)}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFF111111).copy(alpha = 0.70f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF111111).copy(alpha = 0.04f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF111111).copy(alpha = 0.70f),
                modifier = Modifier.size(22.dp)
            )

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF111111).copy(alpha = 0.55f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF111111)
                )
            }
        }
    }
}

private fun buildMonthWeeks(yearMonth: YearMonth): List<List<Int?>> {
    val first = yearMonth.atDay(1).dayOfWeek
    val daysInMonth = yearMonth.lengthOfMonth()

    val startOffset = when (first) {
        DayOfWeek.MONDAY -> 0
        DayOfWeek.TUESDAY -> 1
        DayOfWeek.WEDNESDAY -> 2
        DayOfWeek.THURSDAY -> 3
        DayOfWeek.FRIDAY -> 4
        DayOfWeek.SATURDAY -> 5
        DayOfWeek.SUNDAY -> 6
    }

    val cells = ArrayList<Int?>(42)
    repeat(startOffset) { cells.add(null) }
    for (d in 1..daysInMonth) cells.add(d)
    while (cells.size % 7 != 0) cells.add(null)

    val weeks = ArrayList<List<Int?>>(6)
    var i = 0
    while (i < cells.size) {
        weeks.add(cells.subList(i, i + 7))
        i += 7
    }
    return weeks
}

fun formatGain(value: Float): String {
    return String.format(Locale.forLanguageTag("ru"), "%.2f", value)
}
