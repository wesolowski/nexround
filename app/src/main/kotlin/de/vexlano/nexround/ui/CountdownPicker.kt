package de.vexlano.nexround.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.vexlano.nexround.R
import de.vexlano.nexround.domain.Workout

private const val COUNTDOWN_STEP = 5

/** "Off" followed by the valid countdown values in steps of five seconds. */
val COUNTDOWN_OPTIONS: List<Int> = listOf(Workout.COUNTDOWN_OFF) + Workout.COUNTDOWN_RANGE.step(COUNTDOWN_STEP)

/** The shown name of a start countdown of [seconds]: "Off" or the number of seconds. */
@Composable
fun countdownLabel(seconds: Int): String = if (seconds == Workout.COUNTDOWN_OFF) {
    stringResource(R.string.settings_countdown_off)
} else {
    stringResource(R.string.settings_countdown_seconds, seconds)
}

/** A row of chips to pick a start countdown out of [COUNTDOWN_OPTIONS]. */
@Composable
fun CountdownPicker(
    selectedSeconds: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        COUNTDOWN_OPTIONS.forEach { seconds ->
            FilterChip(
                selected = seconds == selectedSeconds,
                onClick = { onSelect(seconds) },
                label = { Text(text = countdownLabel(seconds)) },
            )
        }
    }
}
