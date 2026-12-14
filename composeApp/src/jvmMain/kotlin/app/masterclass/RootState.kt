package app.masterclass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.masterclass.data.Catalog
import app.masterclass.data.Course
import app.masterclass.data.Progress
import app.masterclass.model.CourseInfo

/**
 * Top level of the app: the course catalog. `current == null` shows the All-courses dashboard,
 * otherwise the chosen course with its own sidebar, progress, levels and tests.
 */
class RootState(initial: List<CourseInfo> = Catalog.load()) {
    private val states = LinkedHashMap<String, AppState>()

    var catalog by mutableStateOf(initial)
        private set

    /** Last import/remove result, shown on the dashboard. */
    var message by mutableStateOf<Pair<Boolean, String>?>(null)

    /** Imports a `.mcourse` file; replaces an installed course with the same id (progress kept). */
    fun install(file: java.io.File) {
        Catalog.install(file)
            .onSuccess { info ->
                states.remove(info.id)
                catalog = Catalog.load()
                val lessons = runCatching { state(info).course.lessons.size }.getOrDefault(0)
                message = true to "Added \"${info.title}\" — $lessons lessons."
            }
            .onFailure { message = false to "Could not add ${file.name}: ${it.message}" }
    }

    /** Removes a course's lessons from this computer; progress stays for a later re-import. */
    fun remove(id: String) {
        val title = catalog.firstOrNull { it.id == id }?.title ?: id
        if (current?.info?.id == id) current = null
        Catalog.remove(id)
        states.remove(id)
        catalog = Catalog.load()
        message = true to "Removed \"$title\". Your progress is kept if you add it again."
    }

    var current by mutableStateOf<AppState?>(null)
        private set

    /** Loads a course and its progress once, then reuses it. */
    fun state(info: CourseInfo): AppState = states.getOrPut(info.id) { AppState(Course.load(info)) }

    val all: List<AppState> get() = catalog.map(::state)

    fun open(id: String, screen: Screen = Screen.Home) {
        val info = catalog.firstOrNull { it.id == id } ?: return
        val s = state(info)
        // carry the learner's name into a course they haven't opened before
        if (s.progress.name == Progress().name) {
            all.map { it.progress.name }.firstOrNull { it != Progress().name }?.let(s::setName)
        }
        s.navigate(screen, root = true)
        current = s
    }

    fun showDashboard() { current = null }

    /** Every course's activity in one Progress, for combined charts. */
    fun combined(): Progress {
        val ps = all.map { it.progress }
        return Progress(
            name = ps.map { it.name }.firstOrNull { it != Progress().name } ?: Progress().name,
            xpEvents = ps.flatMap { it.xpEvents },
            studySeconds = ps.flatMap { it.studySeconds.entries }.groupBy({ it.key }, { it.value }).mapValues { it.value.sum() },
        )
    }
}
