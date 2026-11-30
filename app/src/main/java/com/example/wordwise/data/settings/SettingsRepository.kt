package com.example.wordwise.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

/** The learner's preferences. The defaults are the "kind" choices: a small goal and no reminders. */
data class UserSettings(
    val dailyGoal: Int = 10,
    val soundEnabled: Boolean = true,
    val largeText: Boolean = false,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 19,
)

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setDailyGoal(goal: Int)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setLargeText(enabled: Boolean)
    suspend fun setReminders(enabled: Boolean, hour: Int)
    suspend fun clear()
}

/** Saves settings on the device with Jetpack DataStore. */
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private val defaults = UserSettings()

    override val settings: Flow<UserSettings> = dataStore.data
        .catch { error ->
            // If the file can't be read, fall back to the defaults instead of crashing.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            UserSettings(
                dailyGoal = prefs[DAILY_GOAL] ?: defaults.dailyGoal,
                soundEnabled = prefs[SOUND_ENABLED] ?: defaults.soundEnabled,
                largeText = prefs[LARGE_TEXT] ?: defaults.largeText,
                remindersEnabled = prefs[REMINDERS_ENABLED] ?: defaults.remindersEnabled,
                reminderHour = prefs[REMINDER_HOUR] ?: defaults.reminderHour,
            )
        }

    override suspend fun setDailyGoal(goal: Int) {
        dataStore.edit { it[DAILY_GOAL] = goal }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[SOUND_ENABLED] = enabled }
    }

    override suspend fun setLargeText(enabled: Boolean) {
        dataStore.edit { it[LARGE_TEXT] = enabled }
    }

    override suspend fun setReminders(enabled: Boolean, hour: Int) {
        dataStore.edit {
            it[REMINDERS_ENABLED] = enabled
            it[REMINDER_HOUR] = hour
        }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
    }
}
