package de.vexlano.nexround.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import de.vexlano.nexround.domain.QuickStartSettings
import de.vexlano.nexround.ui.editor.EditorScreen
import de.vexlano.nexround.ui.editor.EditorState
import de.vexlano.nexround.ui.list.WorkoutListScreen
import de.vexlano.nexround.ui.quickstart.QuickStartScreen
import de.vexlano.nexround.ui.settings.SettingsScreen
import de.vexlano.nexround.ui.settings.SettingsUiState
import de.vexlano.nexround.ui.timer.TimerScreen

private val colors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    surfaceVariant = Color(0xFF424242),
    onSurfaceVariant = Color.White,
)

/**
 * Root composable: shows [MainUiState.screen] and hands every user action to [actions]. The
 * editor, settings and quick start render once [editorState], [settings] and [quickStart] are there.
 */
@Composable
fun NexRoundApp(
    state: MainUiState,
    editorState: EditorState?,
    settings: SettingsUiState?,
    quickStart: QuickStartSettings?,
    actions: AppActions,
) {
    MaterialTheme(colorScheme = colors) {
        Surface(modifier = Modifier.fillMaxSize()) {
            BackHandler(enabled = state.handlesBack, onBack = actions::back)
            when (state.screen) {
                Screen.Timer -> state.timer?.let { timer ->
                    TimerScreen(
                        display = timer,
                        textSize = state.timerTextSize,
                        onStart = actions::start,
                        onPause = actions.main::pause,
                        onResume = actions.main::resume,
                        onStop = actions.main::stop,
                        onBack = actions::back,
                    )
                }

                Screen.Editor -> editorState?.let {
                    EditorScreen(it, actions.editor, onClose = actions::back, onSave = actions::saveWorkout, modifier = Modifier.safeDrawingPadding())
                }

                Screen.Settings -> settings?.let {
                    SettingsScreen(
                        state = it,
                        onCountdown = actions.settings::setCountdownSeconds,
                        onShowRounds = actions.settings::setShowRounds,
                        onCountdownBeforeEachPhase = actions.settings::setCountdownBeforeEachPhase,
                        onTimerTextSize = actions.settings::setTimerTextSize,
                        onCountdownCueVolume = actions.settings::setCountdownCueVolumePercent,
                        onLanguage = actions.settings::setLanguage,
                        onClose = actions::back,
                        modifier = Modifier.safeDrawingPadding(),
                    )
                }

                Screen.Templates -> WorkoutListScreen(
                    workouts = state.workouts,
                    onSelect = actions::select,
                    onNew = actions::newWorkout,
                    onEdit = actions::edit,
                    onCopy = actions::copy,
                    onDelete = actions.main::delete,
                    onSettings = actions::openSettings,
                    onBack = actions::back,
                    modifier = Modifier.safeDrawingPadding(),
                )

                Screen.QuickStart -> quickStart?.let {
                    QuickStartScreen(
                        settings = it,
                        onStepPhase = actions.quickStart::stepPhase,
                        onAddPhase = actions.quickStart::addPhase,
                        onRemovePhase = actions.quickStart::removePhase,
                        onCountdown = actions.quickStart::setCountdown,
                        onStart = actions::startQuickStart,
                        onLoadTemplate = actions::openTemplates,
                        onSaveAsTemplate = actions::saveQuickStartAsTemplate,
                        onSettings = actions::openSettings,
                        modifier = Modifier.safeDrawingPadding(),
                    )
                }
            }
        }
    }
}
