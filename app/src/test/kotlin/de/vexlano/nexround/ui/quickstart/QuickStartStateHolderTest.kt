package de.vexlano.nexround.ui.quickstart

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.domain.QuickStartSettings
import de.vexlano.nexround.domain.Workout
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
        holder.stepPhase(0, 1)
        holder.stepPhase(1, -12)

        val workout = holder.workout()!!

        assertEquals(listOf(185_000L), workout.phases.map { it.durationMs })
    }

    @Test
    fun `added and removed phases apply right away`() = withHolder { holder ->
        holder.addPhase()
        holder.addPhase()
        holder.stepPhase(3, 6)
        holder.removePhase(0)

        assertEquals(listOf(60_000L, 30_000L, 60_000L), holder.workout()!!.phases.map { it.durationMs })
    }

    @Test
    fun `no workout while every phase is zero`() = withHolder { holder ->
        holder.removePhase(0)
        holder.stepPhase(0, -12)

        assertNull(holder.workout())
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
        holder.stepPhase(0, 2)
        holder.stepPhase(1, 1)
        holder.addPhase()
        holder.setCountdown(0)

        val expected = QuickStartSettings(phaseSeconds = listOf(190, 65, 30), countdownSeconds = 0)
        assertEquals(expected, withTimeout(TIMEOUT_MS) { repository.quickStart.first { it == expected } })
        assertEquals(expected, holder.state.value)
    }

    @Test
    fun `countdown picked equal to the default is stored as the own choice`() = withHolder { holder ->
        holder.setCountdown(Workout.DEFAULT_COUNTDOWN_SECONDS)
        holder.stepPhase(0, 1)
        withTimeout(TIMEOUT_MS) { repository.quickStart.first { it.phaseSeconds.first() == 185 } }

        repository.setCountdownSeconds(20)

        assertEquals(Workout.DEFAULT_COUNTDOWN_SECONDS, repository.quickStart.first().countdownSeconds)
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
