package de.vexlano.nexround.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Runs `Dispatchers.Main` and [dataStoreScope] on one [dispatcher], so view models and their
 * DataStore settle on `advanceUntilIdle` without real threads.
 */
class MainDispatcherRule(val dispatcher: TestDispatcher = StandardTestDispatcher()) : TestWatcher() {

    /** Scope for test DataStores; cancelled after each test. */
    val dataStoreScope: CoroutineScope = CoroutineScope(dispatcher + SupervisorJob())

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        dataStoreScope.cancel()
        Dispatchers.resetMain()
    }
}
