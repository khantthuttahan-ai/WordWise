package com.example.wordwise.ui.review

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wordwise.data.local.WordEntity
import com.example.wordwise.domain.Rating
import java.util.Locale

/** Activity screen: flip each flashcard, then rate how well you remembered it. */
@Composable
fun ReviewScreen(
    onClose: () -> Unit,
    viewModel: ReviewViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    ReviewContent(
        uiState = uiState,
        onFlip = viewModel::flipCard,
        onRate = viewModel::rateCard,
        onPlayAudio = { word -> PronunciationPlayer.speak(context, word) },
        onClose = onClose,
    )
}

@Composable
fun ReviewContent(
    uiState: ReviewUiState,
    onFlip: () -> Unit,
    onRate: (Rating) -> Unit,
    onPlayAudio: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to home",
                )
            }
            Text(
                text = if (uiState.isExtraPractice) "Extra practice" else "Review",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            if (!uiState.isLoading && !uiState.isFinished) {
                Text(
                    text = "${uiState.currentIndex + 1} / ${uiState.cards.size}",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        val card = uiState.currentCard
        if (uiState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else if (card == null) {
            SessionSummary(
                reviewed = uiState.cards.size,
                gotIt = uiState.gotItCount,
                onClose = onClose,
            )
        } else {
            FlashCard(
                word = card,
                isFlipped = uiState.isFlipped,
                showAudioButton = uiState.soundEnabled,
                onFlip = onFlip,
                onPlayAudio = onPlayAudio,
            )
            if (uiState.isFlipped) {
                RatingButtons(onRate = onRate)
            } else {
                Text(
                    text = "Try to remember the meaning, then tap the card to check.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One flashcard. The front shows the word; the back adds the meaning and an example. */
@Composable
fun FlashCard(
    word: WordEntity,
    isFlipped: Boolean,
    showAudioButton: Boolean,
    onFlip: () -> Unit,
    onPlayAudio: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp)
            .clickable(
                onClickLabel = if (isFlipped) "Hide meaning" else "Show meaning",
                onClick = onFlip,
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = word.word,
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
            )
            word.phonetic?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showAudioButton) {
                IconButton(onClick = { onPlayAudio(word.word) }) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play pronunciation",
                    )
                }
            }
            if (isFlipped) {
                Text(
                    text = word.partOfSpeech,
                    style = MaterialTheme.typography.labelLarge,
                    fontStyle = FontStyle.Italic,
                )
                Text(
                    text = word.definition,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                word.example?.let {
                    Text(
                        text = "\"$it\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Text(
                    text = "Tap to show the meaning",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun RatingButtons(onRate: (Rating) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(onClick = { onRate(Rating.FORGOT) }, modifier = Modifier.weight(1f)) {
            Text("Forgot")
        }
        OutlinedButton(onClick = { onRate(Rating.ALMOST) }, modifier = Modifier.weight(1f)) {
            Text("Almost")
        }
        Button(onClick = { onRate(Rating.GOT_IT) }, modifier = Modifier.weight(1f)) {
            Text("Got it")
        }
    }
}

@Composable
private fun SessionSummary(reviewed: Int, gotIt: Int, onClose: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (reviewed == 0) {
            Text(text = "Nothing to review right now", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Cards come back when they're due. Enjoy the break!",
                textAlign = TextAlign.Center,
            )
        } else {
            Text(text = "Session complete 🎉", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "You reviewed $reviewed ${if (reviewed == 1) "card" else "cards"} and knew $gotIt.",
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Rest is part of learning. See you next time.",
                textAlign = TextAlign.Center,
            )
        }
        Button(onClick = onClose) {
            Text("Back to home")
        }
    }
}

// ===== Pronunciation audio =====

/**
 * Says a word out loud with the phone's built-in text-to-speech.
 * It works offline and for every word, so the learner never depends on
 * an audio file from the internet being available.
 */
object PronunciationPlayer {

    private const val TAG = "PronunciationPlayer"

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingWord: String? = null

    fun speak(context: Context, word: String) {
        val engine = tts
        if (engine != null && isReady) {
            say(engine, word)
            return
        }
        // Not ready yet: remember the word and say it as soon as the engine starts.
        pendingWord = word
        if (engine != null) return

        Log.d(TAG, "Starting text-to-speech")
        var created: TextToSpeech? = null
        created = TextToSpeech(context.applicationContext) { status ->
            val ready = created
            if (status == TextToSpeech.SUCCESS && ready != null) {
                val language = ready.setLanguage(Locale.US)
                Log.d(TAG, "Text-to-speech ready (language result $language, 0 or more means OK)")
                ready.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        Log.d(TAG, "Speaking started")
                    }

                    override fun onDone(utteranceId: String?) {
                        Log.d(TAG, "Speaking finished")
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        Log.w(TAG, "Speaking failed")
                    }
                })
                isReady = true
                pendingWord?.let { say(ready, it) }
                pendingWord = null
            } else {
                Log.w(TAG, "Text-to-speech isn't available on this device (status $status)")
                tts = null
            }
        }
        tts = created
    }

    private fun say(engine: TextToSpeech, word: String) {
        // A little slower than normal (1.0), so learners can hear each sound clearly.
        engine.setSpeechRate(0.15f)
        val result = engine.speak(word, TextToSpeech.QUEUE_FLUSH, null, "word")
        Log.d(TAG, "Asked to say \"$word\" (result $result, 0 means OK)")
    }
}
