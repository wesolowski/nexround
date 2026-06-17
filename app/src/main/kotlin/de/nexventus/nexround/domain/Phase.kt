package de.nexventus.nexround.domain

import java.util.UUID

enum class PhaseType { WORK, REST, PREP }

data class Phase(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val durationMs: Long,
    val type: PhaseType,
    val colorHex: String,
) {
    init {
        require(name.isNotBlank()) { "Phase name must not be blank" }
        require(durationMs >= MIN_DURATION_MS) {
            "Phase duration must be at least ${MIN_DURATION_MS}ms (got $durationMs)"
        }
        require(HEX_COLOR_REGEX.matches(colorHex)) {
            "colorHex must match #RRGGBB (got $colorHex)"
        }
    }

    val durationSeconds: Int get() = (durationMs / 1000).toInt()

    companion object {
        const val MIN_DURATION_MS = 1_000L
        private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
    }
}
