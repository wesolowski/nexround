package de.nexventus.nexround.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/** Single app-wide preferences store shared by the repositories. */
val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexround")
