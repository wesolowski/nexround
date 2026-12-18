package de.vexlano.nexround.ui.quickstart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.vexlano.nexround.R
import de.vexlano.nexround.data.QuickStartSettings
import de.vexlano.nexround.ui.CountdownPicker
import de.vexlano.nexround.ui.timer.TimerDisplay

/**
 * Start screen: work and rest time, start countdown and a start button for an endless
 * interval workout, plus the way to the templates. Renders [settings] and forwards every input.
 */
@Composable
fun QuickStartScreen(
    settings: QuickStartSettings,
    onStepWork: (Int) -> Unit,
    onStepRest: (Int) -> Unit,
    onCountdown: (Int) -> Unit,
    onStart: () -> Unit,
    onLoadTemplate: () -> Unit,
    onSaveAsTemplate: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.quick_start_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSettings) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
            }
        }
        DurationStepper(label = stringResource(R.string.editor_type_work), seconds = settings.workSeconds, onStep = onStepWork)
        DurationStepper(label = stringResource(R.string.editor_type_rest), seconds = settings.restSeconds, onStep = onStepRest)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(R.string.settings_countdown), style = MaterialTheme.typography.titleMedium)
            CountdownPicker(selectedSeconds = settings.countdownSeconds, onSelect = onCountdown)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(72.dp)) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text(
                text = stringResource(R.string.action_start),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        OutlinedButton(onClick = onLoadTemplate, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.action_load_template))
        }
        TextButton(onClick = onSaveAsTemplate, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.action_save_as_template))
        }
    }
}

@Composable
private fun DurationStepper(label: String, seconds: Int, onStep: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        val decrease = stringResource(R.string.action_decrease, label)
        FilledTonalIconButton(onClick = { onStep(-1) }, modifier = Modifier.semantics { contentDescription = decrease }) {
            Text(text = MINUS, style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics {})
        }
        Text(
            text = TimerDisplay.formatTime(seconds * 1000L),
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        FilledTonalIconButton(onClick = { onStep(1) }) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_increase, label))
        }
    }
}

private const val MINUS = "−"
