package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DiaryEntry
import com.example.data.JournalDateUtils
import com.example.ui.CalendarSelection
import com.example.ui.UiState
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MoodDotIndicator
import java.util.Calendar

private val WEEKDAY_HEADERS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

@Composable
fun CalendarScreen(
    entriesState: UiState<List<DiaryEntry>>,
    selection: CalendarSelection,
    onShiftMonth: (Int) -> Unit,
    onSelectDay: (String) -> Unit,
    onWriteForDate: (String) -> Unit,
    onEntryClick: (DiaryEntry) -> Unit,
    onToggleFavorite: (DiaryEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val allEntries = (entriesState as? UiState.Success)?.data.orEmpty()
    val entriesByDate = remember(allEntries) { allEntries.groupBy { it.entryDate } }
    val selectedEntries = entriesByDate[selection.selectedIsoDate].orEmpty()

    val monthPrefix = remember(selection.year, selection.monthZeroBased) {
        String.format("%04d-%02d-", selection.year, selection.monthZeroBased + 1)
    }
    val monthEntryCount = remember(allEntries, monthPrefix) {
        allEntries.count { it.entryDate.startsWith(monthPrefix) }
    }

    val calendarCells = remember(selection.year, selection.monthZeroBased) {
        buildMonthCells(selection.year, selection.monthZeroBased)
    }
    val todayIso = remember { JournalDateUtils.todayIso() }

    LiquidGlassBackdrop(modifier = modifier, animated = false) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "title") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.calendar_title),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.calendar_month_summary, monthEntryCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item(key = "calendar_card") {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 28.dp,
                        prominence = 1f
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { onShiftMonth(-1) },
                                    modifier = Modifier.testTag("calendar_prev_month_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.calendar_prev_month_cd)
                                    )
                                }

                                Text(
                                    text = JournalDateUtils.formatMonthYear(
                                        selection.year,
                                        selection.monthZeroBased
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                IconButton(
                                    onClick = { onShiftMonth(1) },
                                    modifier = Modifier.testTag("calendar_next_month_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.calendar_next_month_cd)
                                    )
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                WEEKDAY_HEADERS.forEach { dayName ->
                                    Text(
                                        text = dayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            calendarCells.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    week.forEach { dayNumber ->
                                        if (dayNumber == null) {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                            )
                                        } else {
                                            val iso = JournalDateUtils.isoForDate(
                                                selection.year,
                                                selection.monthZeroBased,
                                                dayNumber
                                            )
                                            val dayEntries = entriesByDate[iso].orEmpty()
                                            val primaryMood = dayEntries.firstOrNull()?.moodType()
                                            val isSelected = iso == selection.selectedIsoDate
                                            val isToday = iso == todayIso

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> MaterialTheme.colorScheme.primary
                                                            primaryMood != null -> primaryMood.accentColor.copy(alpha = 0.16f)
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .then(
                                                        if (isToday && !isSelected) {
                                                            Modifier.border(
                                                                1.5.dp,
                                                                MaterialTheme.colorScheme.primary,
                                                                RoundedCornerShape(14.dp)
                                                            )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .clickable { onSelectDay(iso) }
                                                    .testTag("calendar_day_$iso"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = dayNumber.toString(),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                    if (primaryMood != null) {
                                                        Spacer(modifier = Modifier.height(3.dp))
                                                        if (isSelected) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(6.dp)
                                                                    .clip(CircleShape)
                                                                    .background(MaterialTheme.colorScheme.onPrimary)
                                                            )
                                                        } else {
                                                            MoodDotIndicator(mood = primaryMood, size = 6.dp)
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

                item(key = "selected_day_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.calendar_entries_on_day,
                                JournalDateUtils.formatShortDate(selection.selectedIsoDate)
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { onWriteForDate(selection.selectedIsoDate) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("calendar_write_for_day_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.calendar_write_for_day),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.fab_new_entry),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                if (selectedEntries.isEmpty()) {
                    item(key = "no_entries_for_day") {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 24.dp,
                            prominence = 0.88f
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.calendar_no_entries_day),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(selectedEntries, key = { it.id.ifBlank { "${it.entryDate}_${it.title}" } }) { entry ->
                        DiaryEntryCard(
                            entry = entry,
                            onClick = { onEntryClick(entry) },
                            onToggleFavorite = { onToggleFavorite(entry) }
                        )
                    }
                }
            }
        }
    }
}

private fun buildMonthCells(year: Int, monthZeroBased: Int): List<Int?> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = mutableListOf<Int?>()
    repeat(firstDayOfWeek) { cells.add(null) }
    for (day in 1..daysInMonth) {
        cells.add(day)
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells
}
