package de.vexlano.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException

/** A store whose reads and writes all fail with [error], like a damaged or inaccessible file. */
class UnreadableDataStore(private val error: Throwable = IOException("unreadable")) : DataStore<Preferences> {

    override val data: Flow<Preferences> = flow { throw error }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = throw error
}
