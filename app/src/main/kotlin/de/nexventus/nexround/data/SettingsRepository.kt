package de.nexventus.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** User settings. */
class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    /** Start countdown in seconds: [COUNTDOWN_OFF] or a value in [COUNTDOWN_RANGE]. */
    val countdownSeconds: Flow<Int> = dataStore.data.map { prefs ->
        prefs[COUNTDOWN_KEY]?.takeIf { isValidCountdown(it) } ?: DEFAULT_COUNTDOWN_SECONDS
    }

    suspend fun setCountdownSeconds(seconds: Int) {
        require(isValidCountdown(seconds)) {
            "Countdown must be $COUNTDOWN_OFF or within $COUNTDOWN_RANGE (got $seconds)"
        }
        dataStore.edit { it[COUNTDOWN_KEY] = seconds }
    }

    companion object {
        const val COUNTDOWN_OFF = 0
        const val DEFAULT_COUNTDOWN_SECONDS = 5
        val COUNTDOWN_RANGE = 5..30

        fun isValidCountdown(seconds: Int): Boolean = seconds == COUNTDOWN_OFF || seconds in COUNTDOWN_RANGE

        private val COUNTDOWN_KEY = intPreferencesKey("countdown_seconds")
    }
}
