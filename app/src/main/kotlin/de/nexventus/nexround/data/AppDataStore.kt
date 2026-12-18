package de.nexventus.nexround.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Single app-wide preferences store shared by the repositories.
 * A corrupt store file is deliberately replaced with empty preferences: the app stays
 * usable at the cost of losing saved workouts and settings.
 */
val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nexround",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
