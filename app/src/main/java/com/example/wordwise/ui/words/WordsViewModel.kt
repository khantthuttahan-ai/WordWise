package com.example.wordwise.ui.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordwise.data.local.WordEntity
import com.example.wordwise.data.repository.AddWordResult
import com.example.wordwise.data.repository.WordRepository
import com.example.wordwise.domain.TodayProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WordsUiState(
    val input: String = "",
    val isSearching: Boolean = false,
    val message: String? = null,
    val words: List<WordEntity> = emptyList(),
)

@HiltViewModel
class WordsViewModel @Inject constructor(
    private val repository: WordRepository,
    private val todayProvider: TodayProvider,
) : ViewModel() {

    /** The parts of the screen the learner is typing into or waiting on. */
    private val formState = MutableStateFlow(WordsUiState())

    val uiState: StateFlow<WordsUiState> =
        combine(formState, repository.observeWords()) { form, words ->
            form.copy(words = words)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WordsUiState(),
        )

    fun onInputChange(text: String) {
        formState.update { it.copy(input = text.take(MAX_WORD_LENGTH), message = null) }
    }

    fun addWord() {
        val word = formState.value.input.trim()
        if (word.isEmpty() || formState.value.isSearching) return

        formState.update { it.copy(isSearching = true, message = null) }
        viewModelScope.launch {
            val result = repository.addWord(word, todayProvider.today())
            formState.update { current ->
                when (result) {
                    is AddWordResult.Added -> current.copy(
                        input = "",
                        isSearching = false,
                        message = "Added \"${result.word}\" to your deck.",
                    )
                    AddWordResult.AlreadyExists -> current.copy(
                        isSearching = false,
                        message = "\"$word\" is already in your deck.",
                    )
                    AddWordResult.NotFound -> current.copy(
                        isSearching = false,
                        message = "Couldn't find \"$word\". Check the spelling and try again.",
                    )
                    AddWordResult.NetworkError -> current.copy(
                        isSearching = false,
                        message = "No internet connection. Your saved words still work offline.",
                    )
                }
            }
        }
    }

    fun deleteWord(word: WordEntity) {
        viewModelScope.launch { repository.deleteWord(word) }
    }

    private companion object {
        const val MAX_WORD_LENGTH = 40
    }
}
