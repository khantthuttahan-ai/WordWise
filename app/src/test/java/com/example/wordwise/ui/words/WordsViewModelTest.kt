package com.example.wordwise.ui.words

import com.example.wordwise.data.repository.OfflineFirstWordRepository
import com.example.wordwise.testutil.FakeDictionaryApi
import com.example.wordwise.testutil.FakeReviewLogDao
import com.example.wordwise.testutil.FakeWordDao
import com.example.wordwise.testutil.MainDispatcherRule
import com.example.wordwise.testutil.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WordsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val api = FakeDictionaryApi()
    private lateinit var viewModel: WordsViewModel

    @Before
    fun setUp() {
        val repository = OfflineFirstWordRepository(FakeWordDao(), FakeReviewLogDao(), api)
        viewModel = WordsViewModel(repository) { 100L }
    }

    @Test
    fun `adding a word clears the input and shows it in the list`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        api.responses["framework"] = listOf(TestData.entry("framework"))

        viewModel.onInputChange("framework")
        viewModel.addWord()

        val state = viewModel.uiState.value
        assertEquals("", state.input)
        assertFalse(state.isSearching)
        assertEquals(listOf("framework"), state.words.map { it.word })
        assertEquals("Added \"framework\" to your deck.", state.message)
    }

    @Test
    fun `unknown word keeps the input so the learner can fix the spelling`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onInputChange("framwork")
        viewModel.addWord()

        val state = viewModel.uiState.value
        assertEquals("framwork", state.input)
        assertTrue(state.message!!.startsWith("Couldn't find"))
        assertTrue(state.words.isEmpty())
    }

    @Test
    fun `being offline shows a friendly message`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        api.isOffline = true

        viewModel.onInputChange("context")
        viewModel.addWord()

        assertEquals(
            "No internet connection. Your saved words still work offline.",
            viewModel.uiState.value.message,
        )
    }

    @Test
    fun `blank input does not call the API`() = runTest {
        viewModel.onInputChange("   ")
        viewModel.addWord()

        assertEquals(0, api.lookUpCount)
    }

    @Test
    fun `very long input is cut short`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onInputChange("a".repeat(100))

        assertEquals(40, viewModel.uiState.value.input.length)
    }
}
