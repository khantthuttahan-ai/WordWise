package com.example.wordwise.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordwise.data.repository.WordRepository
import com.example.wordwise.domain.DayBar
import com.example.wordwise.domain.HardWord
import com.example.wordwise.domain.StatsCalculator
import com.example.wordwise.domain.StreakCalculator
import com.example.wordwise.domain.TodayProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class StatsUiState(
    val wordCount: Int = 0,
    val learnedCount: Int = 0,
    val totalReviews: Int = 0,
    val accuracyPercent: Int? = null,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastSevenDays: List<DayBar> = emptyList(),
    val hardestWords: List<HardWord> = emptyList(),
)

/** Small holder so we can combine more than five flows. */
private data class Counts(val words: Int, val learned: Int, val total: Int, val correct: Int)

@HiltViewModel
class StatsViewModel @Inject constructor(
    repository: WordRepository,
    todayProvider: TodayProvider,
) : ViewModel() {

    private val today = todayProvider.today()

    private val counts = combine(
        repository.observeWordCount(),
        repository.observeLearnedCount(),
        repository.observeTotalReviews(),
        repository.observeCorrectReviews(),
    ) { words, learned, total, correct ->
        Counts(words, learned, total, correct)
    }

    val uiState: StateFlow<StatsUiState> = combine(
        counts,
        repository.observeReviewDays(),
        repository.observeDailyStats(fromDay = today - 6),
        repository.observeHardestWords(limit = 5),
    ) { totals, reviewDays, dailyStats, hardestWords ->
        StatsUiState(
            wordCount = totals.words,
            learnedCount = totals.learned,
            totalReviews = totals.total,
            accuracyPercent = StatsCalculator.accuracyPercent(totals.correct, totals.total),
            currentStreak = StreakCalculator.currentStreak(reviewDays, today),
            longestStreak = StreakCalculator.longestStreak(reviewDays),
            lastSevenDays = StatsCalculator.lastDays(dailyStats, today, days = 7),
            hardestWords = hardestWords,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState(),
    )
}
