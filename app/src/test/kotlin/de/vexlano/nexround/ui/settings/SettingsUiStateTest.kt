package de.vexlano.nexround.ui.settings

import de.vexlano.nexround.data.TimerTextSize
import org.junit.Test
import kotlin.test.assertEquals

class SettingsUiStateTest {

    @Test
    fun `timer text size defaults to normal`() {
        assertEquals(TimerTextSize.NORMAL, SettingsUiState(countdownSeconds = 5).timerTextSize)
    }

    @Test
    fun `countdown cue volume defaults to fifty percent`() {
        assertEquals(50, SettingsUiState(countdownSeconds = 5).countdownCueVolumePercent)
    }

    @Test
    fun `countdown cue volume slider offers zero to hundred percent in steps of ten`() {
        assertEquals(9, SettingsUiState.CUE_VOLUME_SLIDER_STEPS)
    }

    @Test
    fun `app language defaults to the system language`() {
        assertEquals(AppLanguage.SYSTEM, SettingsUiState(countdownSeconds = 5).language)
    }
}
