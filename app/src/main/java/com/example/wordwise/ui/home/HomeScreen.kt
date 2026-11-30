package com.example.wordwise.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wordwise.ui.theme.WordWiseTheme

/** Landing screen: today's progress, the streak and shortcuts to the other screens. */
@Composable
fun HomeScreen(
    onStartReview: (extraPractice: Boolean) -> Unit,
    onAddWords: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        uiState = uiState,
        onStartReview = onStartReview,
        onAddWords = onAddWords,
        onAddStarterWords = viewModel::addStarterWords,
    )
}

/** Stateless version of the screen, so it can be previewed and UI tested on its own. */
@Composable
fun HomeContent(
    uiState: HomeUiState,
    onStartReview: (extraPractice: Boolean) -> Unit,
    onAddWords: () -> Unit,
    onAddStarterWords: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "WordWise",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "A few words a day. No pressure.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (uiState.isLoading) {
            CircularProgressIndicator()
        } else {
            StreakCard(streak = uiState.streak)
            TodayCard(reviewedToday = uiState.reviewedToday, dailyGoal = uiState.dailyGoal)

            when {
                uiState.wordCount == 0 -> EmptyDeckCard(
                    isAdding = uiState.isAddingStarterWords,
                    onAddStarterWords = onAddStarterWords,
                    onAddWords = onAddWords,
                )
                uiState.goalReached -> DoneForTodayCard(onExtraPractice = { onStartReview(true) })
                uiState.dueCount == 0 -> NothingDueCard(
                    onExtraPractice = { onStartReview(true) },
                    onAddWords = onAddWords,
                )
                else -> Button(
                    onClick = { onStartReview(false) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Start review (${uiState.cardsInNextSession} cards)")
                }
            }

            uiState.message?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun StreakCard(streak: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (streak == 0) "Start your streak today" else "🔥 $streak-day streak",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Rest days are fine. Skipping one day won't break your streak.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun TodayCard(reviewedToday: Int, dailyGoal: Int) {
    val progress = if (dailyGoal <= 0) 1f else (reviewedToday.toFloat() / dailyGoal).coerceIn(0f, 1f)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Today: $reviewedToday of $dailyGoal cards",
                style = MaterialTheme.typography.titleMedium,
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EmptyDeckCard(isAdding: Boolean, onAddStarterWords: () -> Unit, onAddWords: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = "Your deck is empty", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Start with 10 useful academic words, or add your own.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                onClick = onAddStarterWords,
                enabled = !isAdding,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isAdding) "Adding words…" else "Add starter words")
            }
            OutlinedButton(onClick = onAddWords, modifier = Modifier.fillMaxWidth()) {
                Text("Add my own words")
            }
        }
    }
}

@Composable
private fun DoneForTodayCard(onExtraPractice: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = "Done for today 🎉", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "You've reached your goal. Rest is part of learning, so see you tomorrow.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onExtraPractice, modifier = Modifier.fillMaxWidth()) {
                Text("Extra practice (optional)")
            }
        }
    }
}

@Composable
private fun NothingDueCard(onExtraPractice: () -> Unit, onAddWords: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = "Nothing due right now", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Cards come back when they're due. You can add new words or practise a few extra.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onExtraPractice, modifier = Modifier.fillMaxWidth()) {
                Text("Extra practice (optional)")
            }
            OutlinedButton(onClick = onAddWords, modifier = Modifier.fillMaxWidth()) {
                Text("Add words")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    WordWiseTheme {
        HomeContent(
            uiState = HomeUiState(
                isLoading = false,
                wordCount = 24,
                dueCount = 8,
                reviewedToday = 3,
                dailyGoal = 10,
                streak = 4,
            ),
            onStartReview = {},
            onAddWords = {},
            onAddStarterWords = {},
        )
    }
}
