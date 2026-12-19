package de.vexlano.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** User settings. A store that cannot be read yields the defaults. */
class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    private val preferences: Flow<Preferences> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    /** Default start countdown in seconds for new workouts and the quick start: [COUNTDOWN_OFF] or a value in [COUNTDOWN_RANGE]. */
    val countdownSeconds: Flow<Int> = preferences.map { prefs -> countdownOf(prefs) }

    suspend fun setCountdownSeconds(seconds: Int) {
        require(isValidCountdown(seconds)) {
            "Countdown must be $COUNTDOWN_OFF or within $COUNTDOWN_RANGE (got $seconds)"
        }
        dataStore.edit { it[COUNTDOWN_KEY] = seconds }
    }

    /** Whether the timer screen shows the round counter; on by default. */
    val showRounds: Flow<Boolean> = preferences.map { prefs -> prefs[SHOW_ROUNDS_KEY] ?: DEFAULT_SHOW_ROUNDS }

    suspend fun setShowRounds(show: Boolean) {
        dataStore.edit { it[SHOW_ROUNDS_KEY] = show }
    }

    /** Whether the countdown cue also plays in the last seconds of every phase; off by default. */
    val countdownBeforeEachPhase: Flow<Boolean> = preferences.map { prefs ->
        prefs[COUNTDOWN_BEFORE_EACH_PHASE_KEY] ?: DEFAULT_COUNTDOWN_BEFORE_EACH_PHASE
    }

    suspend fun setCountdownBeforeEachPhase(enabled: Boolean) {
        dataStore.edit { it[COUNTDOWN_BEFORE_EACH_PHASE_KEY] = enabled }
    }

    /** Size of the remaining time on the timer screen; [TimerTextSize.NORMAL] by default and for unknown stored values. */
    val timerTextSize: Flow<TimerTextSize> = preferences.map { prefs ->
        TimerTextSize.entries.firstOrNull { it.name == prefs[TIMER_TEXT_SIZE_KEY] } ?: DEFAULT_TIMER_TEXT_SIZE
    }

    suspend fun setTimerTextSize(size: TimerTextSize) {
        dataStore.edit { it[TIMER_TEXT_SIZE_KEY] = size.name }
    }

    /** Volume of the countdown cue in percent of the full cue volume, within [CUE_VOLUME_RANGE]; [DEFAULT_COUNTDOWN_CUE_VOLUME_PERCENT] by default and for invalid stored values. */
    val countdownCueVolumePercent: Flow<Int> = preferences.map { prefs ->
        prefs[COUNTDOWN_CUE_VOLUME_KEY]?.takeIf { it in CUE_VOLUME_RANGE } ?: DEFAULT_COUNTDOWN_CUE_VOLUME_PERCENT
    }

    suspend fun setCountdownCueVolumePercent(percent: Int) {
        require(percent in CUE_VOLUME_RANGE) { "Cue volume must be within $CUE_VOLUME_RANGE (got $percent)" }
        dataStore.edit { it[COUNTDOWN_CUE_VOLUME_KEY] = percent }
    }

    /**
     * The last quick start values. The quick start countdown follows [countdownSeconds]
     * until the user picks one for the quick start itself. Values stored before the quick start
     * had a list of phases are read as a work and a rest phase.
     */
    val quickStart: Flow<QuickStartSettings> = preferences.map { prefs -> quickStartOf(prefs) }

    /** Stores the result of [transform] applied to the current quick start values in one atomic edit. */
    suspend fun updateQuickStart(transform: (QuickStartSettings) -> QuickStartSettings) {
        dataStore.edit { prefs ->
            val current = quickStartOf(prefs)
            val next = transform(current)
            prefs[QUICK_PHASES_KEY] = next.phaseSeconds.joinToString(PHASE_SEPARATOR)
            prefs.remove(QUICK_WORK_KEY)
            prefs.remove(QUICK_REST_KEY)
            if (next.countdownSeconds != current.countdownSeconds) prefs[QUICK_COUNTDOWN_KEY] = next.countdownSeconds
        }
    }

    /** Stores [seconds] as the user's own quick start countdown, even when it equals the default [countdownSeconds]. */
    suspend fun setQuickStartCountdown(seconds: Int) {
        require(isValidCountdown(seconds)) {
            "Countdown must be $COUNTDOWN_OFF or within $COUNTDOWN_RANGE (got $seconds)"
        }
        dataStore.edit { it[QUICK_COUNTDOWN_KEY] = seconds }
    }

    private fun countdownOf(prefs: Preferences): Int = prefs[COUNTDOWN_KEY]?.takeIf { isValidCountdown(it) } ?: DEFAULT_COUNTDOWN_SECONDS

    private fun quickStartOf(prefs: Preferences) = QuickStartSettings(
        phaseSeconds = storedPhasesOf(prefs) ?: legacyPhasesOf(prefs),
        countdownSeconds = prefs[QUICK_COUNTDOWN_KEY]?.takeIf { isValidCountdown(it) } ?: countdownOf(prefs),
    )

    private fun storedPhasesOf(prefs: Preferences): List<Int>? {
        val phases = prefs[QUICK_PHASES_KEY]?.split(PHASE_SEPARATOR)?.map { it.toIntOrNull() ?: return null } ?: return null
        return phases.takeIf { runCatching { QuickStartSettings(phaseSeconds = it) }.isSuccess }
    }

    private fun legacyPhasesOf(prefs: Preferences): List<Int> = listOf(
        prefs[QUICK_WORK_KEY]?.takeIf { it in LEGACY_WORK_RANGE } ?: QuickStartSettings.DEFAULT_WORK_SECONDS,
        prefs[QUICK_REST_KEY]?.takeIf { it in LEGACY_REST_RANGE } ?: QuickStartSettings.DEFAULT_REST_SECONDS,
    )

    companion object {
        const val COUNTDOWN_OFF = Workout.COUNTDOWN_OFF
        const val DEFAULT_COUNTDOWN_SECONDS = 5
        val COUNTDOWN_RANGE = Workout.COUNTDOWN_RANGE
        const val DEFAULT_SHOW_ROUNDS = true
        const val DEFAULT_COUNTDOWN_BEFORE_EACH_PHASE = false
        val DEFAULT_TIMER_TEXT_SIZE = TimerTextSize.NORMAL
        val CUE_VOLUME_RANGE = 0..100
        const val DEFAULT_COUNTDOWN_CUE_VOLUME_PERCENT = 50

        fun isValidCountdown(seconds: Int): Boolean = Workout.isValidCountdown(seconds)

        private val COUNTDOWN_KEY = intPreferencesKey("countdown_seconds")
        private val SHOW_ROUNDS_KEY = booleanPreferencesKey("show_rounds")
        private val COUNTDOWN_BEFORE_EACH_PHASE_KEY = booleanPreferencesKey("countdown_before_each_phase")
        private val TIMER_TEXT_SIZE_KEY = stringPreferencesKey("timer_text_size")
        private val COUNTDOWN_CUE_VOLUME_KEY = intPreferencesKey("countdown_cue_volume_percent")
        private const val PHASE_SEPARATOR = ","
        private val LEGACY_WORK_RANGE = 15..3_600
        private val LEGACY_REST_RANGE = 0..3_600
        private val QUICK_PHASES_KEY = stringPreferencesKey("quick_start_phase_seconds")
        private val QUICK_WORK_KEY = intPreferencesKey("quick_start_work_seconds")
        private val QUICK_REST_KEY = intPreferencesKey("quick_start_rest_seconds")
        private val QUICK_COUNTDOWN_KEY = intPreferencesKey("quick_start_countdown_seconds")
    }
}
