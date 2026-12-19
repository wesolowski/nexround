package de.vexlano.nexround.ui

import android.content.Context
import androidx.core.content.ContextCompat
import de.vexlano.nexround.R
import de.vexlano.nexround.data.BuiltInWorkouts
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Names of the delivered templates as string resources, looked up by their [Workout.nameKey]. */
object BuiltInNames {

    private val names: Map<String, Int> = mapOf(
        BuiltInWorkouts.BOXING_KEY to R.string.workout_name_boxing,
        BuiltInWorkouts.HIIT_KEY to R.string.workout_name_hiit,
    )

    /** Looks up names in the resources of [context] in the app language at the time of this call; an unknown key gives `null`. */
    fun resolver(context: Context): (String) -> String? = from(ContextCompat.getContextForLanguage(context)::getString)

    /** Looks up names through [getString] by their string resource id; an unknown key gives `null`. */
    fun from(getString: (Int) -> String): (String) -> String? = { key -> names[key]?.let(getString) }

    /** Creates one resolver per value of [language] with [create], so lookups between two language changes reuse it. */
    fun perLanguage(language: Flow<String>, create: () -> (String) -> String?): Flow<(String) -> String?> = language.map { create() }
}
