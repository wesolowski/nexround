package de.vexlano.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** User settings. */
class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    /** Default start countdown in seconds for new workouts and the quick start: [COUNTDOWN_OFF] or a value in [COUNTDOWN_RANGE]. */
    val countdownSeconds: Flow<Int> = dataStore.data.map { prefs -> countdownOf(prefs) }

    suspend fun setCountdownSeconds(seconds: Int) {
        require(isValidCountdown(seconds)) {
            "Countdown must be $COUNTDOWN_OFF or within $COUNTDOWN_RANGE (got $seconds)"
        }
        dataStore.edit { it[COUNTDOWN_KEY] = seconds }
    }

    /** Whether the timer screen shows the round counter; on by default. */
    val showRounds: Flow<Boolean> = dataStore.data.map { prefs -> prefs[SHOW_ROUNDS_KEY] ?: DEFAULT_SHOW_ROUNDS }

    suspend fun setShowRounds(show: Boolean) {
        dataStore.edit { it[SHOW_ROUNDS_KEY] = show }
    }

    /** Whether the countdown cue also plays in the last seconds of every phase; off by default. */
    val countdownBeforeEachPhase: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[COUNTDOWN_BEFORE_EACH_PHASE_KEY] ?: DEFAULT_COUNTDOWN_BEFORE_EACH_PHASE
    }

    suspend fun setCountdownBeforeEachPhase(enabled: Boolean) {
        dataStore.edit { it[COUNTDOWN_BEFORE_EACH_PHASE_KEY] = enabled }
    }

    /**
     * The last quick start values. The quick start countdown follows [countdownSeconds]
     * until the user picks one for the quick start itself.
     */
    val quickStart: Flow<QuickStartSettings> = dataStore.data.map { prefs -> quickStartOf(prefs) }

    /** Stores the result of [transform] applied to the current quick start values in one atomic edit. */
    suspend fun updateQuickStart(transform: (QuickStartSettings) -> QuickStartSettings) {
        dataStore.edit { prefs ->
            val current = quickStartOf(prefs)
            val next = transform(current)
            prefs[QUICK_WORK_KEY] = next.workSeconds
            prefs[QUICK_REST_KEY] = next.restSeconds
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
        workSeconds = prefs[QUICK_WORK_KEY]?.takeIf { it in QuickStartSettings.WORK_RANGE } ?: QuickStartSettings.DEFAULT_WORK_SECONDS,
        restSeconds = prefs[QUICK_REST_KEY]?.takeIf { it in QuickStartSettings.REST_RANGE } ?: QuickStartSettings.DEFAULT_REST_SECONDS,
        countdownSeconds = prefs[QUICK_COUNTDOWN_KEY]?.takeIf { isValidCountdown(it) } ?: countdownOf(prefs),
    )

    companion object {
        const val COUNTDOWN_OFF = Workout.COUNTDOWN_OFF
        const val DEFAULT_COUNTDOWN_SECONDS = 5
        val COUNTDOWN_RANGE = Workout.COUNTDOWN_RANGE
        const val DEFAULT_SHOW_ROUNDS = true
        const val DEFAULT_COUNTDOWN_BEFORE_EACH_PHASE = false

        fun isValidCountdown(seconds: Int): Boolean = Workout.isValidCountdown(seconds)

        private val COUNTDOWN_KEY = intPreferencesKey("countdown_seconds")
        private val SHOW_ROUNDS_KEY = booleanPreferencesKey("show_rounds")
        private val COUNTDOWN_BEFORE_EACH_PHASE_KEY = booleanPreferencesKey("countdown_before_each_phase")
        private val QUICK_WORK_KEY = intPreferencesKey("quick_start_work_seconds")
        private val QUICK_REST_KEY = intPreferencesKey("quick_start_rest_seconds")
        private val QUICK_COUNTDOWN_KEY = intPreferencesKey("quick_start_countdown_seconds")
    }
}
