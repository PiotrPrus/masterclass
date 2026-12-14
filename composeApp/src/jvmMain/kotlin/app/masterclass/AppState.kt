package app.masterclass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.masterclass.data.Course
import app.masterclass.data.LessonRecord
import app.masterclass.data.Progress
import app.masterclass.data.ProgressStore
import app.masterclass.data.TestAttempt
import app.masterclass.data.XpEvent
import app.masterclass.data.today
import app.masterclass.game.Badge
import app.masterclass.game.Badges
import app.masterclass.game.Level
import app.masterclass.game.Levels
import app.masterclass.game.Xp
import app.masterclass.game.minutesOn
import app.masterclass.game.streak
import app.masterclass.model.Lesson
import app.masterclass.model.Module
import app.masterclass.model.Question
import java.time.LocalTime
import java.util.UUID

sealed interface Screen {
    data object Home : Screen
    data object CourseMap : Screen
    data class LessonView(val lessonId: String) : Screen
    data object Tests : Screen
    data class TestRun(val test: TestSpec) : Screen
    data object Glossary : Screen
    data object Stats : Screen
    data object Settings : Screen
}

/** A test ready to be taken. */
data class TestSpec(
    val kind: String, // checkpoint | weekly | blitz | practice
    val title: String,
    val subtitle: String,
    val questions: List<Question>,
    val moduleId: String? = null,
    val passPercent: Int = 70,
    val accent: String = "#7C5CFF",
)

data class Celebration(
    val title: String,
    val subtitle: String,
    val xp: Int,
    val levelUp: Level? = null,
    val badges: List<Badge> = emptyList(),
)

class AppState(val course: Course, val store: ProgressStore = ProgressStore(course.info.id)) {
    val info get() = course.info
    var progress by mutableStateOf(store.load())
        private set
    val levels: List<Level> = Levels.named(course.info.levels, course.lessons.size)
    var screen by mutableStateOf<Screen>(Screen.Home)
    private val backStack = ArrayDeque<Screen>()
    var celebration by mutableStateOf<Celebration?>(null)

    val moduleBadges: List<Badge> = course.modules.map {
        Badge("module_${it.id}", "${it.title}", "Complete all lessons of module ${it.number}", it.icon)
    }
    val allBadges get() = Badges.all(moduleBadges, levels.last().title)

    fun navigate(to: Screen, root: Boolean = false) {
        if (root) backStack.clear() else backStack.addLast(screen)
        screen = to
    }

    fun back() { screen = backStack.removeLastOrNull() ?: Screen.Home }

    // ---------- queries ----------
    val level get() = Levels.forXp(progress.totalXp, levels)
    fun isDone(lessonId: String) = lessonId in progress.lessons

    fun isUnlocked(lesson: Lesson): Boolean {
        if (progress.unlockAll) return true
        val i = course.indexOf(lesson.id)
        return i <= 0 || isDone(course.lessons[i - 1].id) || isDone(lesson.id)
    }

    fun nextLesson(): Lesson? = course.lessons.firstOrNull { !isDone(it.id) }

    fun moduleDone(m: Module) = m.lessons.isNotEmpty() && m.lessons.all { isDone(it.id) }
    fun moduleProgress(m: Module): Float =
        if (m.lessons.isEmpty()) 0f else m.lessons.count { isDone(it.id) }.toFloat() / m.lessons.size

    fun checkpointUnlocked(m: Module) = progress.unlockAll || moduleDone(m)
    fun bestCheckpoint(m: Module): TestAttempt? =
        progress.attempts.filter { it.kind == "checkpoint" && it.moduleId == m.id }.maxByOrNull { it.percent }

    /** Mastery 0..1 of a module: lessons done + quiz and checkpoint scores. */
    fun mastery(m: Module): Float {
        val lessonPart = moduleProgress(m)
        val quiz = m.lessons.mapNotNull { progress.lessons[it.id] }.filter { it.quizTotal > 0 }
        val quizPart = if (quiz.isEmpty()) 0f else quiz.sumOf { it.quizCorrect }.toFloat() / quiz.sumOf { it.quizTotal }
        val cp = bestCheckpoint(m)?.percent?.div(100f) ?: 0f
        return (lessonPart * 0.4f + quizPart * lessonPart * 0.2f + cp * 0.4f).coerceIn(0f, 1f)
    }

    fun learnedTermsCount() = course.glossary.count { isDone(it.lesson.id) }

    // ---------- mutations ----------
    private fun commit(newProgress: Progress, title: String? = null, subtitle: String = "", xpGained: Int = 0) {
        val beforeLevel = Levels.forXp(progress.totalXp, levels)
        val withBadges = awardBadges(newProgress)
        val newBadges = allBadges.filter { it.id in withBadges.badges && it.id !in progress.badges }
        progress = withBadges
        store.save(withBadges)
        val afterLevel = Levels.forXp(withBadges.totalXp, levels)
        val levelUp = afterLevel.takeIf { it.number > beforeLevel.number }
        if (title != null || levelUp != null || newBadges.isNotEmpty()) {
            if (title != null || celebration == null) {
                celebration = Celebration(
                    title = title ?: (if (levelUp != null) "Level up!" else "New badge!"),
                    subtitle = subtitle, xp = xpGained, levelUp = levelUp, badges = newBadges,
                )
            }
        }
    }

    private fun Progress.plusXp(amount: Int, reason: String) =
        if (amount <= 0) this else copy(xpEvents = xpEvents + XpEvent(today(), amount, reason))

    /** Daily goal bonus once per day when minutes goal is hit. */
    private fun Progress.withDailyGoal(): Progress {
        val d = today()
        val hit = minutesOn(d) >= dailyGoalMinutes || lessons.values.any { it.completedDay == d }
        val already = xpEvents.any { it.day == d && it.reason == "daily_goal" }
        return if (hit && !already) plusXp(Xp.DAILY_GOAL + minOf(streak() * 5, 50), "daily_goal") else this
    }

    fun completeLesson(lesson: Lesson, correct: Int, total: Int) {
        val first = !isDone(lesson.id)
        val gained = if (first) Xp.LESSON + correct * Xp.QUIZ_CORRECT else correct * 2
        val prev = progress.lessons[lesson.id]
        val record = LessonRecord(
            completedDay = prev?.completedDay ?: today(),
            quizCorrect = maxOf(prev?.quizCorrect ?: 0, correct),
            quizTotal = total,
            xp = (prev?.xp ?: 0) + gained,
        )
        val hour = LocalTime.now().hour
        var p = progress.copy(lessons = progress.lessons + (lesson.id to record))
            .plusXp(gained, "lesson:${lesson.id}")
        val beforeGoal = p.totalXp
        p = p.withDailyGoal()
        val bonus = p.totalXp - beforeGoal
        var flags = p.badges
        if (first && hour >= 22) flags = flags + ("night_owl" to System.currentTimeMillis())
        if (first && hour < 7) flags = flags + ("early_bird" to System.currentTimeMillis())
        p = p.copy(badges = flags)
        commit(
            p,
            title = if (first) "Lesson complete!" else "Lesson reviewed",
            subtitle = "${lesson.title} · quiz $correct/$total" + if (bonus > 0) " · daily goal bonus +$bonus" else "",
            xpGained = gained + bonus,
        )
    }

    /** Rewards an interactive exercise once. Returns XP awarded. */
    fun rewardExercise(key: String): Int {
        if (key in progress.exercises) return 0
        commit(progress.copy(exercises = progress.exercises + key).plusXp(Xp.EXERCISE, "exercise"))
        return Xp.EXERCISE
    }

    fun addStudyTime(seconds: Long) {
        if (seconds <= 0) return
        val d = today()
        val p = progress.copy(studySeconds = progress.studySeconds + (d to ((progress.studySeconds[d] ?: 0) + seconds)))
        val withGoal = p.withDailyGoal()
        if (withGoal.totalXp > p.totalXp) {
            commit(withGoal, "Daily goal reached!", "You studied ${p.dailyGoalMinutes} minutes today", withGoal.totalXp - p.totalXp)
        } else {
            progress = p
            store.save(p)
        }
    }

    fun recordTest(spec: TestSpec, correct: Int, wrongIds: List<String>) {
        val total = spec.questions.size
        val percent = if (total == 0) 0 else correct * 100 / total
        val passed = percent >= spec.passPercent
        val previous = progress.attempts.filter { it.kind == spec.kind && it.moduleId == spec.moduleId && spec.kind != "practice" }
        val xp = when (spec.kind) {
            "checkpoint" -> {
                val base = correct * Xp.CHECKPOINT_CORRECT +
                    (if (passed) Xp.CHECKPOINT_PASS else 0) + (if (percent == 100) Xp.CHECKPOINT_PERFECT else 0)
                val best = previous.maxOfOrNull { it.xp } ?: 0
                if (previous.isEmpty()) base else maxOf(base / 4, base - best).coerceAtLeast(0)
            }
            "weekly" -> {
                val doneThisWeek = previous.any { app.masterclass.game.weekKey(it.day) == app.masterclass.game.weekKey(today()) }
                val base = correct * Xp.WEEKLY_CORRECT + Xp.WEEKLY_DONE
                if (doneThisWeek) base / 4 else base
            }
            "blitz" -> {
                val todayCount = previous.count { it.day == today() }
                if (todayCount == 0) correct * Xp.BLITZ_CORRECT else correct
            }
            else -> correct * 3
        }
        val attempt = TestAttempt(
            id = UUID.randomUUID().toString(), kind = spec.kind, title = spec.title, moduleId = spec.moduleId,
            day = today(), timestamp = System.currentTimeMillis(), correct = correct, total = total, xp = xp,
            passed = passed, wrongQuestionIds = wrongIds,
        )
        val p = progress.copy(attempts = progress.attempts + attempt).plusXp(xp, "test:${spec.kind}").withDailyGoal()
        commit(p, title = if (passed) "Test passed!" else "Test finished", subtitle = "${spec.title} · $correct/$total ($percent%)", xpGained = p.totalXp - progress.totalXp)
    }

    fun toggleKnownTerm(term: String) {
        val k = progress.knownTerms
        commit(progress.copy(knownTerms = if (term in k) k - term else k + term))
    }

    fun toggleBookmark(lessonId: String) {
        val b = progress.bookmarks
        commit(progress.copy(bookmarks = if (lessonId in b) b - lessonId else b + lessonId))
    }

    fun saveNote(key: String, text: String) {
        progress = progress.copy(notes = progress.notes + (key to text))
        store.save(progress)
    }

    fun setUnlockAll(v: Boolean) = commit(progress.copy(unlockAll = v))
    fun setDailyGoal(min: Int) = commit(progress.copy(dailyGoalMinutes = min))
    fun setName(n: String) = commit(progress.copy(name = n))
    fun resetProgress() {
        progress = Progress(name = progress.name)
        store.save(progress)
    }

    // ---------- badges ----------
    private fun awardBadges(p: Progress): Progress {
        val now = System.currentTimeMillis()
        val earned = mutableSetOf<String>()
        val done = p.lessons.keys
        if (done.isNotEmpty()) earned += "first_lesson"
        val s = p.streak()
        if (s >= 3) earned += "streak_3"
        if (s >= 7) earned += "streak_7"
        if (s >= 30) earned += "streak_30"
        val cps = p.attempts.filter { it.kind == "checkpoint" }
        if (cps.any { it.passed }) earned += "first_checkpoint"
        if (cps.any { it.percent == 100 }) earned += "perfect_checkpoint"
        val weeklies = p.attempts.count { it.kind == "weekly" }
        if (weeklies >= 1) earned += "first_weekly"
        if (weeklies >= 4) earned += "weekly_4"
        if (p.attempts.any { it.kind == "blitz" && it.total > 0 && it.correct == it.total }) earned += "blitz_perfect"
        if (p.exercises.size >= 25) earned += "exercises_25"
        if (p.studySeconds.values.any { it >= 3600 }) earned += "marathon"
        val total = course.lessons.size
        if (total > 0 && done.size * 2 >= total) earned += "halfway"
        if (total > 0 && course.lessons.all { it.id in done }) earned += "graduate"
        course.modules.forEach { m -> if (m.lessons.isNotEmpty() && m.lessons.all { it.id in done }) earned += "module_${m.id}" }
        val add = earned.filter { it !in p.badges }.associateWith { now }
        return if (add.isEmpty()) p else p.copy(badges = p.badges + add)
    }

    // ---------- test builders ----------
    fun checkpointTest(m: Module) = TestSpec(
        kind = "checkpoint", title = m.checkpoint.title.ifBlank { "Checkpoint: ${m.title}" },
        subtitle = m.checkpoint.description.ifBlank { "Prove you've mastered ${m.title}" },
        questions = m.checkpoint.questions.shuffled(), moduleId = m.id, passPercent = m.checkpoint.passPercent,
        accent = m.color,
    )

    /** 15 questions: recent lessons weighted, previously missed questions boosted, plus checkpoint items. */
    fun weeklyTest(): TestSpec? {
        val doneLessons = course.lessons.filter { isDone(it.id) }
        if (doneLessons.isEmpty()) return null
        val weekAgo = today() - 7
        val recent = doneLessons.filter { (progress.lessons[it.id]?.completedDay ?: 0) >= weekAgo }
        val older = doneLessons - recent.toSet()
        val missed = progress.attempts.flatMap { it.wrongQuestionIds }.toSet()
            .mapNotNull { course.questionIndex[it]?.first }
            .filter { q -> doneLessons.any { l -> l.quiz.any { it.id == q.id } } || q.id.contains("-cp-") }
        val pool = LinkedHashSet<Question>()
        pool += missed.shuffled().take(4)
        pool += recent.flatMap { it.quiz }.shuffled().take(8)
        pool += older.flatMap { it.quiz }.shuffled().take(6)
        val doneModules = course.modules.filter { moduleDone(it) }
        pool += doneModules.flatMap { it.checkpoint.questions }.shuffled().take(4)
        if (pool.size < 15) pool += doneLessons.flatMap { it.quiz }.shuffled()
        val qs = pool.take(15).shuffled()
        return TestSpec(
            kind = "weekly", title = "Weekly Review",
            subtitle = "Spaced repetition across everything you've learned — with extra focus on what you missed before.",
            questions = qs, passPercent = 70, accent = "#FFB020",
        )
    }

    /** Jargon Blitz: pick the right definition for 10 terms. */
    fun blitzTest(): TestSpec? {
        val learned = course.glossary.filter { isDone(it.lesson.id) }
        val pool = learned.ifEmpty { course.glossary.filter { it.module == course.modules.firstOrNull() } }
        if (pool.size < 4) return null
        val all = course.glossary
        val qs = pool.shuffled().take(10).mapIndexed { i, e ->
            val distractors = all.filter { it.term.term != e.term.term }
                .sortedBy { if (it.module.id == e.module.id) 0 else 1 }.take(12).shuffled().take(3)
            val options = (distractors.map { it.term.definition } + e.term.definition).shuffled()
            Question(
                id = "blitz-$i-${e.term.term}", type = "single",
                question = "What does **${e.term.term}** mean?",
                options = options, answer = listOf(options.indexOf(e.term.definition)),
                explanation = "${e.term.term}: ${e.term.definition}  (from \"${e.lesson.title}\")",
            )
        }
        return TestSpec(
            kind = "blitz", title = "Jargon Blitz", subtitle = course.info.blitzSubtitle,
            questions = qs, passPercent = 70, accent = "#EC4899",
        )
    }

    /** Retake only the questions you got wrong anywhere. */
    fun mistakesTest(): TestSpec? {
        val lastWrong = progress.attempts.flatMap { it.wrongQuestionIds }.distinct()
            .mapNotNull { course.questionIndex[it]?.first }
        if (lastWrong.isEmpty()) return null
        return TestSpec(
            kind = "practice", title = "Mistakes Gym", subtitle = "Questions you missed before. Turn red into green.",
            questions = lastWrong.shuffled().take(15), accent = "#EF4444",
        )
    }
}
