package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Workout
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * JSON encoding of stored workouts. Stored data is handled element by element so
 * that one invalid workout never hides or deletes the valid ones.
 */
object WorkoutJson {

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(workouts: List<Workout>): String = json.encodeToString(ListSerializer(WorkoutDto.serializer()), workouts.map { it.toDto() })

    /** Decodes [text], skipping invalid elements; data that is not a JSON array yields an empty list. */
    fun decode(text: String?): List<Workout> = parseArray(text).orEmpty().mapNotNull { toWorkout(it) }

    /** Parses [text] as a JSON array. Missing data is an empty array; non-array data yields `null`. */
    fun parseArray(text: String?): JsonArray? {
        if (text.isNullOrBlank()) return JsonArray(emptyList())
        return runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonArray
    }

    /** Replaces the element with the id of [workout] or appends it; all other elements stay unchanged. */
    fun upsert(array: JsonArray, workout: Workout): JsonArray {
        val element = json.encodeToJsonElement(WorkoutDto.serializer(), workout.toDto())
        return if (array.any { idOf(it) == workout.id }) {
            JsonArray(array.map { if (idOf(it) == workout.id) element else it })
        } else {
            JsonArray(array + element)
        }
    }

    /** Puts [workouts] in front of the elements of [array], which stay unchanged. */
    fun prepend(array: JsonArray, workouts: List<Workout>): JsonArray = JsonArray(workouts.map { json.encodeToJsonElement(WorkoutDto.serializer(), it.toDto()) } + array)

    /** Removes elements with [id]; all other elements stay unchanged. */
    fun remove(array: JsonArray, id: String): JsonArray = JsonArray(array.filterNot { idOf(it) == id })

    /** Reads the raw `id` of a stored element without validating the rest of it. */
    fun idOf(element: JsonElement): String? = ((element as? JsonObject)?.get("id") as? JsonPrimitive)?.contentOrNull

    private fun toWorkout(element: JsonElement): Workout? = runCatching { json.decodeFromJsonElement(WorkoutDto.serializer(), element).toDomain() }.getOrNull()
}
