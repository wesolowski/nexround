package de.vexlano.nexround.ui.quickstart

import de.vexlano.nexround.data.QuickStartSettings
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Quick start values held in memory and stored through [repository] in [scope].
 * Changes apply to [state] right away; stored values replace it only while no write is pending.
 * All calls must come from the thread that runs [scope].
 */
class QuickStartStateHolder(private val repository: SettingsRepository, private val scope: CoroutineScope) {

    private val current = MutableStateFlow<QuickStartSettings?>(null)
    private var pendingWrites = 0

    /** The current values; `null` until they are loaded. */
    val state: StateFlow<QuickStartSettings?> = current.asStateFlow()

    init {
        scope.launch {
            repository.quickStart.collect { stored -> if (pendingWrites == 0) current.value = stored }
        }
    }

    /** Changes the work time by [steps] steps. */
    fun stepWork(steps: Int) = update { it.stepWork(steps) }

    /** Changes the rest time by [steps] steps; zero rest leaves out the rest phase. */
    fun stepRest(steps: Int) = update { it.stepRest(steps) }

    /** Picks [seconds] as the quick start countdown, also when it equals the default; invalid values are ignored. */
    fun setCountdown(seconds: Int) {
        val value = current.value ?: return
        if (!Workout.isValidCountdown(seconds)) return
        current.value = value.copy(countdownSeconds = seconds)
        write { repository.setQuickStartCountdown(seconds) }
    }

    /** The workout for the current values, or `null` while they are not loaded. */
    fun workout(): Workout? = current.value?.toWorkout()

    private fun update(transform: (QuickStartSettings) -> QuickStartSettings) {
        val value = current.value ?: return
        current.value = transform(value)
        write { repository.updateQuickStart(transform) }
    }

    private fun write(block: suspend () -> Unit) {
        pendingWrites++
        scope.launch {
            try {
                block()
            } finally {
                pendingWrites--
            }
        }
    }
}
