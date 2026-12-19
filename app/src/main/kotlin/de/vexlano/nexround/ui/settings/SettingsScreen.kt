package de.vexlano.nexround.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.vexlano.nexround.R
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.TimerTextSize
import de.vexlano.nexround.ui.BackButton
import kotlin.math.roundToInt

/** Settings: default start countdown for new workouts and the quick start (off or 5 to 30 seconds), round counter on or off, countdown cue before each phase change on or off, size of the remaining time on the timer screen, volume of the countdown cue. */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onCountdown: (Int) -> Unit,
    onShowRounds: (Boolean) -> Unit,
    onCountdownBeforeEachPhase: (Boolean) -> Unit,
    onTimerTextSize: (TimerTextSize) -> Unit,
    onCountdownCueVolume: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack = onClose)
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
        }
        Text(text = stringResource(R.string.settings_countdown_default), style = MaterialTheme.typography.titleMedium)
        Column(modifier = Modifier.selectableGroup()) {
            SettingsUiState.COUNTDOWN_OPTIONS.forEach { seconds ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = seconds == state.countdownSeconds,
                            onClick = { onCountdown(seconds) },
                            role = Role.RadioButton,
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = seconds == state.countdownSeconds, onClick = null)
                    Text(
                        text = if (seconds == SettingsRepository.COUNTDOWN_OFF) {
                            stringResource(R.string.settings_countdown_off)
                        } else {
                            stringResource(R.string.settings_countdown_seconds, seconds)
                        },
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = state.showRounds, onValueChange = onShowRounds, role = Role.Switch)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_show_rounds),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = state.showRounds, onCheckedChange = null)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = state.countdownBeforeEachPhase, onValueChange = onCountdownBeforeEachPhase, role = Role.Switch)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_countdown_before_each_phase),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = state.countdownBeforeEachPhase, onCheckedChange = null)
        }
        CountdownCueVolumeSlider(percent = state.countdownCueVolumePercent, onCountdownCueVolume = onCountdownCueVolume)
        Text(text = stringResource(R.string.settings_timer_text_size), style = MaterialTheme.typography.titleMedium)
        Column(modifier = Modifier.selectableGroup()) {
            TimerTextSize.entries.forEach { size ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = size == state.timerTextSize,
                            onClick = { onTimerTextSize(size) },
                            role = Role.RadioButton,
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = size == state.timerTextSize, onClick = null)
                    Text(text = stringResource(labelOf(size)), modifier = Modifier.padding(start = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun CountdownCueVolumeSlider(percent: Int, onCountdownCueVolume: (Int) -> Unit) {
    var sliderValue by remember(percent) { mutableFloatStateOf(percent.toFloat()) }
    val range = SettingsRepository.CUE_VOLUME_RANGE
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.settings_countdown_cue_volume),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(text = stringResource(R.string.settings_countdown_cue_volume_percent, sliderValue.roundToInt()))
    }
    Slider(
        value = sliderValue,
        onValueChange = { sliderValue = it },
        onValueChangeFinished = { onCountdownCueVolume(sliderValue.roundToInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        steps = SettingsUiState.CUE_VOLUME_SLIDER_STEPS,
    )
}

private fun labelOf(size: TimerTextSize): Int = when (size) {
    TimerTextSize.NORMAL -> R.string.settings_timer_text_size_normal
    TimerTextSize.LARGE -> R.string.settings_timer_text_size_large
    TimerTextSize.EXTRA_LARGE -> R.string.settings_timer_text_size_extra_large
}
