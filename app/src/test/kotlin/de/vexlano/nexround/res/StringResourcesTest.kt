package de.vexlano.nexround.res

import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StringResourcesTest {

    private val english = texts(File("src/main/res/values/strings.xml"))
    private val german = texts(File("src/main/res/values-de/strings.xml"))

    @Test
    fun `every translatable text has a German translation and nothing more`() {
        assertEquals(english.keys, german.keys)
    }

    @Test
    fun `translations use the same placeholders as the English text`() {
        english.forEach { (key, text) ->
            assertEquals(placeholders(text), placeholders(german.getValue(key)), key)
        }
    }

    @Test
    fun `countdown hint takes the cue seconds instead of a fixed number`() {
        listOf(english, german).forEach { texts ->
            val hint = texts.filterKeys { it.startsWith("settings_countdown_before_each_phase_hint") }
            assertTrue(hint.isNotEmpty())
            assertTrue(hint.values.all { "%1\$d" in it }, hint.toString())
        }
    }

    @Test
    fun `built-in template names are translated`() {
        assertEquals("Boxing", english["workout_name_boxing"])
        assertEquals("Boxen", german["workout_name_boxing"])
    }

    private fun placeholders(text: String): List<String> = PLACEHOLDER.findAll(text).map { it.value }.sorted().toList()

    private fun texts(file: File): Map<String, String> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val strings = root.elements("string")
            .filter { it.getAttribute("translatable") != "false" }
            .associate { it.getAttribute("name") to it.textContent }
        val plurals = root.elements("plurals").flatMap { plural ->
            plural.elements("item").map { "${plural.getAttribute("name")}#${it.getAttribute("quantity")}" to it.textContent }
        }
        return strings + plurals
    }

    private fun Element.elements(tag: String): List<Element> = getElementsByTagName(tag).let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }

    private companion object {
        val PLACEHOLDER = Regex("%(\\d+\\$)?[ds%]")
    }
}
