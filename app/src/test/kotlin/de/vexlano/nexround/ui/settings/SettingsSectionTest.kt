package de.vexlano.nexround.ui.settings

import org.junit.Test
import kotlin.test.assertEquals

class SettingsSectionTest {

    @Test
    fun `sections appear as display, sounds, language, new workouts`() {
        assertEquals(
            listOf(SettingsSection.DISPLAY, SettingsSection.SOUNDS, SettingsSection.LANGUAGE, SettingsSection.NEW_WORKOUTS),
            SettingsSection.entries,
        )
    }

    @Test
    fun `default start countdown section comes last`() {
        assertEquals(SettingsSection.NEW_WORKOUTS, SettingsSection.entries.last())
    }
}
