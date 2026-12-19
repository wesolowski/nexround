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
import de.vexlano.nexround.data.TimerTextSize
import de.vexlano.nexround.domain.QuickStartSettings
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.editor.EditorScreen
import de.vexlano.nexround.ui.editor.EditorState
import de.vexlano.nexround.ui.editor.WorkoutEditor
import de.vexlano.nexround.ui.list.WorkoutListScreen
import de.vexlano.nexround.ui.quickstart.QuickStartScreen
import de.vexlano.nexround.ui.settings.AppLanguage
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
 * Root composable: the timer when [MainUiState.timer] is set, else the editor when [editorState]
 * is set, else the settings when [settings] is set, else the template list when
 * [MainUiState.showTemplates] is set, otherwise the quick start once [quickStart] is loaded.
 */
@Composable
fun NexRoundApp(
    state: MainUiState,
    editorState: EditorState?,
    editor: WorkoutEditor,
    settings: SettingsUiState?,
    quickStart: QuickStartSettings?,
    onSelect: (Workout) -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onNew: () -> Unit,
    onEdit: (Workout) -> Unit,
    onCopy: (Workout) -> Unit,
    onDelete: (Workout) -> Unit,
    onOpenSettings: () -> Unit,
    onCountdown: (Int) -> Unit,
    onShowRounds: (Boolean) -> Unit,
    onCountdownBeforeEachPhase: (Boolean) -> Unit,
    onTimerTextSize: (TimerTextSize) -> Unit,
    onCountdownCueVolume: (Int) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onCloseSettings: () -> Unit,
    onStepPhase: (index: Int, steps: Int) -> Unit,
    onAddPhase: () -> Unit,
    onRemovePhase: (Int) -> Unit,
    onQuickStartCountdown: (Int) -> Unit,
    onQuickStart: () -> Unit,
    onSaveQuickStartAsTemplate: () -> Unit,
    onOpenTemplates: () -> Unit,
    onCloseTemplates: () -> Unit,
) {
    MaterialTheme(colorScheme = colors) {
        Surface(modifier = Modifier.fillMaxSize()) {
            BackHandler(enabled = state.handlesBack, onBack = onBack)
            val timer = state.timer
            when {
                timer != null -> TimerScreen(timer, state.timerTextSize, onStart, onPause, onResume, onStop, onBack)

                editorState != null -> {
                    BackHandler(onBack = editor::close)
                    EditorScreen(editorState, editor, Modifier.safeDrawingPadding())
                }

                settings != null -> {
                    BackHandler(onBack = onCloseSettings)
                    SettingsScreen(
                        state = settings,
                        onCountdown = onCountdown,
                        onShowRounds = onShowRounds,
                        onCountdownBeforeEachPhase = onCountdownBeforeEachPhase,
                        onTimerTextSize = onTimerTextSize,
                        onCountdownCueVolume = onCountdownCueVolume,
                        onLanguage = onLanguage,
                        onClose = onCloseSettings,
                        modifier = Modifier.safeDrawingPadding(),
                    )
                }

                state.showTemplates -> {
                    BackHandler(onBack = onCloseTemplates)
                    WorkoutListScreen(
                        workouts = state.workouts,
                        onSelect = onSelect,
                        onNew = onNew,
                        onEdit = onEdit,
                        onCopy = onCopy,
                        onDelete = onDelete,
                        onSettings = onOpenSettings,
                        onBack = onCloseTemplates,
                        modifier = Modifier.safeDrawingPadding(),
                    )
                }

                quickStart != null -> QuickStartScreen(
                    settings = quickStart,
                    onStepPhase = onStepPhase,
                    onAddPhase = onAddPhase,
                    onRemovePhase = onRemovePhase,
                    onCountdown = onQuickStartCountdown,
                    onStart = onQuickStart,
                    onLoadTemplate = onOpenTemplates,
                    onSaveAsTemplate = onSaveQuickStartAsTemplate,
                    onSettings = onOpenSettings,
                    modifier = Modifier.safeDrawingPadding(),
                )
            }
        }
    }
}
