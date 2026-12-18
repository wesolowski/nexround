package de.vexlano.nexround.ui.quickstart

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.vexlano.nexround.data.QuickStartSettings
import de.vexlano.nexround.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuickStartStateHolderTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val repository by lazy {
        SettingsRepository(PreferenceDataStoreFactory.create { folder.newFile("test.preferences_pb").also { it.delete() } })
    }

    private fun withHolder(block: suspend (QuickStartStateHolder) -> Unit) = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            val holder = QuickStartStateHolder(repository, scope)
            withTimeout(TIMEOUT_MS) { holder.state.first { it != null } }
            block(holder)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `workout is null until the values are loaded`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            assertNull(QuickStartStateHolder(repository, scope).workout())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `workout right after a step uses the new values`() = withHolder { holder ->
        holder.stepWork(1)
        holder.stepRest(-4)

        val workout = holder.workout()!!

        assertEquals(listOf(195_000L), workout.phases.map { it.durationMs })
    }

    @Test
    fun `workout right after picking a countdown uses it`() = withHolder { holder ->
        holder.setCountdown(10)

        assertEquals(10, holder.workout()!!.countdownSeconds)
    }

    @Test
    fun `invalid countdown is ignored`() = withHolder { holder ->
        holder.setCountdown(3)

        assertEquals(QuickStartSettings(), holder.state.value)
    }

    @Test
    fun `changes are stored`() = withHolder { holder ->
        holder.stepWork(2)
        holder.stepRest(1)
        holder.setCountdown(0)

        val expected = QuickStartSettings(workSeconds = 210, restSeconds = 75, countdownSeconds = 0)
        assertEquals(expected, withTimeout(TIMEOUT_MS) { repository.quickStart.first { it == expected } })
        assertEquals(expected, holder.state.value)
    }

    @Test
    fun `countdown picked equal to the default is stored as the own choice`() = withHolder { holder ->
        holder.setCountdown(SettingsRepository.DEFAULT_COUNTDOWN_SECONDS)
        holder.stepWork(1)
        withTimeout(TIMEOUT_MS) { repository.quickStart.first { it.workSeconds == 195 } }

        repository.setCountdownSeconds(20)

        assertEquals(SettingsRepository.DEFAULT_COUNTDOWN_SECONDS, repository.quickStart.first().countdownSeconds)
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
