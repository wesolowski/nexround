package de.vexlano.nexround.ui

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationTest {

    @Test
    fun `starts on the quick start and leaves back to the system`() {
        val navigation = Navigation()

        assertEquals(Screen.QuickStart, navigation.current)
        assertFalse(navigation.canGoBack)
    }

    @Test
    fun `an opened screen is shown and back returns to the one below`() {
        val templates = Navigation().open(Screen.Templates)

        assertEquals(Screen.Templates, templates.current)
        assertTrue(templates.canGoBack)
        assertEquals(Screen.QuickStart, templates.back().current)
    }

    @Test
    fun `screens opened from the template list return to it`() {
        val templates = Navigation().open(Screen.Templates)

        listOf(Screen.Timer, Screen.Editor, Screen.Settings).forEach { screen ->
            assertEquals(Screen.Templates, templates.open(screen).back().current)
        }
    }

    @Test
    fun `screens opened from the quick start return to it`() {
        listOf(Screen.Timer, Screen.Editor, Screen.Settings).forEach { screen ->
            assertEquals(Screen.QuickStart, Navigation().open(screen).back().current)
        }
    }

    @Test
    fun `opening the shown screen again changes nothing`() {
        val timer = Navigation().open(Screen.Timer)

        assertEquals(timer, timer.open(Screen.Timer))
    }

    @Test
    fun `back on the quick start stays there`() {
        assertEquals(Navigation(), Navigation().back())
    }

    @Test
    fun `a back stack must start with the quick start`() {
        assertFailsWith<IllegalArgumentException> { Navigation(listOf(Screen.Templates)) }
        assertFailsWith<IllegalArgumentException> { Navigation(emptyList()) }
    }
}
