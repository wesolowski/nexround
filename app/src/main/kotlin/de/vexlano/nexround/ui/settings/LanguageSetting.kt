package de.vexlano.nexround.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** The app language the system keeps for this app. */
interface LanguageSetting {

    /** The language the system currently holds, which may change in the phone's per-app settings. */
    fun current(): AppLanguage

    /** Switches the app to [choice] at once; [AppLanguage.SYSTEM] follows the phone again. */
    fun apply(choice: AppLanguage)
}

/** Keeps the app language through [AppCompatDelegate], which stores it across restarts. */
object AppCompatLanguageSetting : LanguageSetting {

    override fun current(): AppLanguage = AppLanguage.fromTags(AppCompatDelegate.getApplicationLocales().toLanguageTags())

    override fun apply(choice: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(choice.tag))
    }
}
