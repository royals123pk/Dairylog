package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.MoodCalmColor
import com.example.ui.theme.MoodCalmSoft
import com.example.ui.theme.MoodRadiantColor
import com.example.ui.theme.MoodRadiantSoft
import com.example.ui.theme.MoodReflectiveColor
import com.example.ui.theme.MoodReflectiveSoft
import com.example.ui.theme.MoodStressedColor
import com.example.ui.theme.MoodStressedSoft
import com.example.ui.theme.MoodTiredColor
import com.example.ui.theme.MoodTiredSoft
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MoodType(
    val label: String,
    val accentColor: Color,
    val softContainerColor: Color,
    val tagline: String
) {
    RADIANT("Radiant", MoodRadiantColor, MoodRadiantSoft, "Bright & energized"),
    CALM("Calm", MoodCalmColor, MoodCalmSoft, "Grounded & peaceful"),
    REFLECTIVE("Reflective", MoodReflectiveColor, MoodReflectiveSoft, "Thoughtful & inward"),
    TIRED("Tired", MoodTiredColor, MoodTiredSoft, "Low energy & resting"),
    STRESSED("Stressed", MoodStressedColor, MoodStressedSoft, "Overwhelmed or tense");

    companion object {
        fun fromKey(raw: String?): MoodType =
            entries.firstOrNull { it.name == raw } ?: CALM
    }
}

enum class WeatherType(val label: String) {
    SUNNY("Sunny"),
    CLOUDY("Cloudy"),
    RAINY("Rainy"),
    BREEZY("Breezy"),
    STARRY("Starry");

    companion object {
        fun fromKey(raw: String?): WeatherType =
            entries.firstOrNull { it.name == raw } ?: SUNNY
    }
}

enum class JournalFontStyle(
    val label: String,
    val subtitle: String
) {
    EDITORIAL("Editorial", "Fraunces & Sans"),
    MODERN("Modern", "Plus Jakarta Sans"),
    CLASSIC("Classic", "Literary Lora"),
    TYPEWRITER("Typewriter", "JetBrains Mono");

    companion object {
        fun fromKey(raw: String?): JournalFontStyle =
            entries.firstOrNull { it.name == raw } ?: EDITORIAL
    }
}

enum class JournalFontScale(
    val label: String,
    val multiplier: Float
) {
    SMALL("Compact", 0.92f),
    MEDIUM("Standard", 1.0f),
    LARGE("Large", 1.12f);

    companion object {
        fun fromKey(raw: String?): JournalFontScale =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val journalTitle: String = "DairyLog",
    val dailyGoalWords: Long = 150L,
    val fontStyle: String = JournalFontStyle.EDITORIAL.name,
    val fontScale: String = JournalFontScale.MEDIUM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun fontStyleType(): JournalFontStyle = JournalFontStyle.fromKey(fontStyle)
    fun fontScaleType(): JournalFontScale = JournalFontScale.fromKey(fontScale)
}

@Keep
@IgnoreExtraProperties
data class DiaryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val mood: String = MoodType.CALM.name,
    val weather: String = WeatherType.SUNNY.name,
    val tags: List<String> = emptyList(),
    val entryDate: String = JournalDateUtils.todayIso(),
    val favorite: Boolean = false,
    val gratitude: String = "",
    val wordCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun moodType(): MoodType = MoodType.fromKey(mood)
    fun weatherType(): WeatherType = WeatherType.fromKey(weather)
}

data class JournalStats(
    val totalEntries: Int = 0,
    val totalWords: Long = 0L,
    val favoriteCount: Int = 0,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val moodCounts: Map<MoodType, Int> = emptyMap(),
    val topTags: List<Pair<String, Int>> = emptyList(),
    val recentGratitudes: List<Pair<String, String>> = emptyList()
)

data class WritingPrompt(
    val id: Int,
    val title: String,
    val promptText: String,
    val suggestedTag: String
)

object CuratedPrompts {
    val list: List<WritingPrompt> = listOf(
        WritingPrompt(
            id = 0,
            title = "A quiet moment worth keeping",
            promptText = "What small, ordinary moment today made you pause and appreciate being right where you were?",
            suggestedTag = "Mindfulness"
        ),
        WritingPrompt(
            id = 1,
            title = "Energy check-in",
            promptText = "What gave you energy today, and what quietly drained it? How can tomorrow feel a little lighter?",
            suggestedTag = "Balance"
        ),
        WritingPrompt(
            id = 2,
            title = "A conversation that lingered",
            promptText = "Recall a conversation, message, or kindness from someone recently that stayed with you.",
            suggestedTag = "Connection"
        ),
        WritingPrompt(
            id = 3,
            title = "Progress over perfection",
            promptText = "What is one thing you handled better today than you might have a few months ago?",
            suggestedTag = "Growth"
        ),
        WritingPrompt(
            id = 4,
            title = "Sensory snapshot",
            promptText = "Describe the light, sounds, or weather around you today as if capturing a postcard for your future self.",
            suggestedTag = "Everyday"
        ),
        WritingPrompt(
            id = 5,
            title = "Letting something go",
            promptText = "What worry or unfinished thought can you set down on this page so you do not have to carry it tonight?",
            suggestedTag = "Clarity"
        )
    )

    val quickTags: List<String> = listOf(
        "Gratitude",
        "Morning",
        "Evening",
        "Work",
        "Family",
        "Friends",
        "Health",
        "Nature",
        "Travel",
        "Ideas"
    )
}

object JournalDateUtils {
    private const val ISO_PATTERN = "yyyy-MM-dd"

    fun todayIso(): String = formatIso(Calendar.getInstance())

    fun formatIso(calendar: Calendar): String {
        val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US)
        return sdf.format(calendar.time)
    }

    fun formatIsoFromUtcMillis(utcMillis: Long): String {
        val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(utcMillis))
    }

    fun parseIsoToCalendar(iso: String): Calendar {
        val cal = Calendar.getInstance()
        return try {
            val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US)
            sdf.isLenient = false
            val parsed = sdf.parse(iso)
            if (parsed != null) {
                cal.time = parsed
            }
            cal
        } catch (_: Exception) {
            cal
        }
    }

    fun parseIsoToUtcMillis(iso: String): Long {
        return try {
            val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            sdf.parse(iso)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun formatFullDate(iso: String): String {
        val cal = parseIsoToCalendar(iso)
        val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
        return sdf.format(cal.time)
    }

    fun formatShortDate(iso: String): String {
        val cal = parseIsoToCalendar(iso)
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return sdf.format(cal.time)
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return sdf.format(cal.time)
    }

    fun formatMonthHeaderFromIso(iso: String): String {
        val cal = parseIsoToCalendar(iso)
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return sdf.format(cal.time)
    }

    fun dayOfMonth(iso: String): String {
        val cal = parseIsoToCalendar(iso)
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun shortWeekday(iso: String): String {
        val cal = parseIsoToCalendar(iso)
        val sdf = SimpleDateFormat("EEE", Locale.getDefault())
        return sdf.format(cal.time).uppercase(Locale.getDefault())
    }

    fun isoForDate(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        return formatIso(cal)
    }

    fun countWords(text: String): Long {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0L
        return trimmed.split(Regex("\\s+")).size.toLong()
    }

    fun computeStreaks(entryDates: Collection<String>): Pair<Int, Int> {
        val uniqueDays = entryDates
            .mapNotNull { iso ->
                try {
                    val cal = parseIsoToCalendar(iso).apply {
                        set(Calendar.HOUR_OF_DAY, 12)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    cal.timeInMillis / 86_400_000L
                } catch (_: Exception) {
                    null
                }
            }
            .distinct()
            .sorted()

        if (uniqueDays.isEmpty()) return 0 to 0

        var longest = 1
        var run = 1
        for (i in 1 until uniqueDays.size) {
            if (uniqueDays[i] == uniqueDays[i - 1] + 1L) {
                run += 1
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }

        val todayDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis / 86_400_000L

        val daySet = uniqueDays.toHashSet()
        var current = 0
        var cursor = when {
            daySet.contains(todayDay) -> todayDay
            daySet.contains(todayDay - 1L) -> todayDay - 1L
            else -> return 0 to longest
        }
        while (daySet.contains(cursor)) {
            current += 1
            cursor -= 1L
        }

        return current to maxOf(longest, current)
    }
}
