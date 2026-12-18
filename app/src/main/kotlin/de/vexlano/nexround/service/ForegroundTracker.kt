package de.vexlano.nexround.service

/**
 * Remembers whether the service is in the foreground, so it is promoted at most once per
 * start: Android 12+ checks the app state again on every further promotion and may refuse it.
 */
class ForegroundTracker {

    var isForeground: Boolean = false
        private set

    /**
     * Runs [promote] unless the service is already in the foreground. [promote] returns `false`
     * when the system refused it; the result tells whether the service is in the foreground.
     */
    fun promoteOnce(promote: () -> Boolean): Boolean {
        if (!isForeground) isForeground = promote()
        return isForeground
    }

    /** Records that the service left the foreground, so the next promotion runs again. */
    fun left() {
        isForeground = false
    }
}
