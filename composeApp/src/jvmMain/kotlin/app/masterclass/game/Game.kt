package app.masterclass.game

import app.masterclass.data.Progress
import app.masterclass.data.today
import java.time.LocalDate
import java.time.temporal.IsoFields

data class Level(val number: Int, val title: String, val minXp: Int, val emoji: String)

object Levels {
    val all = listOf(
        Level(1, "Curious Human", 0, "🌱"),
        Level(2, "Data Dabbler", 300, "🔍"),
        Level(3, "Pattern Spotter", 800, "🧩"),
        Level(4, "Gradient Descender", 1500, "⛰️"),
        Level(5, "Neuron Wrangler", 2500, "🧠"),
        Level(6, "Token Whisperer", 3800, "🔤"),
        Level(7, "Vector Voyager", 5400, "🧭"),
        Level(8, "Attention Seeker", 7300, "⚡"),
        Level(9, "Prompt Crafter", 9500, "✍️"),
        Level(10, "RAG Ranger", 12000, "📚"),
        Level(11, "Agent Architect", 15000, "🤖"),
        Level(12, "AI Hero", 18500, "🦸"),
    )

    /** Lesson count the default thresholds are tuned for (12 modules x 6 lessons). */
    private const val REFERENCE_LESSONS = 72

    /**
     * The default thresholds with a course's own titles (falls back to the default titles).
     * Thresholds scale with course size, so a short course can still reach the top level.
     */
    fun named(names: List<app.masterclass.model.LevelName>, lessonCount: Int = REFERENCE_LESSONS): List<Level> {
        val scale = if (lessonCount <= 0) 1.0 else minOf(1.0, lessonCount.toDouble() / REFERENCE_LESSONS)
        return all.mapIndexed { i, l ->
            val min = if (i == 0) 0 else maxOf(i * 50, (l.minXp * scale / 50).toInt() * 50)
            val base = l.copy(minXp = min)
            names.getOrNull(i)?.let { base.copy(title = it.title, emoji = it.emoji) } ?: base
        }
    }

    fun forXp(xp: Int, table: List<Level> = all): Level = table.last { xp >= it.minXp }
    fun next(level: Level, table: List<Level> = all): Level? = table.getOrNull(level.number)

    /** 0..1 progress towards next level. */
    fun fraction(xp: Int, table: List<Level> = all): Float {
        val l = forXp(xp, table)
        val n = next(l, table) ?: return 1f
        return ((xp - l.minXp).toFloat() / (n.minXp - l.minXp)).coerceIn(0f, 1f)
    }
}

object Xp {
    const val LESSON = 100
    const val QUIZ_CORRECT = 10
    const val EXERCISE = 10
    const val CHECKPOINT_CORRECT = 15
    const val CHECKPOINT_PASS = 100
    const val CHECKPOINT_PERFECT = 100
    const val WEEKLY_CORRECT = 10
    const val WEEKLY_DONE = 50
    const val BLITZ_CORRECT = 5
    const val DAILY_GOAL = 25
}

fun Progress.activeDays(): Set<Long> =
    xpEvents.map { it.day }.toSet() + studySeconds.filter { it.value >= 120 }.keys

/** Consecutive days with activity, ending today (or yesterday, if today not done yet). */
fun Progress.streak(): Int {
    val days = activeDays()
    var d = today()
    if (d !in days) d -= 1
    var n = 0
    while (d in days) { n++; d-- }
    return n
}

fun Progress.bestStreak(): Int {
    val days = activeDays().sorted()
    var best = 0; var cur = 0; var prev = Long.MIN_VALUE
    for (d in days) { cur = if (d == prev + 1) cur + 1 else 1; best = maxOf(best, cur); prev = d }
    return best
}

fun Progress.minutesOn(day: Long): Int = ((studySeconds[day] ?: 0L) / 60).toInt()
fun Progress.xpOn(day: Long): Int = xpEvents.filter { it.day == day }.sumOf { it.amount }
fun Progress.totalMinutes(): Int = (studySeconds.values.sum() / 60).toInt()

fun weekKey(day: Long): Int {
    val d = LocalDate.ofEpochDay(day)
    return d.get(IsoFields.WEEK_BASED_YEAR) * 100 + d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
}

fun Progress.weeklyDoneThisWeek(): Boolean =
    attempts.any { it.kind == "weekly" && weekKey(it.day) == weekKey(today()) }

fun Progress.lessonsThisWeek(): Int = lessons.values.count { weekKey(it.completedDay) == weekKey(today()) }

data class Badge(val id: String, val title: String, val description: String, val emoji: String)

object Badges {
    fun all(moduleBadges: List<Badge>, heroTitle: String = "Hero"): List<Badge> = listOf(
        Badge("first_lesson", "First Steps", "Complete your first lesson", "👣"),
        Badge("streak_3", "On a Roll", "Learn 3 days in a row", "🔥"),
        Badge("streak_7", "Week Warrior", "Learn 7 days in a row", "🗓️"),
        Badge("streak_30", "Unstoppable", "Learn 30 days in a row", "☄️"),
        Badge("first_checkpoint", "Checkpoint Cleared", "Pass your first module checkpoint", "🏁"),
        Badge("perfect_checkpoint", "Flawless", "Score 100% on a checkpoint", "💎"),
        Badge("first_weekly", "Weekly Ritual", "Complete a weekly review", "📅"),
        Badge("weekly_4", "Habit Formed", "Complete 4 weekly reviews", "🏆"),
        Badge("blitz_perfect", "Jargon Ninja", "Perfect score in Jargon Blitz", "🥷"),
        Badge("exercises_25", "Hands-on Learner", "Finish 25 interactive exercises", "🛠️"),
        Badge("marathon", "Deep Focus", "Study 60+ minutes in one day", "⏱️"),
        Badge("night_owl", "Night Owl", "Finish a lesson after 22:00", "🦉"),
        Badge("early_bird", "Early Bird", "Finish a lesson before 7:00", "🐦"),
        Badge("halfway", "Halfway Hero", "Complete half of all lessons", "⛳"),
        Badge("graduate", heroTitle, "Complete every lesson", "🎓"),
    ) + moduleBadges
}
