package com.example.wordwise

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.wordwise.data.settings.SettingsRepository
import com.example.wordwise.data.settings.UserSettings
import com.example.wordwise.ui.navigation.WordWiseNavApp
import com.example.wordwise.ui.theme.WordWiseTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            WordWiseTheme {
                TextScale(largeText = settings.largeText) {
                    WordWiseNavApp()
                }
            }
        }
    }
}

/**
 * Makes all text 30% bigger when "Larger text" is on in Settings (accessibility).
 * This works on top of the phone's own font size setting.
 */
@Composable
private fun TextScale(largeText: Boolean, content: @Composable () -> Unit) {
    val current = LocalDensity.current
    val scale = if (largeText) 1.3f else 1f
    CompositionLocalProvider(
        LocalDensity provides Density(density = current.density, fontScale = current.fontScale * scale),
    ) {
        content()
    }
}

// ===== App-wide settings =====

/** Gives MainActivity the settings that affect the whole app, like larger text. */
@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings(),
    )
}
