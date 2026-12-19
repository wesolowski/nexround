package de.vexlano.nexround.domain

/** How durations are shown to the user, the same on the timer screen, in the list and in the notification. */
object TimeFormat {

    /** [ms] in whole seconds, rounding a partial second up so zero only shows at the very end. */
    fun secondsRoundedUp(ms: Long): Long = (ms + 999) / 1000

    /** Formats [ms] as `m:ss`, rounding partial seconds up (see [secondsRoundedUp]). */
    fun clock(ms: Long): String {
        val totalSeconds = secondsRoundedUp(ms)
        return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
    }
}
