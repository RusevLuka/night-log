package com.rusevluka.nightlog.domain

enum class SleepTag(
    val label: String,
    val isPositive: Boolean? = null
) {
    REFRESHED("Refreshed", true),
    DEEP_SLEEP("Deep Sleep", true),
    EXERCISE("Exercise", true),
    DREAMING("Vivid Dreams", null),
    NAP("Nap", null),
    WOKE_UP("Woke Up at Night", false),
    HARD_TO_SLEEP("Hard to Fall Asleep", false),
    CAFFEINE("Late Caffeine", false),
    LATE_SCREEN("Late Screen", false),
    STRESS("Stressed", false);

    companion object {
        fun parseCsv(csv: String): List<SleepTag> {
            if (csv.isBlank()) return emptyList()
            return csv.split(",")
                .mapNotNull { raw ->
                    val token = raw.trim()
                    entries.firstOrNull { it.name == token }
                }
                .distinct()
        }

        fun toCsv(tags: Collection<SleepTag>): String {
            return tags.distinct().joinToString(",") { it.name }
        }
    }
}
