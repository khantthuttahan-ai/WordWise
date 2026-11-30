package com.example.wordwise.ui.words

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wordwise.data.local.WordEntity
import com.example.wordwise.domain.SpacedRepetition

/** Lets the learner add words (looked up online) and see or delete the words in their deck. */
@Composable
fun WordsScreen(viewModel: WordsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WordsContent(
        uiState = uiState,
        onInputChange = viewModel::onInputChange,
        onAddWord = viewModel::addWord,
        onDeleteWord = viewModel::deleteWord,
    )
}

@Composable
fun WordsContent(
    uiState: WordsUiState,
    onInputChange: (String) -> Unit,
    onAddWord: () -> Unit,
    onDeleteWord: (WordEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "My words",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = uiState.input,
                onValueChange = onInputChange,
                label = { Text("Add a word") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAddWord() }),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onAddWord,
                enabled = uiState.input.isNotBlank() && !uiState.isSearching,
            ) {
                Text(if (uiState.isSearching) "Adding…" else "Add")
            }
        }

        uiState.message?.let {
            Text(text = it, style = MaterialTheme.typography.bodyMedium)
        }

        if (uiState.words.isEmpty()) {
            Text(
                text = "No words yet. Add one above, or use the starter words on the Home screen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = "${uiState.words.size} words in your deck",
                style = MaterialTheme.typography.labelLarge,
            )
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(uiState.words, key = { it.id }) { word ->
                    ListItem(
                        overlineContent = { Text("Level ${word.box} of ${SpacedRepetition.MAX_BOX}") },
                        headlineContent = { Text(word.word) },
                        supportingContent = {
                            Text(
                                text = word.definition,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingContent = {
                            IconButton(onClick = { onDeleteWord(word) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete ${word.word}",
                                )
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
