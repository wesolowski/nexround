package de.nexventus.nexround.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import de.nexventus.nexround.domain.Workout
import de.nexventus.nexround.ui.list.WorkoutListScreen
import de.nexventus.nexround.ui.timer.TimerScreen

private val colors = darkColorScheme(primary = Color.White, onPrimary = Color.Black)

/** Root composable: the timer when [MainUiState.timer] is set, otherwise the workout list. */
@Composable
fun NexRoundApp(
    state: MainUiState,
    onSelect: (Workout) -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
) {
    MaterialTheme(colorScheme = colors) {
        Surface(modifier = Modifier.fillMaxSize()) {
            BackHandler(enabled = state.canNavigateBack, onBack = onBack)
            val timer = state.timer
            if (timer == null) {
                WorkoutListScreen(state.workouts, onSelect, Modifier.safeDrawingPadding())
            } else {
                TimerScreen(timer, onStart, onPause, onResume, onStop)
            }
        }
    }
}
