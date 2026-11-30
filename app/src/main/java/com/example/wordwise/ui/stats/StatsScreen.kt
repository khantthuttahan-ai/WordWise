package com.example.wordwise.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wordwise.domain.DayBar

/** User statistics screen: progress, accuracy, streaks and the words to focus on. */
@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatsContent(uiState = uiState)
}

@Composable
fun StatsContent(uiState: StatsUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Your progress",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatTile(label = "Words", value = "${uiState.wordCount}", modifier = Modifier.weight(1f))
            StatTile(label = "Learned", value = "${uiState.learnedCount}", modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatTile(
                label = "Accuracy",
                value = uiState.accuracyPercent?.let { "$it%" } ?: "–",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Current streak",
                value = dayCount(uiState.currentStreak),
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = "Best streak: ${dayCount(uiState.longestStreak)}  ·  Total reviews: ${uiState.totalReviews}",
            style = MaterialTheme.typography.bodyMedium,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Last 7 days", style = MaterialTheme.typography.titleMedium)
                WeeklyBarChart(days = uiState.lastSevenDays)
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "Words to focus on", style = MaterialTheme.typography.titleMedium)
                if (uiState.hardestWords.isEmpty()) {
                    Text(text = "No tricky words yet. Nice!", style = MaterialTheme.typography.bodyMedium)
                } else {
                    uiState.hardestWords.forEach { hardWord ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(text = hardWord.word, modifier = Modifier.weight(1f))
                            Text(text = "forgot ${hardWord.misses}×")
                        }
                    }
                }
            }
        }

        Text(
            text = "These stats measure learning, not time spent in the app. They are stored only on this phone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = value, style = MaterialTheme.typography.headlineSmall)
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** A simple bar chart drawn with Compose boxes. Each bar has a spoken description for TalkBack. */
@Composable
private fun WeeklyBarChart(days: List<DayBar>, modifier: Modifier = Modifier) {
    val maxTotal = (days.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .padding(top = 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEach { day ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics(mergeDescendants = true) {
                        contentDescription = "${day.label}: ${day.total} reviews, ${day.correct} correct"
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(text = "${day.total}", style = MaterialTheme.typography.labelSmall)
                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .fillMaxWidth()
                        .height((100 * day.total / maxTotal).dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        ),
                )
                Text(text = day.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Says "1 day" instead of "1 days". */
private fun dayCount(n: Int): String = if (n == 1) "1 day" else "$n days"