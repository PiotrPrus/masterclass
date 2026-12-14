package app.masterclass.data

import app.masterclass.model.CourseInfo
import app.masterclass.model.Lesson
import app.masterclass.model.Module
import app.masterclass.model.Question
import app.masterclass.model.Term
import kotlinx.serialization.json.Json
import java.io.File

val AppJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    explicitNulls = false
    prettyPrint = true
}

data class GlossaryEntry(val term: Term, val lesson: Lesson, val module: Module)

/**
 * The courses on this computer. The app ships with none: each course is a folder
 * `<data dir>/courses/<id>/` with `course.json` and `m01.json …`, installed from a `.mcourse` file.
 * Dev: `MASTERCLASS_COURSES_DIR=<repo>/courses` reads course folders straight from the repository instead.
 */
object Catalog {
    private val devRoot: File? get() = System.getenv("MASTERCLASS_COURSES_DIR")?.let(::File)?.takeIf { it.isDirectory }

    val root: File get() = devRoot ?: File(DataDir.dir, "courses").also { it.mkdirs() }
    val isDev: Boolean get() = devRoot != null

    fun folder(id: String) = File(root, id)

    internal fun readText(path: String): String? = File(root, path).takeIf { it.isFile }?.readText()

    /** Every folder with a readable course.json, sorted by title. */
    fun load(): List<CourseInfo> = (root.listFiles() ?: emptyArray())
        .filter { it.isDirectory && File(it, "course.json").isFile }
        .mapNotNull { dir ->
            runCatching { AppJson.decodeFromString(CourseInfo.serializer(), File(dir, "course.json").readText()) }
                .getOrNull()?.let { if (it.id == dir.name) it else it.copy(id = dir.name) }
        }
        .sortedBy { it.title.lowercase() }

    /**
     * Installs (or updates) a course from a `.mcourse` zip. Progress is kept: it lives in a separate file.
     * Returns the installed course id.
     */
    fun install(file: File): Result<CourseInfo> = runCatching {
        val entries = mutableMapOf<String, ByteArray>()
        val zipFile = try { java.util.zip.ZipFile(file) } catch (e: java.util.zip.ZipException) {
            throw IllegalArgumentException("This is not a course file (.mcourse).")
        }
        zipFile.use { zip ->
            zip.entries().asSequence().filter { !it.isDirectory }.forEach { e ->
                // flat archive: only plain file names, never paths (no zip-slip)
                val name = e.name.substringAfterLast('/')
                require(name.matches(Regex("""[A-Za-z0-9._-]+"""))) { "Unexpected file in course: ${e.name}" }
                if (name.endsWith(".json")) entries[name] = zip.getInputStream(e).use { it.readBytes() }
            }
        }
        val infoBytes = entries["course.json"] ?: error("This file is not a course (course.json missing).")
        val info = AppJson.decodeFromString(CourseInfo.serializer(), infoBytes.decodeToString())
        require(info.id.matches(Regex("""[a-z0-9_-]{1,40}"""))) { "Invalid course id: ${info.id}" }
        require(entries.keys.any { it.matches(Regex("""m\d\d\.json""")) }) { "The course has no modules." }
        // parse everything before touching the installed copy
        entries.filterKeys { it != "course.json" }.forEach { (n, bytes) ->
            runCatching { AppJson.decodeFromString(Module.serializer(), bytes.decodeToString()) }
                .onFailure { throw IllegalArgumentException("$n is not a valid module: ${it.message?.take(200)}") }
        }
        val target = folder(info.id)
        val tmp = File(root, ".${info.id}.installing").apply { deleteRecursively(); mkdirs() }
        entries.forEach { (n, bytes) -> File(tmp, n).writeBytes(bytes) }
        target.deleteRecursively()
        if (!tmp.renameTo(target)) { tmp.copyRecursively(target, overwrite = true); tmp.deleteRecursively() }
        info
    }

    /** Removes a course's lessons from this computer. Progress stays, so re-importing restores it. */
    fun remove(id: String) { folder(id).deleteRecursively() }
}

class Course(val info: CourseInfo, val modules: List<Module>, val loadErrors: List<String>) {
    val lessons: List<Lesson> = modules.flatMap { it.lessons }
    private val lessonModule: Map<String, Module> = modules.flatMap { m -> m.lessons.map { it.id to m } }.toMap()

    fun moduleOf(lessonId: String): Module? = lessonModule[lessonId]
    fun lesson(id: String): Lesson? = lessons.firstOrNull { it.id == id }
    fun module(id: String): Module? = modules.firstOrNull { it.id == id }
    fun indexOf(lessonId: String) = lessons.indexOfFirst { it.id == lessonId }

    val glossary: List<GlossaryEntry> by lazy {
        modules.flatMap { m -> m.lessons.flatMap { l -> l.terms.map { GlossaryEntry(it, l, m) } } }
            .distinctBy { it.term.term.lowercase() }
            .sortedBy { it.term.term.lowercase() }
    }

    /** Every question in the course, by id, with the lesson/module it came from. */
    val questionIndex: Map<String, Pair<Question, String>> by lazy {
        buildMap {
            modules.forEach { m ->
                m.lessons.forEach { l -> l.quiz.forEach { put(it.id, it to l.id) } }
                m.checkpoint.questions.forEach { put(it.id, it to m.id) }
            }
        }
    }

    companion object {
        /** Loads m01.json … m30.json of one course from `courses/<id>/`. */
        fun load(info: CourseInfo): Course {
            val errors = mutableListOf<String>()
            val modules = (1..30).mapNotNull { n ->
                val name = "m%02d.json".format(n)
                val text = Catalog.readText("${info.id}/$name") ?: return@mapNotNull null
                runCatching { AppJson.decodeFromString(Module.serializer(), text) }
                    .onFailure { errors += "${info.id}/$name: ${it.message?.take(300)}" }
                    .getOrNull()
            }.sortedBy { it.number.takeIf { n -> n > 0 } ?: it.id.filter(Char::isDigit).toIntOrNull() ?: 99 }
            return Course(info, modules, errors)
        }
    }
}
