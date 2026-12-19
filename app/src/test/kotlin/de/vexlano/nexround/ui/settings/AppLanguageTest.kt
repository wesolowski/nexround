package de.vexlano.nexround.ui.settings

import org.junit.Test
import kotlin.test.assertEquals

class AppLanguageTest {

    @Test
    fun `options are system language, English and German in this order`() {
        assertEquals(listOf(AppLanguage.SYSTEM, AppLanguage.ENGLISH, AppLanguage.GERMAN), AppLanguage.entries)
    }

    @Test
    fun `system language sets no app language`() {
        assertEquals("", AppLanguage.SYSTEM.tag)
        assertEquals("en", AppLanguage.ENGLISH.tag)
        assertEquals("de", AppLanguage.GERMAN.tag)
    }

    @Test
    fun `no stored app language means system language`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTags(""))
    }

    @Test
    fun `stored tags map to their choice, regions included`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTags("en"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromTags("de"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromTags("de-AT"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTags("en-US,de"))
    }

    @Test
    fun `every choice reads back from its own tag`() {
        AppLanguage.entries.forEach { assertEquals(it, AppLanguage.fromTags(it.tag)) }
    }

    @Test
    fun `unsupported language falls back to system language`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTags("fr-FR"))
    }
}
