package de.vexlano.nexround.ui

import android.content.Context
import de.vexlano.nexround.R
import de.vexlano.nexround.data.BuiltInWorkouts
import de.vexlano.nexround.domain.Workout

/** Names of the delivered templates as string resources, looked up by their [Workout.nameKey]. */
object BuiltInNames {

    private val names: Map<String, Int> = mapOf(
        BuiltInWorkouts.BOXING_KEY to R.string.workout_name_boxing,
        BuiltInWorkouts.HIIT_KEY to R.string.workout_name_hiit,
    )

    /** Looks up names in the resources of [context]; an unknown key gives `null`. */
    fun resolver(context: Context): (String) -> String? = { key -> names[key]?.let(context::getString) }
}
