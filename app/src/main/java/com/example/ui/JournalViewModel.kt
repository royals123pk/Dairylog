package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CuratedPrompts
import com.example.data.DiaryEntry
import com.example.data.JournalDateUtils
import com.example.data.JournalFontScale
import com.example.data.JournalFontStyle
import com.example.data.JournalRepository
import com.example.data.JournalStats
import com.example.data.MoodType
import com.example.data.UserProfile
import com.example.data.WeatherType
import com.example.data.WritingPrompt
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class JournalFilters(
    val query: String = "",
    val selectedMood: MoodType? = null,
    val favoritesOnly: Boolean = false
)

data class CalendarSelection(
    val year: Int,
    val monthZeroBased: Int,
    val selectedIsoDate: String
)

class JournalViewModel(
    private val repository: JournalRepository,
    private val currentUserId: String,
    private val userDisplayName: String
) : ViewModel() {

    private val _filters = MutableStateFlow(JournalFilters())
    val filters: StateFlow<JournalFilters> = _filters.asStateFlow()

    private val _promptIndex = MutableStateFlow(
        Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % CuratedPrompts.list.size
    )
    val activePrompt: StateFlow<WritingPrompt> = _promptIndex
        .map { idx -> CuratedPrompts.list[idx % CuratedPrompts.list.size] }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CuratedPrompts.list.first()
        )

    private val initialCal = Calendar.getInstance()
    private val _calendarSelection = MutableStateFlow(
        CalendarSelection(
            year = initialCal.get(Calendar.YEAR),
            monthZeroBased = initialCal.get(Calendar.MONTH),
            selectedIsoDate = JournalDateUtils.todayIso()
        )
    )
    val calendarSelection: StateFlow<CalendarSelection> = _calendarSelection.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val entriesState: StateFlow<UiState<List<DiaryEntry>>> = repository.observeEntries(currentUserId)
        .map<List<DiaryEntry>, UiState<List<DiaryEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing diary entries", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load journal entries."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val profileState: StateFlow<UserProfile> = repository.observeProfile(currentUserId)
        .map { profile ->
            profile ?: UserProfile(
                userId = currentUserId,
                displayName = userDisplayName.ifBlank { "Journal Writer" },
                journalTitle = "DairyLog",
                dailyGoalWords = 150L
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", firestoreError ?: error)
            emit(
                UserProfile(
                    userId = currentUserId,
                    displayName = userDisplayName.ifBlank { "Journal Writer" },
                    journalTitle = "DairyLog",
                    dailyGoalWords = 150L
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserProfile(
                userId = currentUserId,
                displayName = userDisplayName.ifBlank { "Journal Writer" },
                journalTitle = "DairyLog",
                dailyGoalWords = 150L
            )
        )

    val filteredEntriesState: StateFlow<UiState<List<DiaryEntry>>> =
        combine(entriesState, _filters) { state, filter ->
            when (state) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> state
                is UiState.Success -> {
                    val q = filter.query.trim().lowercase()
                    val filtered = state.data.filter { entry ->
                        val matchesMood = filter.selectedMood == null || entry.moodType() == filter.selectedMood
                        val matchesFav = !filter.favoritesOnly || entry.favorite
                        val matchesQuery = q.isEmpty() ||
                            entry.title.lowercase().contains(q) ||
                            entry.content.lowercase().contains(q) ||
                            entry.gratitude.lowercase().contains(q) ||
                            entry.tags.any { it.lowercase().contains(q) }
                        matchesMood && matchesFav && matchesQuery
                    }
                    UiState.Success(filtered)
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val stats: StateFlow<JournalStats> = entriesState
        .map { state ->
            val entries = (state as? UiState.Success)?.data.orEmpty()
            computeStats(entries)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = JournalStats()
        )

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, userDisplayName)
        }
    }

    fun updateSearchQuery(query: String) {
        _filters.value = _filters.value.copy(query = query)
    }

    fun selectMoodFilter(mood: MoodType?) {
        _filters.value = _filters.value.copy(
            selectedMood = if (_filters.value.selectedMood == mood) null else mood
        )
    }

    fun toggleFavoritesFilter() {
        _filters.value = _filters.value.copy(favoritesOnly = !_filters.value.favoritesOnly)
    }

    fun clearFilters() {
        _filters.value = JournalFilters()
    }

    fun cyclePrompt() {
        _promptIndex.value = (_promptIndex.value + 1) % CuratedPrompts.list.size
    }

    fun selectCalendarDay(isoDate: String) {
        _calendarSelection.value = _calendarSelection.value.copy(selectedIsoDate = isoDate)
    }

    fun shiftCalendarMonth(deltaMonths: Int) {
        val current = _calendarSelection.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, current.year)
            set(Calendar.MONTH, current.monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        val newYear = cal.get(Calendar.YEAR)
        val newMonth = cal.get(Calendar.MONTH)
        val newSelected = JournalDateUtils.isoForDate(newYear, newMonth, 1)
        _calendarSelection.value = CalendarSelection(
            year = newYear,
            monthZeroBased = newMonth,
            selectedIsoDate = newSelected
        )
    }

    fun saveEntry(
        existingEntryId: String?,
        title: String,
        content: String,
        mood: MoodType,
        weather: WeatherType,
        tags: List<String>,
        entryDate: String,
        favorite: Boolean,
        gratitude: String,
        onSaved: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                if (existingEntryId.isNullOrBlank()) {
                    val result = repository.createEntry(
                        userId = currentUserId,
                        title = title,
                        content = content,
                        mood = mood,
                        weather = weather,
                        tags = tags,
                        entryDate = entryDate,
                        favorite = favorite,
                        gratitude = gratitude
                    )
                    result.onSuccess { newId ->
                        onSaved(newId)
                    }.onFailure { err ->
                        onError(err.localizedMessage ?: "Unable to save entry.")
                    }
                } else {
                    val result = repository.updateEntry(
                        userId = currentUserId,
                        entryId = existingEntryId,
                        title = title,
                        content = content,
                        mood = mood,
                        weather = weather,
                        tags = tags,
                        entryDate = entryDate,
                        favorite = favorite,
                        gratitude = gratitude
                    )
                    result.onSuccess {
                        onSaved(existingEntryId)
                    }.onFailure { err ->
                        onError(err.localizedMessage ?: "Unable to update entry.")
                    }
                }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun toggleFavorite(entry: DiaryEntry) {
        if (entry.id.isBlank()) return
        viewModelScope.launch {
            repository.toggleFavorite(
                userId = currentUserId,
                entryId = entry.id,
                favorite = !entry.favorite
            ).onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not update favorite status.")
            }
        }
    }

    fun deleteEntry(entryId: String, onDeleted: () -> Unit) {
        if (entryId.isBlank()) return
        viewModelScope.launch {
            repository.deleteEntry(currentUserId, entryId)
                .onSuccess { onDeleted() }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not delete entry.")
                }
        }
    }

    fun updatePreferences(
        journalTitle: String,
        dailyGoalWords: Long,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val cleanTitle = journalTitle.trim()
            if (cleanTitle.isEmpty() || cleanTitle.length > 60) {
                onResult(false, "Journal title must be between 1 and 60 characters.")
                return@launch
            }
            val result = repository.updateProfile(
                userId = currentUserId,
                displayName = profileState.value.displayName.ifBlank { userDisplayName },
                journalTitle = cleanTitle,
                dailyGoalWords = dailyGoalWords.coerceIn(50L, 5000L)
            )
            result.onSuccess {
                onResult(true, "Preferences saved")
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "Could not update preferences.")
            }
        }
    }

    fun updateAccountProfile(
        displayName: String,
        bio: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val cleanName = displayName.trim()
            if (cleanName.isEmpty() || cleanName.length > 80) {
                onResult(false, "Display name must be between 1 and 80 characters.")
                return@launch
            }
            val cleanBio = bio.trim()
            if (cleanBio.length > 160) {
                onResult(false, "Bio must be 160 characters or fewer.")
                return@launch
            }
            val result = repository.updateAccountProfile(
                userId = currentUserId,
                displayName = cleanName,
                bio = cleanBio
            )
            result.onSuccess {
                onResult(true, "Account profile updated")
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "Could not update account profile.")
            }
        }
    }

    fun updateFontSettings(
        fontStyle: JournalFontStyle,
        fontScale: JournalFontScale
    ) {
        viewModelScope.launch {
            repository.updateFontSettings(
                userId = currentUserId,
                fontStyle = fontStyle,
                fontScale = fontScale
            ).onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not save font settings.")
            }
        }
    }

    fun findEntryById(entryId: String): DiaryEntry? {
        val entries = (entriesState.value as? UiState.Success)?.data.orEmpty()
        return entries.firstOrNull { it.id == entryId }
    }

    private fun computeStats(entries: List<DiaryEntry>): JournalStats {
        if (entries.isEmpty()) return JournalStats()

        val (currentStreak, longestStreak) = JournalDateUtils.computeStreaks(
            entries.map { it.entryDate }
        )
        val moodCounts = entries.groupingBy { it.moodType() }.eachCount()
        val tagCounts = entries
            .flatMap { it.tags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key to it.value }

        val recentGratitudes = entries
            .filter { it.gratitude.isNotBlank() }
            .take(5)
            .map { it.entryDate to it.gratitude }

        return JournalStats(
            totalEntries = entries.size,
            totalWords = entries.sumOf { it.wordCount },
            favoriteCount = entries.count { it.favorite },
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            moodCounts = moodCounts,
            topTags = tagCounts,
            recentGratitudes = recentGratitudes
        )
    }

    private companion object {
        const val TAG = "JournalViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
