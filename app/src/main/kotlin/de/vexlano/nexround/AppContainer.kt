package de.vexlano.nexround

import android.content.Context
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.TimerSnapshotRepository
import de.vexlano.nexround.data.WorkoutRepository
import de.vexlano.nexround.data.appDataStore
import de.vexlano.nexround.data.timerSnapshotDataStore

/** The app-wide repositories, created once on first use; view models and the timer service receive them from here. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val workoutRepository: WorkoutRepository by lazy { WorkoutRepository(appContext.appDataStore) }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext.appDataStore) }

    val timerSnapshotRepository: TimerSnapshotRepository by lazy { TimerSnapshotRepository(appContext.timerSnapshotDataStore) }
}
