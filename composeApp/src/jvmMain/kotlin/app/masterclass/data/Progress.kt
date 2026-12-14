package app.masterclass.data

import kotlinx.serialization.Serializable
import java.io.File
import java.time.LocalDate

@Serializable
data class LessonRecord(
    val completedDay: Long,
    val quizCorrect: Int = 0,
    val quizTotal: Int = 0,
    val xp: Int = 0,
)

@Serializable
data class TestAttempt(
    val id: String,
    /** checkpoint | weekly | blitz | practice */
    val kind: String,
    val title: String,
    val moduleId: String? = null,
    val day: Long,
    val timestamp: Long,
    val correct: Int,
    val total: Int,
    val xp: Int,
    val passed: Boolean = true,
    val wrongQuestionIds: List<String> = emptyList(),
) {
    val percent: Int get() = if (total == 0) 0 else (correct * 100 / total)
}

@Serializable
data class XpEvent(val day: Long, val amount: Int, val reason: String)

@Serializable
data class Progress(
    val name: String = "Learner",
    val lessons: Map<String, LessonRecord> = emptyMap(),
    val attempts: List<TestAttempt> = emptyList(),
    val xpEvents: List<XpEvent> = emptyList(),
    /** epochDay -> seconds studied */
    val studySeconds: Map<Long, Long> = emptyMap(),
    val badges: Map<String, Long> = emptyMap(),
    /** keys of interactive exercises already rewarded */
    val exercises: Set<String> = emptySet(),
    /** glossary terms the learner marked as "I know this" */
    val knownTerms: Set<String> = emptySet(),
    val bookmarks: Set<String> = emptySet(),
    val notes: Map<String, String> = emptyMap(),
    val unlockAll: Boolean = false,
    val dailyGoalMinutes: Int = 30,
) {
    val totalXp: Int get() = xpEvents.sumOf { it.amount }
}

fun today(): Long = LocalDate.now().toEpochDay()

/** Where app data lives: macOS Application Support, Windows %APPDATA%, Linux ~/.masterclass. */
object DataDir {
    val dir: File by lazy {
        // dev hook: MASTERCLASS_HOME points at a throwaway folder so test runs never touch real progress
        val home = System.getenv("MASTERCLASS_HOME") ?: System.getProperty("user.home")
        val os = System.getProperty("os.name").lowercase()
        val d = when {
            os.contains("mac") -> File(home, "Library/Application Support/Masterclass").also { new ->
                // earlier versions used "AIMasterclass": move it once so progress is kept
                val old = File(home, "Library/Application Support/AIMasterclass")
                if (!new.exists() && old.isDirectory) old.renameTo(new)
            }
            os.contains("win") -> File(System.getenv("APPDATA")?.takeIf { System.getenv("MASTERCLASS_HOME") == null } ?: home, "Masterclass")
            else -> File(home, ".masterclass")
        }
        d.mkdirs(); d
    }
}

/** Progress of one course. The AI course keeps the original `progress.json`; others use `progress-<id>.json`. */
class ProgressStore(courseId: String) {
    private val dir get() = DataDir.dir
    private val name = if (courseId == "ai") "progress" else "progress-$courseId"
    private val file get() = File(dir, "$name.json")

    fun load(): Progress = runCatching {
        if (file.exists()) AppJson.decodeFromString(Progress.serializer(), file.readText()) else Progress()
    }.getOrElse {
        // keep a copy of an unreadable file instead of silently losing it
        runCatching { file.copyTo(File(dir, "$name.broken-${System.currentTimeMillis()}.json")) }
        Progress()
    }

    fun save(p: Progress) {
        runCatching {
            val tmp = File(dir, "$name.json.tmp")
            tmp.writeText(AppJson.encodeToString(Progress.serializer(), p))
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        }
    }

    val location: String get() = file.absolutePath
}
