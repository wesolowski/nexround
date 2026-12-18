package de.vexlano.nexround.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.vexlano.nexround.R
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.ui.BackButton
import de.vexlano.nexround.ui.CountdownPicker

/** Editor for a workout's optional name, start countdown and phases. Renders [state] and forwards every input to [editor]. */
@Composable
fun EditorScreen(
    state: EditorState,
    editor: WorkoutEditor,
    modifier: Modifier = Modifier,
) {
    val draft = state.draft
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack = editor::close)
                Text(
                    text = stringResource(R.string.editor_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = editor::close) { Text(text = stringResource(R.string.action_cancel)) }
                Button(onClick = editor::save) { Text(text = stringResource(R.string.action_save)) }
            }
        }
        state.error?.let { error ->
            item {
                Text(
                    text = stringResource(messageOf(error)),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        item {
            OutlinedTextField(
                value = draft.name,
                onValueChange = editor::setName,
                label = { Text(text = stringResource(R.string.editor_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = stringResource(R.string.settings_countdown), style = MaterialTheme.typography.titleMedium)
                CountdownPicker(selectedSeconds = draft.countdownSeconds, onSelect = editor::setCountdown)
            }
        }
        itemsIndexed(draft.phases, key = { _, phase -> phase.id }) { index, phase ->
            PhaseCard(
                phase = phase,
                canMoveUp = index > 0,
                canMoveDown = index < draft.phases.lastIndex,
                onName = { editor.setPhaseName(index, it) },
                onMinutes = { editor.setPhaseMinutes(index, it) },
                onSeconds = { editor.setPhaseSeconds(index, it) },
                onType = { editor.setPhaseType(index, it) },
                onMoveUp = { editor.movePhase(index, -1) },
                onMoveDown = { editor.movePhase(index, 1) },
                onRemove = { editor.removePhase(index) },
            )
        }
        item {
            OutlinedButton(onClick = editor::addPhase, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(text = stringResource(R.string.editor_add_phase), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun PhaseCard(
    phase: PhaseDraft,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onName: (String) -> Unit,
    onMinutes: (String) -> Unit,
    onSeconds: (String) -> Unit,
    onType: (PhaseType) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val numberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = phase.name,
                onValueChange = onName,
                label = { Text(text = stringResource(R.string.editor_phase_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = phase.minutes,
                    onValueChange = onMinutes,
                    label = { Text(text = stringResource(R.string.editor_minutes)) },
                    singleLine = true,
                    keyboardOptions = numberKeyboard,
                    modifier = Modifier.width(96.dp),
                )
                Text(text = ":", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = phase.seconds,
                    onValueChange = onSeconds,
                    label = { Text(text = stringResource(R.string.editor_seconds)) },
                    singleLine = true,
                    keyboardOptions = numberKeyboard,
                    modifier = Modifier.width(96.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = phase.type == PhaseType.WORK,
                    onClick = { onType(PhaseType.WORK) },
                    label = { Text(text = stringResource(R.string.editor_type_work)) },
                )
                FilterChip(
                    selected = phase.type == PhaseType.REST,
                    onClick = { onType(PhaseType.REST) },
                    label = { Text(text = stringResource(R.string.editor_type_rest)) },
                )
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.editor_move_up))
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.editor_move_down))
                    }
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.editor_remove_phase))
                    }
                }
            }
        }
    }
}

private fun messageOf(error: EditorError): Int = when (error) {
    EditorError.NO_PHASES -> R.string.editor_error_no_phases
    EditorError.DURATION_INVALID -> R.string.editor_error_duration
    EditorError.TOO_LONG -> R.string.editor_error_too_long
}
