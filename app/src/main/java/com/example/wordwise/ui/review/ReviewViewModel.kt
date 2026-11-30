package com.example.wordwise.ui.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.wordwise.data.local.WordEntity
import com.example.wordwise.data.repository.WordRepository
import com.example.wordwise.data.settings.SettingsRepository
import com.example.wordwise.domain.Rating
import com.example.wordwise.domain.TodayProvider
import com.example.wordwise.ui.navigation.ReviewRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReviewUiState(
    val isLoading: Boolean = true,
    val isExtraPractice: Boolean = false,
    val cards: List<WordEntity> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val gotItCount: Int = 0,
    val soundEnabled: Boolean = true,
) {
    val currentCard: WordEntity? get() = cards.getOrNull(currentIndex)
    val isFinished: Boolean get() = !isLoading && currentCard == null
}

@HiltViewModel
class ReviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WordRepository,
    private val settingsRepository: SettingsRepository,
    private val todayProvider: TodayProvider,
) : ViewModel() {

    /** The navigation argument, read in a type-safe way from the route. */
    private val route: ReviewRoute = savedStateHandle.toRoute<ReviewRoute>()

    private val _uiState = MutableStateFlow(ReviewUiState(isExtraPractice = route.extraPractice))
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    init {
        loadSession()
    }

    private fun loadSession() {
        viewModelScope.launch {
            val today = todayProvider.today()
            val settings = settingsRepository.settings.first()
            val cards = if (route.extraPractice) {
                repository.getPracticeWords(EXTRA_PRACTICE_SIZE)
            } else {
                // Only review up to the daily goal, so the session has a clear end.
                val reviewedToday = repository.observeReviewsOn(today).first()
                val remaining = (settings.dailyGoal - reviewedToday).coerceAtLeast(0)
                repository.getDueWords(today, remaining)
            }
            _uiState.update {
                it.copy(isLoading = false, cards = cards, soundEnabled = settings.soundEnabled)
            }
        }
    }

    fun flipCard() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun rateCard(rating: Rating) {
        val card = _uiState.value.currentCard ?: return
        // Move to the next card straight away, then save in the background.
        _uiState.update {
            it.copy(
                currentIndex = it.currentIndex + 1,
                isFlipped = false,
                gotItCount = it.gotItCount + if (rating == Rating.GOT_IT) 1 else 0,
            )
        }
        viewModelScope.launch {
            repository.recordReview(card, rating, todayProvider.today())
        }
    }

    companion object {
        const val EXTRA_PRACTICE_SIZE = 5
    }
}
