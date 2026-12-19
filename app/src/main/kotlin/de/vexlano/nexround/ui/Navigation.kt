package de.vexlano.nexround.ui

/** A screen of the app; exactly one is shown at a time. */
sealed interface Screen {
    /** The start screen and the bottom of every back stack. */
    data object QuickStart : Screen

    data object Templates : Screen

    data object Settings : Screen

    data object Editor : Screen

    data object Timer : Screen
}

/**
 * The back stack of [screens]; the last one is shown. The stack never gets empty: the
 * [Screen.QuickStart] at its bottom is left by the system, not by the app.
 */
data class Navigation(val screens: List<Screen> = listOf(Screen.QuickStart)) {

    init {
        require(screens.firstOrNull() == Screen.QuickStart) { "The back stack starts with the quick start" }
    }

    /** The screen that is shown. */
    val current: Screen get() = screens.last()

    /** Back returns to an earlier screen of the app instead of leaving it. */
    val canGoBack: Boolean get() = screens.size > 1

    /** Shows [screen] on top of the current one; opening the screen that is already shown changes nothing. */
    fun open(screen: Screen): Navigation = if (current == screen) this else Navigation(screens + screen)

    /** Returns to the previous screen; the quick start stays when it is the only one. */
    fun back(): Navigation = if (canGoBack) Navigation(screens.dropLast(1)) else this
}
