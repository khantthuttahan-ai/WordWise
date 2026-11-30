package com.example.wordwise.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.wordwise.data.local.WordEntity
import com.example.wordwise.ui.home.HomeContent
import com.example.wordwise.ui.home.HomeUiState
import com.example.wordwise.ui.review.FlashCard
import com.example.wordwise.ui.theme.WordWiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// ===== Flashcard (Review screen) =====

/** GUI tests for the flashcard on the Activity (review) screen. */
@RunWith(AndroidJUnit4::class)
class FlashCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val word = WordEntity(
        id = 1,
        word = "evidence",
        phonetic = "/ˈevɪdəns/",
        partOfSpeech = "noun",
        definition = "Facts that show whether something is true.",
        example = "There is no evidence of that.",
        audioUrl = "https://example.com/evidence.mp3",
        box = 0,
        dueEpochDay = 0,
        addedEpochDay = 0,
    )

    private fun showCard(
        isFlipped: Boolean,
        showAudioButton: Boolean = true,
        onFlip: () -> Unit = {},
        onPlayAudio: (String) -> Unit = {},
    ) {
        composeTestRule.setContent {
            WordWiseTheme {
                FlashCard(
                    word = word,
                    isFlipped = isFlipped,
                    showAudioButton = showAudioButton,
                    onFlip = onFlip,
                    onPlayAudio = onPlayAudio,
                )
            }
        }
    }

    @Test
    fun frontOfCard_showsWordButHidesMeaning() {
        showCard(isFlipped = false)

        composeTestRule.onNodeWithText("evidence").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tap to show the meaning").assertIsDisplayed()
        composeTestRule.onNodeWithText(word.definition).assertDoesNotExist()
    }

    @Test
    fun backOfCard_showsMeaningAndExample() {
        showCard(isFlipped = true)

        composeTestRule.onNodeWithText(word.definition).assertIsDisplayed()
        composeTestRule.onNodeWithText("\"There is no evidence of that.\"").assertIsDisplayed()
    }

    @Test
    fun tappingCard_flipsIt() {
        var flipped = false
        // Audio button hidden so the tap lands on the card itself.
        showCard(isFlipped = false, showAudioButton = false, onFlip = { flipped = true })

        composeTestRule.onNodeWithText("Tap to show the meaning").performClick()

        assertTrue(flipped)
    }

    @Test
    fun playButton_isLabelledForScreenReadersAndSaysTheWord() {
        var spokenWord: String? = null
        showCard(isFlipped = false, onPlayAudio = { spokenWord = it })

        composeTestRule.onNodeWithContentDescription("Play pronunciation")
            .assertIsDisplayed()
            .performClick()

        assertEquals(word.word, spokenWord)
    }

    @Test
    fun playButton_isHiddenWhenSoundIsOff() {
        showCard(isFlipped = false, showAudioButton = false)

        composeTestRule.onNodeWithContentDescription("Play pronunciation").assertDoesNotExist()
    }
}

// ===== Home screen =====

/** GUI tests for the Landing (Home) screen. */
@RunWith(AndroidJUnit4::class)
class HomeContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun showHome(
        state: HomeUiState,
        onStartReview: (Boolean) -> Unit = {},
        onAddStarterWords: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            WordWiseTheme {
                HomeContent(
                    uiState = state,
                    onStartReview = onStartReview,
                    onAddWords = {},
                    onAddStarterWords = onAddStarterWords,
                )
            }
        }
    }

    @Test
    fun emptyDeck_offersStarterWords() {
        var clicked = false
        showHome(HomeUiState(isLoading = false, wordCount = 0), onAddStarterWords = { clicked = true })

        composeTestRule.onNodeWithText("Add starter words").performClick()

        assertTrue(clicked)
    }

    @Test
    fun cardsDue_startButtonShowsSessionSizeAndStartsNormalReview() {
        var extraPractice: Boolean? = null
        showHome(
            HomeUiState(isLoading = false, wordCount = 20, dueCount = 8, reviewedToday = 3, dailyGoal = 10),
            onStartReview = { extraPractice = it },
        )

        // 8 cards are due, but only 7 are left before the daily goal of 10.
        composeTestRule.onNodeWithText("Start review (7 cards)").performClick()

        assertEquals(false, extraPractice)
    }

    @Test
    fun goalReached_showsDoneForTodayInsteadOfStartButton() {
        showHome(HomeUiState(isLoading = false, wordCount = 20, dueCount = 5, reviewedToday = 10, dailyGoal = 10))

        composeTestRule.onNodeWithText("Done for today 🎉").assertIsDisplayed()
        composeTestRule.onNodeWithText("Start review", substring = true).assertDoesNotExist()
    }

    @Test
    fun streak_isShownWithRestDayReassurance() {
        showHome(HomeUiState(isLoading = false, wordCount = 5, dueCount = 2, streak = 4))

        composeTestRule.onNodeWithText("🔥 4-day streak").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rest days are fine", substring = true).assertIsDisplayed()
    }
}
