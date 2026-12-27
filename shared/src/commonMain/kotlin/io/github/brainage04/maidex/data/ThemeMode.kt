package io.github.brainage04.maidex.data

/** App colour theme chosen in Settings; [SYSTEM] follows the system theme. */
enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        val DEFAULT = SYSTEM

        fun fromStored(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}
