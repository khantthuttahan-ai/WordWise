package com.example.wordwise.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordwise.data.repository.WordRepository
import com.example.wordwise.data.settings.SettingsRepository
import com.example.wordwise.data.settings.UserSettings
import com.example.wordwise.reminders.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val wordRepository: WordRepository,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings(),
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch { settingsRepository.setDailyGoal(goal) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    }

    fun setLargeText(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLargeText(enabled) }
    }

    /** Only call with true after notification permission is granted (or isn't needed). */
    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val hour = settingsRepository.settings.first().reminderHour
            settingsRepository.setReminders(enabled, hour)
            if (enabled) reminderScheduler.schedule(hour) else reminderScheduler.cancel()
        }
    }

    fun setReminderHour(hour: Int) {
        viewModelScope.launch {
            val enabled = settingsRepository.settings.first().remindersEnabled
            settingsRepository.setReminders(enabled, hour)
            if (enabled) reminderScheduler.schedule(hour)
        }
    }

    fun onNotificationPermissionDenied() {
        _message.value = "No problem. Reminders stay off. You can change this later in your phone's settings."
    }

    /** "Delete my data": removes every word, all history and all settings from the device. */
    fun deleteAllData() {
        viewModelScope.launch {
            reminderScheduler.cancel()
            wordRepository.deleteAllData()
            settingsRepository.clear()
            _message.value = "All your words, history and settings were deleted from this phone."
        }
    }
}
