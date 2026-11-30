package com.example.wordwise.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordwise.data.repository.AddWordResult
import com.example.wordwise.data.repository.WordRepository
import com.example.wordwise.data.settings.SettingsRepository
import com.example.wordwise.domain.StarterWords
import com.example.wordwise.domain.StreakCalculator
import com.example.wordwise.domain.TodayProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val wordCount: Int = 0,
    val dueCount: Int = 0,
    val reviewedToday: Int = 0,
    val dailyGoal: Int = 10,
    val streak: Int = 0,
    val isAddingStarterWords: Boolean = false,
    val message: String? = null,
) {
    /** Once the goal is reached the app suggests stopping for the day. */
    val goalReached: Boolean get() = reviewedToday >= dailyGoal

    /** A session never goes past the daily goal, which gives a natural stopping point. */
    val cardsInNextSession: Int get() = minOf(dueCount, (dailyGoal - reviewedToday).coerceAtLeast(0))
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: WordRepository,
    settingsRepository: SettingsRepository,
    todayProvider: TodayProvider,
) : ViewModel() {

    private val today = todayProvider.today()
    private val isAddingStarterWords = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val deckState = combine(
        repository.observeWordCount(),
        repository.observeDueCount(today),
        repository.observeReviewsOn(today),
        repository.observeReviewDays(),
        settingsRepository.settings,
    ) { wordCount, dueCount, reviewedToday, reviewDays, settings ->
        HomeUiState(
            isLoading = false,
            wordCount = wordCount,
            dueCount = dueCount,
            reviewedToday = reviewedToday,
            dailyGoal = settings.dailyGoal,
            streak = StreakCalculator.currentStreak(reviewDays, today),
        )
    }

    val uiState: StateFlow<HomeUiState> =
        combine(deckState, isAddingStarterWords, message) { state, adding, text ->
            state.copy(isAddingStarterWords = adding, message = text)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(),
        )

    /** Looks up the starter words in the dictionary API and saves them to the deck. */
    fun addStarterWords() {
        if (isAddingStarterWords.value) return
        viewModelScope.launch {
            isAddingStarterWords.value = true
            message.value = null
            var added = 0
            var offline = false
            for (word in StarterWords.ACADEMIC) {
                when (repository.addWord(word, today)) {
                    is AddWordResult.Added -> added++
                    AddWordResult.NetworkError -> {
                        offline = true
                        break
                    }
                    else -> Unit
                }
            }
            isAddingStarterWords.value = false
            message.value = if (offline && added == 0) {
                "Couldn't reach the dictionary. Check your internet connection and try again."
            } else {
                "Added $added words to your deck."
            }
        }
    }
}
