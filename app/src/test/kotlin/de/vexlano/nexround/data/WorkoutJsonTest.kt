package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutJsonTest {

    private val custom = Workout(
        id = "w-1",
        name = "Mein Training",
        phases = listOf(
            Phase(id = "p-1", name = "Aufwärmen", durationMs = 60_000, type = PhaseType.WORK),
            Phase(id = "p-2", name = "Belastung", durationMs = 30_000, type = PhaseType.WORK),
            Phase(id = "p-3", name = "Pause", durationMs = 15_000, type = PhaseType.REST),
        ),
    )

    private val endless = Workout(
        id = "w-2",
        name = "Endlos",
        phases = listOf(
            Phase(id = "p-4", name = "Runde", durationMs = 120_000, type = PhaseType.WORK),
            Phase(id = "p-5", name = "Pause", durationMs = 45_000, type = PhaseType.REST),
        ),
    )

    @Test
    fun `workout survives dto round trip`() {
        assertEquals(custom, custom.toDto().toDomain())
        assertEquals(endless, endless.toDto().toDomain())
    }

    @Test
    fun `workouts survive json round trip including phase order`() {
        val decoded = WorkoutJson.decode(WorkoutJson.encode(listOf(custom, endless)))

        assertEquals(listOf(custom, endless), decoded)
        assertEquals(listOf("p-1", "p-2", "p-3"), decoded[0].phases.map { it.id })
    }

    @Test
    fun `name key survives round trip`() {
        val template = custom.copy(nameKey = "boxing")

        assertEquals(listOf(template), WorkoutJson.decode(WorkoutJson.encode(listOf(template))))
    }

    @Test
    fun `workout stored with the old built in flag loads without a name key`() {
        val json = WorkoutJson.encode(listOf(custom)).replace("\"phases\"", "\"isBuiltIn\":true,\"phases\"")

        assertTrue(json.contains("isBuiltIn"))
        assertEquals(listOf(custom), WorkoutJson.decode(json))
    }

    @Test
    fun `prepend puts workouts first and keeps stored elements unchanged`() {
        val stored = requireNotNull(WorkoutJson.parseArray("""[{"id":"bad"}]"""))

        val array = WorkoutJson.prepend(stored, listOf(custom))

        assertEquals(listOf(custom.id, "bad"), array.map { WorkoutJson.idOf(it) })
        assertEquals(listOf(custom), WorkoutJson.decode(array.toString()))
    }

    @Test
    fun `workout stored with phase colours still loads completely`() {
        val json = """[{"id":"w-2","name":"Endlos","phases":[""" +
            """{"id":"p-4","name":"Runde","durationMs":120000,"type":"WORK","colorHex":"#E53935"},""" +
            """{"id":"p-5","name":"Pause","durationMs":45000,"type":"REST","colorHex":"#43A047"}""" +
            """],"rounds":null,"isBuiltIn":false}]"""

        assertEquals(listOf(endless), WorkoutJson.decode(json))
    }

    @Test
    fun `saved workouts carry no phase colour`() {
        assertFalse(WorkoutJson.encode(listOf(custom)).contains("colorHex"))
    }

    @Test
    fun `missing data decodes to empty list`() {
        assertEquals(emptyList(), WorkoutJson.decode(null))
        assertEquals(emptyList(), WorkoutJson.decode(""))
    }

    @Test
    fun `corrupt json decodes to empty list`() {
        assertEquals(emptyList(), WorkoutJson.decode("{not json"))
        assertEquals(emptyList(), WorkoutJson.decode("""{"name":"x"}"""))
    }

    @Test
    fun `json violating domain rules decodes to empty list`() {
        val json = """[{"id":"w","name":"x","phases":[],"rounds":1,"isBuiltIn":false}]"""

        assertEquals(emptyList(), WorkoutJson.decode(json))
    }

    private val invalidElement = """{"id":"bad","name":"x","phases":[],"rounds":1}"""

    private fun storedWithInvalid(): String {
        val valid = WorkoutJson.encode(listOf(custom)).removeSurrounding("[", "]")
        return "[$valid,$invalidElement]"
    }

    @Test
    fun `invalid element is skipped and valid ones survive`() {
        assertEquals(listOf(custom), WorkoutJson.decode(storedWithInvalid()))
    }

    @Test
    fun `parse array returns null only for non blank non array data`() {
        assertEquals(0, WorkoutJson.parseArray(null)?.size)
        assertEquals(0, WorkoutJson.parseArray("")?.size)
        assertEquals(null, WorkoutJson.parseArray("{broken"))
        assertEquals(null, WorkoutJson.parseArray("""{"id":"x"}"""))
    }

    @Test
    fun `upsert appends new and replaces matching id while keeping invalid elements`() {
        val array = requireNotNull(WorkoutJson.parseArray(storedWithInvalid()))
        val renamed = custom.copy(name = "Neu")

        val replaced = WorkoutJson.upsert(array, renamed)
        val appended = WorkoutJson.upsert(array, endless)

        assertEquals(listOf(renamed), WorkoutJson.decode(replaced.toString()))
        assertEquals(listOf("w-1", "bad"), replaced.map { WorkoutJson.idOf(it) })
        assertEquals(listOf(custom, endless), WorkoutJson.decode(appended.toString()))
        assertEquals(listOf("w-1", "bad", "w-2"), appended.map { WorkoutJson.idOf(it) })
    }

    @Test
    fun `remove drops only the matching id and keeps invalid elements`() {
        val array = requireNotNull(WorkoutJson.parseArray(storedWithInvalid()))

        val removed = WorkoutJson.remove(array, "w-1")

        assertEquals(listOf("bad"), removed.map { WorkoutJson.idOf(it) })
    }

    @Test
    fun `workout stored with a number of rounds loads as endless and is saved without it`() {
        listOf("8", "0", "5000", "null").forEach { rounds ->
            val json = """[{"id":"w","name":"x","phases":[{"id":"p","name":"A","durationMs":5000,"type":"WORK"}],"rounds":$rounds}]"""

            val workout = WorkoutJson.decode(json).single()

            assertEquals("w", workout.id)
            assertFalse(WorkoutJson.encode(listOf(workout)).contains("rounds"), "rounds $rounds")
        }
    }

    @Test
    fun `stored PREP phase loads as a work phase`() {
        val json = """[{"id":"w","name":"x","phases":[{"id":"p","name":"Warm-up","durationMs":5000,"type":"PREP"},{"id":"q","name":"B","durationMs":5000,"type":"REST"}]}]"""

        val workout = WorkoutJson.decode(json).single()

        assertEquals(listOf(PhaseType.WORK, PhaseType.REST), workout.phases.map { it.type })
        assertEquals("Warm-up", workout.phases[0].name)
    }

    @Test
    fun `unknown phase type decodes to empty list`() {
        val json = """[{"id":"w","name":"x","phases":[{"id":"p","name":"A","durationMs":5000,"type":"JUMP","colorHex":"#FF0000"}],"rounds":1}]"""

        assertEquals(emptyList(), WorkoutJson.decode(json))
    }

    @Test
    fun `countdown survives json round trip`() {
        val withCountdown = endless.copy(countdownSeconds = 15)

        assertEquals(listOf(withCountdown), WorkoutJson.decode(WorkoutJson.encode(listOf(withCountdown))))
    }

    @Test
    fun `stored workout without countdown loads and follows the default`() {
        val json = """[{"id":"w","name":"Alt","phases":[{"id":"p","name":"A","durationMs":5000,"type":"WORK","colorHex":"#FF0000"}],"rounds":null,"isBuiltIn":false}]"""

        val workout = WorkoutJson.decode(json).single()

        assertEquals("Alt", workout.name)
        assertEquals(null, workout.countdownSeconds)
    }

    @Test
    fun `unnamed workout survives json round trip`() {
        val unnamed = endless.copy(name = "")

        assertEquals(listOf(unnamed), WorkoutJson.decode(WorkoutJson.encode(listOf(unnamed))))
    }

    @Test
    fun `stored workout with an invalid countdown loads with the default countdown`() {
        val json = """[{"id":"w","name":"x","phases":[{"id":"p","name":"A","durationMs":5000,"type":"WORK","colorHex":"#FF0000"}],"countdownSeconds":3}]"""

        val workouts = WorkoutJson.decode(json)

        assertEquals(listOf("w"), workouts.map { it.id })
        assertNull(workouts.single().countdownSeconds)
    }
}
