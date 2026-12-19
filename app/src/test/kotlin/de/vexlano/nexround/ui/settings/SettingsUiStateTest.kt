package de.vexlano.nexround.ui.settings

import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.TimerTextSize
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsUiStateTest {

    @Test
    fun `countdown options are off and five to thirty seconds in steps of five`() {
        assertEquals(listOf(0, 5, 10, 15, 20, 25, 30), SettingsUiState.COUNTDOWN_OPTIONS)
    }

    @Test
    fun `every countdown option can be stored`() {
        assertTrue(SettingsUiState.COUNTDOWN_OPTIONS.all { SettingsRepository.isValidCountdown(it) })
    }

    @Test
    fun `timer text size defaults to normal`() {
        assertEquals(TimerTextSize.NORMAL, SettingsUiState(countdownSeconds = 5).timerTextSize)
    }
}
