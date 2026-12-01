package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DiaryEntry
import com.example.data.JournalDateUtils
import com.example.data.JournalStats
import com.example.data.MoodType
import com.example.data.UserProfile
import com.example.data.WritingPrompt
import com.example.ui.JournalFilters
import com.example.ui.UiState
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MoodPillBadge
import com.example.ui.components.StationeryHeroEmblem
import com.example.ui.components.icon
import java.util.Calendar

@Composable
fun JournalScreen(
    entriesState: UiState<List<DiaryEntry>>,
    allEntries: List<DiaryEntry>,
    profile: UserProfile,
    stats: JournalStats,
    filters: JournalFilters,
    activePrompt: WritingPrompt,
    onSearchChange: (String) -> Unit,
    onMoodSelect: (MoodType?) -> Unit,
    onToggleFavoritesFilter: () -> Unit,
    onClearFilters: () -> Unit,
    onCyclePrompt: () -> Unit,
    onWriteFromPrompt: (WritingPrompt) -> Unit,
    onQuickMoodEntry: (MoodType) -> Unit,
    onCreateNewEntry: () -> Unit,
    onEntryClick: (DiaryEntry) -> Unit,
    onToggleFavorite: (DiaryEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.greeting_morning
            in 12..17 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
    }
    val hasActiveFilters = filters.query.isNotBlank() ||
        filters.selectedMood != null ||
        filters.favoritesOnly

    val todayIso = remember { JournalDateUtils.todayIso() }
    val todayWords = remember(allEntries, todayIso) {
        allEntries.filter { it.entryDate == todayIso }.sumOf { it.wordCount }
    }
    val monthPrefix = remember(todayIso) { todayIso.take(8) }
    val thisMonthCount = remember(allEntries, monthPrefix) {
        allEntries.count { it.entryDate.startsWith(monthPrefix) }
    }

    LiquidGlassBackdrop(modifier = modifier, animated = true) {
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
                item(key = "header") {
                    DashboardGlassHeader(
                        greeting = stringResource(greetingRes),
                        journalTitle = profile.journalTitle.ifBlank {
                            stringResource(R.string.default_journal_title)
                        },
                        streakDays = stats.currentStreakDays,
                        totalEntries = stats.totalEntries
                    )
                }

                // Liquid Glass Hero Bento Dashboard
                item(key = "dashboard_bento") {
                    LiquidGlassDashboardBento(
                        todayWords = todayWords,
                        dailyGoalWords = profile.dailyGoalWords.coerceAtLeast(50L),
                        thisMonthEntries = thisMonthCount,
                        totalWords = stats.totalWords,
                        onQuickMoodClick = onQuickMoodEntry
                    )
                }

                item(key = "daily_prompt") {
                    DailyPromptGlassCard(
                        prompt = activePrompt,
                        onCyclePrompt = onCyclePrompt,
                        onWriteClick = { onWriteFromPrompt(activePrompt) }
                    )
                }

                item(key = "search_and_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            prominence = 0.92f
                        ) {
                            OutlinedTextField(
                                value = filters.query,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.search_entries_placeholder),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = stringResource(R.string.search_entries_placeholder)
                                    )
                                },
                                trailingIcon = {
                                    if (filters.query.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onSearchChange("") },
                                            modifier = Modifier.testTag("clear_search_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.clear_search_cd)
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(20.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("journal_search_input")
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item(key = "all") {
                                FilterChip(
                                    selected = filters.selectedMood == null && !filters.favoritesOnly,
                                    onClick = onClearFilters,
                                    label = { Text(stringResource(R.string.filter_all_moods)) },
                                    modifier = Modifier.testTag("filter_chip_all")
                                )
                            }
                            item(key = "favorites") {
                                FilterChip(
                                    selected = filters.favoritesOnly,
                                    onClick = onToggleFavoritesFilter,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (filters.favoritesOnly) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = stringResource(R.string.filter_favorites),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.filter_favorites)) },
                                    modifier = Modifier.testTag("filter_chip_favorites")
                                )
                            }
                            items(MoodType.entries, key = { it.name }) { mood ->
                                val selected = filters.selectedMood == mood
                                FilterChip(
                                    selected = selected,
                                    onClick = { onMoodSelect(mood) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = mood.icon(),
                                            contentDescription = mood.label,
                                            tint = if (selected) mood.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(mood.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = mood.accentColor.copy(alpha = 0.18f),
                                        selectedLabelColor = mood.accentColor
                                    ),
                                    modifier = Modifier.testTag("filter_chip_${mood.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                when (entriesState) {
                    is UiState.Loading -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "error") {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                tintColor = MaterialTheme.colorScheme.error
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = entriesState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    is UiState.Success -> {
                        val entries = entriesState.data
                        if (entries.isEmpty()) {
                            item(key = "empty") {
                                EmptyJournalGlassState(
                                    isFiltered = hasActiveFilters,
                                    onPrimaryAction = if (hasActiveFilters) onClearFilters else onCreateNewEntry
                                )
                            }
                        } else {
                            val grouped = entries.groupBy {
                                JournalDateUtils.formatMonthHeaderFromIso(it.entryDate)
                            }
                            grouped.forEach { (monthHeader, monthEntries) ->
                                item(key = "month_$monthHeader") {
                                    Text(
                                        text = monthHeader,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                    )
                                }
                                items(
                                    monthEntries,
                                    key = { it.id.ifBlank { "${it.entryDate}_${it.title}" } }
                                ) { entry ->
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
        }
    }
}

@Composable
private fun DashboardGlassHeader(
    greeting: String,
    journalTitle: String,
    streakDays: Int,
    totalEntries: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = journalTitle,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = JournalDateUtils.formatFullDate(JournalDateUtils.todayIso()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        LiquidGlassCard(
            cornerRadius = 20.dp,
            tintColor = MaterialTheme.colorScheme.tertiary,
            prominence = 1f
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (streakDays > 0) Icons.Rounded.LocalFireDepartment else Icons.Outlined.Book,
                    contentDescription = stringResource(R.string.streak_days_label, streakDays),
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (streakDays > 0) {
                        stringResource(R.string.streak_days_label, streakDays)
                    } else {
                        "$totalEntries"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassDashboardBento(
    todayWords: Long,
    dailyGoalWords: Long,
    thisMonthEntries: Int,
    totalWords: Long,
    onQuickMoodClick: (MoodType) -> Unit
) {
    val progress = (todayWords.toFloat() / dailyGoalWords.toFloat()).coerceIn(0f, 1f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Primary Glass Hero Card: Today's Writing Goal + Quick Mood Check-In
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp,
            tintColor = MaterialTheme.colorScheme.primary,
            prominence = 1.05f
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_today_goal),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.editor_goal_progress, todayWords, dailyGoalWords),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Box(
                        modifier = Modifier.size(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(64.dp)) {
                            val strokeWidth = 7.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth)
                            )
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = (progress * 360f).coerceAtLeast(if (todayWords > 0) 8f else 0f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_quick_mood),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MoodType.entries.forEach { mood ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onQuickMoodClick(mood) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("dashboard_quick_mood_${mood.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(mood.accentColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = mood.icon(),
                                        contentDescription = mood.label,
                                        tint = mood.accentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = mood.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Secondary Bento KPI Glass Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassMetricTile(
                icon = Icons.Outlined.Book,
                value = thisMonthEntries.toString(),
                label = stringResource(R.string.dashboard_this_month),
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            GlassMetricTile(
                icon = Icons.Outlined.EditNote,
                value = totalWords.toString(),
                label = stringResource(R.string.stat_total_words),
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GlassMetricTile(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        tintColor = tint,
        prominence = 0.94f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DailyPromptGlassCard(
    prompt: WritingPrompt,
    onCyclePrompt: () -> Unit,
    onWriteClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        tintColor = MaterialTheme.colorScheme.secondary,
        prominence = 0.96f
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = stringResource(R.string.daily_prompt_label),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.daily_prompt_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onCyclePrompt,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("cycle_prompt_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.daily_prompt_next_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = prompt.promptText,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "#${prompt.suggestedTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                TextButton(
                    onClick = onWriteClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("write_from_prompt_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.daily_prompt_action),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.daily_prompt_action),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun DiaryEntryCard(
    entry: DiaryEntry,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mood = entry.moodType()
    val weather = entry.weatherType()

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("diary_entry_card_${entry.id}"),
        cornerRadius = 24.dp,
        tintColor = mood.accentColor,
        prominence = 0.96f,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .width(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(mood.accentColor.copy(alpha = 0.16f))
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = JournalDateUtils.shortWeekday(entry.entryDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = mood.accentColor
                )
                Text(
                    text = JournalDateUtils.dayOfMonth(entry.entryDate),
                    style = MaterialTheme.typography.headlineSmall,
                    color = mood.accentColor
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MoodPillBadge(mood = mood, compact = true)
                        Icon(
                            imageVector = weather.icon(),
                            contentDescription = weather.label,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("favorite_toggle_${entry.id}")
                    ) {
                        Icon(
                            imageVector = if (entry.favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.toggle_favorite_cd),
                            tint = if (entry.favorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (entry.gratitude.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = stringResource(R.string.detail_gratitude_heading),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = entry.gratitude,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        entry.tags.take(3).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.words_count_label, entry.wordCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyJournalGlassState(
    isFiltered: Boolean,
    onPrimaryAction: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        cornerRadius = 28.dp,
        prominence = 1f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isFiltered) {
                StationeryHeroEmblem(size = 92.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.empty_filter_title),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = stringResource(
                    if (isFiltered) R.string.empty_filter_title else R.string.empty_journal_title
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(
                    if (isFiltered) R.string.empty_filter_body else R.string.empty_journal_body
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onPrimaryAction,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("empty_state_primary_button")
            ) {
                Text(
                    text = stringResource(
                        if (isFiltered) R.string.filter_all_moods else R.string.fab_new_entry
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
