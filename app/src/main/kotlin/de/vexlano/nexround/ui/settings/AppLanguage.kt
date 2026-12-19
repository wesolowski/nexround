package de.vexlano.nexround.ui.settings

/** Language choices of the settings screen; [tag] is the BCP 47 tag set as app language, empty for the system language. */
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    GERMAN("de"),
    ;

    companion object {

        /** The choice matching the first of the comma separated app language [tags]; an empty or unsupported list means [SYSTEM]. */
        fun fromTags(tags: String): AppLanguage {
            val language = tags.substringBefore(',').substringBefore('-').trim()
            return entries.firstOrNull { it != SYSTEM && it.tag.equals(language, ignoreCase = true) } ?: SYSTEM
        }
    }
}
