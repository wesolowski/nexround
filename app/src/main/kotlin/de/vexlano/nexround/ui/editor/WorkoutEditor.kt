package de.vexlano.nexround.ui.editor

import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The open editor: the draft being edited and the error of the last failed save. */
data class EditorState(val draft: WorkoutDraft, val error: EditorError? = null)

/**
 * State holder of the workout editor. [state] is `null` while the editor is closed.
 * A valid draft is handed to [saveWorkout] in [scope] and closes the editor; an invalid
 * one keeps it open with an [EditorError]. New workouts, and workouts without their own
 * countdown, start with the countdown given by [defaultCountdownSeconds]. An edited workout
 * starts with the name [shownNameOf] gives, the name it is shown with in the list.
 */
class WorkoutEditor(
    private val scope: CoroutineScope,
    private val defaultCountdownSeconds: () -> Int = { SettingsRepository.DEFAULT_COUNTDOWN_SECONDS },
    private val shownNameOf: (Workout) -> String = Workout::name,
    private val saveWorkout: suspend (Workout) -> Unit,
) {
    private val mutableState = MutableStateFlow<EditorState?>(null)
    val state: StateFlow<EditorState?> = mutableState.asStateFlow()

    fun newWorkout() {
        mutableState.value = EditorState(WorkoutDraft.empty(defaultCountdownSeconds()))
    }

    fun edit(workout: Workout) {
        mutableState.value = EditorState(WorkoutDraft.of(workout, defaultCountdownSeconds(), shownNameOf(workout)))
    }

    /** Opens a copy of [workout] that is saved as a new workout named [name]. */
    fun copy(workout: Workout, name: String) {
        mutableState.value = EditorState(WorkoutDraft.copyOf(workout, name, defaultCountdownSeconds()))
    }

    fun close() {
        mutableState.value = null
    }

    fun setName(name: String) = update { it.copy(name = name) }

    /** Sets the start countdown; values that are not a valid countdown are ignored. */
    fun setCountdown(seconds: Int) {
        if (Workout.isValidCountdown(seconds)) update { it.copy(countdownSeconds = seconds) }
    }

    fun addPhase() = update { it.addPhase() }

    fun removePhase(index: Int) = update { it.removePhase(index) }

    fun movePhase(index: Int, offset: Int) = update { it.movePhase(index, offset) }

    fun setPhaseName(index: Int, name: String) = update { draft -> draft.updatePhase(index) { it.copy(name = name) } }

    fun setPhaseMinutes(index: Int, text: String) = update { draft ->
        draft.updatePhase(index) { it.copy(minutes = WorkoutDraft.digits(text, WorkoutDraft.MAX_MINUTES_DIGITS)) }
    }

    fun setPhaseSeconds(index: Int, text: String) = update { draft ->
        draft.updatePhase(index) { it.copy(seconds = WorkoutDraft.digits(text, WorkoutDraft.MAX_SECONDS_DIGITS)) }
    }

    fun setPhaseType(index: Int, type: PhaseType) = update { draft -> draft.updatePhase(index) { it.copy(type = type) } }

    fun save() {
        val current = mutableState.value ?: return
        val error = current.draft.validate()
        if (error != null) {
            mutableState.value = current.copy(error = error)
            return
        }
        val workout = current.draft.toWorkout()
        mutableState.value = null
        scope.launch { saveWorkout(workout) }
    }

    private fun update(transform: (WorkoutDraft) -> WorkoutDraft) {
        val current = mutableState.value ?: return
        mutableState.value = EditorState(transform(current.draft))
    }
}
