package de.vexlano.nexround.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.vexlano.nexround.R
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.ui.BackButton

/** Settings: default start countdown for new workouts and the quick start (off or 5 to 30 seconds), round counter on or off, countdown cue before each phase change on or off. */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onCountdown: (Int) -> Unit,
    onShowRounds: (Boolean) -> Unit,
    onCountdownBeforeEachPhase: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack = onClose)
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClose) { Text(text = stringResource(R.string.action_done)) }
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
    }
}
