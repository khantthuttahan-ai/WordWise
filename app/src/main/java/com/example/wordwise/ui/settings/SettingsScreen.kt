package com.example.wordwise.ui.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wordwise.data.settings.UserSettings
import com.example.wordwise.reminders.ReminderNotifications

/** Settings screen: learning preferences, optional reminders, and privacy controls. */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Notification permission is only asked for when the learner turns reminders on themselves.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.setRemindersEnabled(true) else viewModel.onNotificationPermissionDenied()
    }

    SettingsContent(
        settings = settings,
        message = message,
        onDailyGoalChange = viewModel::setDailyGoal,
        onSoundChange = viewModel::setSoundEnabled,
        onLargeTextChange = viewModel::setLargeText,
        onRemindersChange = { enabled ->
            if (enabled && !ReminderNotifications.canPostNotifications(context)) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.setRemindersEnabled(enabled)
            }
        },
        onReminderHourChange = viewModel::setReminderHour,
        onDeleteAllData = viewModel::deleteAllData,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    settings: UserSettings,
    message: String?,
    onDailyGoalChange: (Int) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onLargeTextChange: (Boolean) -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onReminderHourChange: (Int) -> Unit,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )

        message?.let {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
            ) {
                Text(text = it, modifier = Modifier.padding(16.dp))
            }
        }

        SectionTitle("Learning")
        Text(text = "Daily goal (cards per day)", style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 20).forEach { goal ->
                FilterChip(
                    selected = settings.dailyGoal == goal,
                    onClick = { onDailyGoalChange(goal) },
                    label = { Text("$goal") },
                )
            }
        }
        SwitchRow(
            title = "Pronunciation sound",
            description = "Show a play button for each word's audio.",
            checked = settings.soundEnabled,
            onCheckedChange = onSoundChange,
        )
        SwitchRow(
            title = "Larger text",
            description = "Makes all text in the app bigger.",
            checked = settings.largeText,
            onCheckedChange = onLargeTextChange,
        )

        SectionTitle("Reminders")
        SwitchRow(
            title = "Daily reminder",
            description = "One gentle reminder, only on days you haven't studied yet. Off by default.",
            checked = settings.remindersEnabled,
            onCheckedChange = onRemindersChange,
        )
        if (settings.remindersEnabled) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(8 to "8 am", 13 to "1 pm", 19 to "7 pm", 21 to "9 pm").forEach { (hour, label) ->
                    FilterChip(
                        selected = settings.reminderHour == hour,
                        onClick = { onReminderHourChange(hour) },
                        label = { Text(label) },
                    )
                }
            }
        }

        SectionTitle("Your data")
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "What WordWise stores", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "• Your words, review history and settings, saved only on this phone.\n" +
                            "• No account, no ads and no tracking.\n" +
                            "• When you add a word, only that word is sent to the Free Dictionary API " +
                            "(dictionaryapi.dev) to look up its meaning.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        OutlinedButton(
            onClick = { showDeleteDialog = true },
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(imageVector = Icons.Filled.Delete, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Delete all my data")
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete all data?") },
            text = {
                Text("This removes every word, your review history and your settings from this phone. It can't be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAllData()
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
    )
}

/** A full-width row that toggles a switch. The whole row is one touch target for accessibility. */
@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
