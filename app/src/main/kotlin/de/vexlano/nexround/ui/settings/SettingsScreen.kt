package de.vexlano.nexround.ui.settings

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.vexlano.nexround.R
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.TimerTextSize
import de.vexlano.nexround.domain.SoundCueDetector
import de.vexlano.nexround.ui.BackButton
import kotlin.math.roundToInt

/** Settings grouped into the [SettingsSection]s: display (timer text size, round counter), sounds (countdown cue before each phase change, its volume), language (system, English, German) and new workouts (default start countdown for new workouts and the quick start, off or 5 to 30 seconds). */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onCountdown: (Int) -> Unit,
    onShowRounds: (Boolean) -> Unit,
    onCountdownBeforeEachPhase: (Boolean) -> Unit,
    onTimerTextSize: (TimerTextSize) -> Unit,
    onCountdownCueVolume: (Int) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack = onClose)
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
        }
        SettingsSection.entries.forEachIndexed { index, section ->
            if (index > 0) HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
            SectionHeader(titleOf(section))
            when (section) {
                SettingsSection.DISPLAY -> {
                    ChoiceGroup(
                        title = stringResource(R.string.settings_timer_text_size),
                        hint = stringResource(R.string.settings_timer_text_size_hint),
                        options = TimerTextSize.entries,
                        selected = state.timerTextSize,
                        label = { stringResource(labelOf(it)) },
                        onSelect = onTimerTextSize,
                    )
                    SwitchRow(
                        title = stringResource(R.string.settings_show_rounds),
                        hint = stringResource(R.string.settings_show_rounds_hint),
                        checked = state.showRounds,
                        onCheckedChange = onShowRounds,
                    )
                }

                SettingsSection.SOUNDS -> {
                    SwitchRow(
                        title = stringResource(R.string.settings_countdown_before_each_phase),
                        hint = pluralStringResource(
                            R.plurals.settings_countdown_before_each_phase_hint,
                            SoundCueDetector.COUNTDOWN_CUE_SECONDS.toInt(),
                            SoundCueDetector.COUNTDOWN_CUE_SECONDS,
                        ),
                        checked = state.countdownBeforeEachPhase,
                        onCheckedChange = onCountdownBeforeEachPhase,
                    )
                    CountdownCueVolumeRow(percent = state.countdownCueVolumePercent, onCountdownCueVolume = onCountdownCueVolume)
                }

                SettingsSection.LANGUAGE -> ChoiceGroup(
                    title = stringResource(R.string.settings_language),
                    hint = stringResource(R.string.settings_language_hint),
                    options = AppLanguage.entries,
                    selected = state.language,
                    label = { stringResource(labelOf(it)) },
                    onSelect = onLanguage,
                )

                SettingsSection.NEW_WORKOUTS -> ChoiceGroup(
                    title = stringResource(R.string.settings_countdown_default),
                    hint = stringResource(R.string.settings_countdown_default_hint),
                    options = SettingsUiState.COUNTDOWN_OPTIONS,
                    selected = state.countdownSeconds,
                    label = { countdownLabel(it) },
                    onSelect = onCountdown,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(hint) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = Modifier.toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch),
    )
}

@Composable
private fun <T> ChoiceGroup(
    title: String,
    hint: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    ListItem(headlineContent = { Text(title) }, supportingContent = { Text(hint) })
    Column(modifier = Modifier.selectableGroup()) {
        options.forEach { option ->
            ListItem(
                headlineContent = { Text(label(option)) },
                leadingContent = { RadioButton(selected = option == selected, onClick = null) },
                modifier = Modifier.selectable(selected = option == selected, onClick = { onSelect(option) }, role = Role.RadioButton),
            )
        }
    }
}

@Composable
private fun CountdownCueVolumeRow(percent: Int, onCountdownCueVolume: (Int) -> Unit) {
    var sliderValue by remember(percent) { mutableFloatStateOf(percent.toFloat()) }
    val range = SettingsRepository.CUE_VOLUME_RANGE
    ListItem(
        headlineContent = { Text(stringResource(R.string.settings_countdown_cue_volume)) },
        trailingContent = { Text(stringResource(R.string.settings_countdown_cue_volume_percent, sliderValue.roundToInt())) },
        supportingContent = {
            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                onValueChangeFinished = { onCountdownCueVolume(sliderValue.roundToInt()) },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                steps = SettingsUiState.CUE_VOLUME_SLIDER_STEPS,
            )
        },
    )
}

@Composable
private fun titleOf(section: SettingsSection): String = stringResource(
    when (section) {
        SettingsSection.DISPLAY -> R.string.settings_section_display
        SettingsSection.SOUNDS -> R.string.settings_section_sounds
        SettingsSection.LANGUAGE -> R.string.settings_section_language
        SettingsSection.NEW_WORKOUTS -> R.string.settings_section_new_workouts
    },
)

@Composable
private fun countdownLabel(seconds: Int): String = if (seconds == SettingsRepository.COUNTDOWN_OFF) {
    stringResource(R.string.settings_countdown_off)
} else {
    stringResource(R.string.settings_countdown_seconds, seconds)
}

private fun labelOf(size: TimerTextSize): Int = when (size) {
    TimerTextSize.NORMAL -> R.string.settings_timer_text_size_normal
    TimerTextSize.LARGE -> R.string.settings_timer_text_size_large
    TimerTextSize.EXTRA_LARGE -> R.string.settings_timer_text_size_extra_large
}

private fun labelOf(language: AppLanguage): Int = when (language) {
    AppLanguage.SYSTEM -> R.string.settings_language_system
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.GERMAN -> R.string.language_german
}
