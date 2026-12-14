package app.masterclass.model

import kotlinx.serialization.Serializable

/** One entry of `courses/catalog.json`: everything the app needs to present a course. */
@Serializable
data class CourseInfo(
    val id: String,
    val title: String,
    /** 2-4 letters for the logo tile, e.g. "AI", "BLE". */
    val short: String,
    val subtitle: String = "",
    val description: String = "",
    val icon: String = "📘",
    val color: String = "#7C5CFF",
    val color2: String = "#22D3EE",
    /** Shown on the Today screen for a learner with no lessons yet. */
    val welcome: String = "",
    /** Shown on the Today screen once the learner has started. */
    val keepGoing: String = "",
    val glossaryTitle: String = "Speak the language",
    val blitzSubtitle: String = "10 rapid-fire terms.",
    /** 12 level titles with emoji, lowest first. XP thresholds are shared by all courses. */
    val levels: List<LevelName> = emptyList(),
    val tags: List<String> = emptyList(),
)

@Serializable
data class LevelName(val title: String, val emoji: String)
