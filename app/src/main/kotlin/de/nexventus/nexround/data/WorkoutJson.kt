package de.nexventus.nexround.data

import de.nexventus.nexround.domain.Workout
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** JSON encoding of stored workouts. */
object WorkoutJson {

    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(WorkoutDto.serializer())

    fun encode(workouts: List<Workout>): String = json.encodeToString(serializer, workouts.map { it.toDto() })

    /** Decodes [text]; missing, corrupt or invalid data yields an empty list. */
    fun decode(text: String?): List<Workout> {
        if (text.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(serializer, text).map { it.toDomain() }
        } catch (e: IllegalArgumentException) {
            emptyList()
        }
    }
}
