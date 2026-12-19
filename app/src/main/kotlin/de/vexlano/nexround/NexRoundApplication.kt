package de.vexlano.nexround

import android.app.Application
import android.content.Context

/** Holds the [AppContainer] for the lifetime of the process. */
class NexRoundApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }
}

/** The [AppContainer] of the running app. */
val Context.appContainer: AppContainer get() = (applicationContext as NexRoundApplication).container
