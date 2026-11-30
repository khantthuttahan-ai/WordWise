package com.example.wordwise.ui.review

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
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
        onPlayAudio = { url -> PronunciationPlayer.play(context, url, uiState.currentCard?.word) },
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
            val audioUrl = word.audioUrl
            if (showAudioButton && audioUrl != null) {
                IconButton(onClick = { onPlayAudio(audioUrl) }) {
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
 * Plays a word's pronunciation from the dictionary's audio file.
 * If that audio fails or takes too long (some emulators and networks block it),
 * the phone's built-in text-to-speech reads the word aloud instead.
 */
object PronunciationPlayer {

    private const val TAG = "PronunciationPlayer"
    private const val TIMEOUT_MS = 4_000L

    private val handler = Handler(Looper.getMainLooper())

    // Keep references while audio loads, so Android doesn't throw them away early.
    private var player: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var timeout: Runnable? = null

    fun play(context: Context, url: String, word: String?) {
        stop()
        val appContext = context.applicationContext
        Log.d(TAG, "Loading audio: $url")

        val newPlayer = MediaPlayer()
        player = newPlayer

        // If the audio hasn't started after a few seconds, use text-to-speech instead.
        val fallback = Runnable {
            Log.w(TAG, "Audio took too long, using text-to-speech")
            stop()
            if (word != null) speak(appContext, word)
        }
        timeout = fallback
        handler.postDelayed(fallback, TIMEOUT_MS)

        try {
            newPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build(),
            )
            newPlayer.setDataSource(url)
            newPlayer.setOnPreparedListener {
                cancelTimeout()
                Log.d(TAG, "Audio started")
                it.start()
            }
            newPlayer.setOnCompletionListener { stop() }
            newPlayer.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "Playback error $what / $extra, using text-to-speech")
                stop()
                if (word != null) speak(appContext, word)
                true
            }
            newPlayer.prepareAsync()
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't play pronunciation, using text-to-speech", e)
            stop()
            if (word != null) speak(appContext, word)
        }
    }

    /** Backup: read the word aloud with the phone's text-to-speech engine. */
    private fun speak(context: Context, word: String) {
        Log.d(TAG, "Speaking with text-to-speech: $word")
        val ready = tts
        if (ready != null) {
            ready.speak(word, TextToSpeech.QUEUE_FLUSH, null, "word")
            return
        }
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.setLanguage(Locale.US)
                engine?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "word")
            } else {
                Log.w(TAG, "Text-to-speech isn't available on this device (status $status)")
                tts = null
            }
        }
        tts = engine
    }

    private fun cancelTimeout() {
        timeout?.let { handler.removeCallbacks(it) }
        timeout = null
    }

    private fun stop() {
        cancelTimeout()
        player?.release()
        player = null
    }
}
