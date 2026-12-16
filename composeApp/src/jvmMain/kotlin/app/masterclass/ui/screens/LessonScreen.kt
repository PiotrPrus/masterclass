package app.masterclass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.AppState
import app.masterclass.Screen
import app.masterclass.model.Lesson
import app.masterclass.model.Module
import app.masterclass.ui.C
import app.masterclass.ui.Chip
import app.masterclass.ui.GhostButton
import app.masterclass.ui.Panel
import app.masterclass.ui.PrimaryButton
import app.masterclass.ui.ProgressBar
import app.masterclass.ui.RichText
import app.masterclass.ui.blocks.BlockContext
import app.masterclass.ui.blocks.QuestionView
import app.masterclass.ui.blocks.RenderBlock
import app.masterclass.ui.hex
import app.masterclass.ui.lerpColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LessonScreen(state: AppState, lessonId: String) {
    val lesson = state.course.lesson(lessonId) ?: return
    val module = state.course.moduleOf(lessonId) ?: return
    val accent = hex(module.color)
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    // ---- study timer: counts while the lesson is open (capped to avoid counting idle hours)
    var elapsed by remember(lessonId) { mutableStateOf(0) }
    LaunchedEffect(lessonId) {
        var pending = 0L
        while (true) {
            delay(1000)
            if (elapsed < lesson.minutes * 60 * 2) {
                elapsed++; pending++
                if (pending >= 30) { state.addStudyTime(pending); pending = 0 }
            }
        }
    }
    LaunchedEffect(lessonId) {
        System.getenv("MASTERCLASS_SCROLL")?.toIntOrNull()?.let { delay(800); scroll.scrollTo(it) } // dev helper
        if (System.getenv("MASTERCLASS_SCROLL_BENCH") == "1") { delay(1500); scrollBenchmark(scroll) } // dev helper
    }
    DisposableEffect(lessonId) { onDispose { state.addStudyTime((elapsed % 30).toLong()) } }

    Column(Modifier.fillMaxSize()) {
        // ---- top bar
        Row(
            Modifier.fillMaxWidth().background(C.bg2).padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GhostButton("← Back", { state.back() })
            Spacer(Modifier.width(16.dp))
            Text("${module.icon}  Module ${module.number}", style = MaterialTheme.typography.labelLarge, color = accent)
            Text("  /  ", color = C.textFaint)
            Text(lesson.title, style = MaterialTheme.typography.labelLarge, color = C.text, maxLines = 1, modifier = Modifier.weight(1f))
            val bookmarked = lessonId in state.progress.bookmarks
            Text(if (bookmarked) "🔖" else "📑", fontSize = 18.sp, modifier = Modifier.clickable { state.toggleBookmark(lessonId) }.padding(8.dp))
            Spacer(Modifier.width(8.dp))
            StudyTimerChip({ elapsed }, lesson.minutes)
        }
        ScrollProgressBar(scroll, accent, C.primary2, C.bg2)

        Box(Modifier.weight(1f)) {
            Page(scroll = scroll, maxWidth = 900, padding = PaddingValues(horizontal = 40.dp, vertical = 30.dp)) {
                LessonHeader(state, lesson, module, accent)
                Spacer(Modifier.height(30.dp))
                val ctx = BlockContext(
                    lessonId = lesson.id, accent = accent,
                    onExerciseDone = { key -> state.rewardExercise(key) },
                    noteFor = { state.progress.notes[it] ?: "" },
                    onNote = { k, v -> state.saveNote(k, v) },
                )
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    // dev helper: MASTERCLASS_ONLY=1,9 renders only those block indices
                    val only = remember { System.getenv("MASTERCLASS_ONLY")?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.toSet() }
                    // Each block gets its own graphics layer: scrolling then moves cached drawings
                    // instead of redrawing every diagram, chart and text block on every frame.
                    lesson.blocks.forEachIndexed { i, b ->
                        if (only == null || i in only) Box(Modifier.fillMaxWidth().graphicsLayer()) { RenderBlock(b, i, ctx) }
                    }
                }
                if (lesson.terms.isNotEmpty()) {
                    Spacer(Modifier.height(40.dp))
                    SectionHeader("🗣️", "Jargon you now own", accent)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), maxItemsInEachRow = 2) {
                        lesson.terms.forEach { t ->
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(C.surface)
                                    .border(1.dp, C.stroke, RoundedCornerShape(14.dp)).padding(16.dp)
                            ) {
                                Text(t.term, style = MaterialTheme.typography.titleSmall, color = lerpColor(accent, Color.White, 0.45f))
                                Spacer(Modifier.height(4.dp))
                                RichText(t.definition, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                if (lesson.resources.isNotEmpty()) {
                    Spacer(Modifier.height(40.dp))
                    SectionHeader("🔭", "Go deeper — free resources", accent)
                    val uri = LocalUriHandler.current
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        lesson.resources.forEach { r ->
                            Panel(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp), onClick = { runCatching { uri.openUri(r.url) } }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        when (r.kind) { "video" -> "🎬"; "course" -> "🎓"; "paper" -> "📄"; "interactive" -> "🕹️"; "book" -> "📖"; "docs" -> "📘"; else -> "📰" },
                                        fontSize = 26.sp,
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(r.title, style = MaterialTheme.typography.titleSmall, color = C.text)
                                        Text(listOfNotNull(r.source.takeIf { it.isNotBlank() }, r.kind, r.minutes?.let { "$it min" }).joinToString(" · "),
                                            style = MaterialTheme.typography.labelMedium, color = accent)
                                        if (r.note.isNotBlank()) RichText(r.note, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("↗", fontSize = 20.sp, color = C.textDim)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(40.dp))
                LessonQuiz(state, lesson, module, accent) { scope.launch { scroll.animateScrollTo(0) } }
                Spacer(Modifier.height(60.dp))
            }
        }
    }
}

/** Dev helper: scrolls the lesson down and up at 30 px per frame and prints frame times, then exits. */
private suspend fun scrollBenchmark(scroll: ScrollState) {
    val gaps = mutableListOf<Long>()
    var last = 0L
    suspend fun frame() = androidx.compose.runtime.withFrameNanos { t -> if (last != 0L) gaps += (t - last) / 1000; last = t }
    repeat(2) { pass ->
        while (if (pass == 0) scroll.value < scroll.maxValue else scroll.value > 0) {
            scroll.scrollBy(if (pass == 0) 30f else -30f); frame()
        }
    }
    val sorted = gaps.sorted()
    fun pct(p: Double) = sorted[((sorted.size - 1) * p).toInt()] / 1000.0
    println("scroll bench: frames=${gaps.size} p50=${pct(0.5)}ms p95=${pct(0.95)}ms p99=${pct(0.99)}ms max=${pct(1.0)}ms over33ms=${gaps.count { it > 33_000 }} blockRecompositions=${app.masterclass.ui.blocks.DevStats.blockCompositions}")
    kotlin.system.exitProcess(0)
}

/** Reads the timer in its own scope, so the tick each second recomposes only this chip, not the lesson. */
@Composable
private fun StudyTimerChip(elapsed: () -> Int, minutes: Int) {
    val e = elapsed()
    Chip("⏱ %d:%02d / %d min".format(e / 60, e % 60, minutes), if (e >= minutes * 60) C.success else C.primary2)
}

/** Reading progress bar. Reads the scroll position only while drawing: scrolling never recomposes the lesson. */
@Composable
private fun ScrollProgressBar(scroll: ScrollState, color: Color, color2: Color, track: Color) {
    val brush = remember(color, color2) { Brush.horizontalGradient(listOf(color, color2)) }
    Box(
        Modifier.fillMaxWidth().height(4.dp).background(track).drawBehind {
            val frac = if (scroll.maxValue > 0) scroll.value.toFloat() / scroll.maxValue else 0f
            if (frac > 0f) drawRoundRect(brush, size = Size(size.width * frac, size.height), cornerRadius = CornerRadius(size.height / 2))
        }
    )
}

@Composable
private fun SectionHeader(emoji: String, title: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 14.dp)) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, color = C.text)
    }
}

@Composable
private fun LessonHeader(state: AppState, lesson: Lesson, module: Module, accent: Color) {
    val idx = module.lessons.indexOf(lesson) + 1
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(lerpColor(accent, Color.Black, 0.3f), lerpColor(C.surface, accent, 0.18f))))
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(26.dp))
            .padding(30.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Day ${state.course.indexOf(lesson.id) + 1}", Color.White)
            Chip("Lesson $idx/${module.lessons.size}", Color.White)
            Chip("⏱ ${lesson.minutes} min", Color.White)
            if (state.isDone(lesson.id)) Chip("✓ Completed", C.success, filled = true)
        }
        Spacer(Modifier.height(16.dp))
        Text(lesson.title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 32.sp, lineHeight = 38.sp), color = Color.White)
        if (lesson.subtitle.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            RichText(lesson.subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
        }
        if (lesson.objectives.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("BY THE END YOU WILL", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
            Spacer(Modifier.height(8.dp))
            lesson.objectives.forEach {
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text("◆ ", color = C.gold)
                    RichText(it, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}

@Composable
private fun LessonQuiz(state: AppState, lesson: Lesson, module: Module, accent: Color, onScrollTop: () -> Unit) {
    val qs = lesson.quiz
    val selections = remember(lesson.id) { mutableStateListOf<Set<Int>>().apply { repeat(qs.size) { add(emptySet()) } } }
    var submitted by remember(lesson.id) { mutableStateOf(false) }
    val done = state.isDone(lesson.id)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(lerpColor(C.surface, accent, 0.07f))
            .border(1.5.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(24.dp)).padding(28.dp)
    ) {
        Text("🧠  LESSON QUIZ", style = MaterialTheme.typography.labelSmall, color = accent)
        Text("Lock it in", style = MaterialTheme.typography.headlineSmall, color = C.text)
        Text(
            "Answer ${qs.size} quick questions to complete the lesson. +100 XP for finishing, +10 XP per correct answer.",
            style = MaterialTheme.typography.bodyMedium, color = C.textDim,
        )
        Spacer(Modifier.height(20.dp))
        qs.forEachIndexed { i, q ->
            Text("QUESTION ${i + 1} OF ${qs.size}", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
            Spacer(Modifier.height(6.dp))
            QuestionView(q, accent, selections[i], submitted) { opt ->
                val cur = selections[i]
                selections[i] = if (q.isMulti) (if (opt in cur) cur - opt else cur + opt) else setOf(opt)
            }
            Spacer(Modifier.height(24.dp))
        }
        val correct = qs.indices.count { qs[it].isCorrect(selections[it]) }
        if (!submitted) {
            PrimaryButton(
                "Submit answers", {
                    submitted = true
                    state.completeLesson(lesson, correct, qs.size)
                }, color = accent, enabled = selections.all { it.isNotEmpty() },
            )
            if (done) Text("You already completed this lesson — retaking updates your best quiz score.", style = MaterialTheme.typography.bodySmall, color = C.textFaint, modifier = Modifier.padding(top = 8.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Score: $correct / ${qs.size}  " + when {
                        correct == qs.size -> "🌟 Perfect!"
                        correct * 2 >= qs.size -> "👍 Nice work"
                        else -> "📖 Review the explanations above"
                    },
                    style = MaterialTheme.typography.titleMedium, color = C.text, modifier = Modifier.weight(1f),
                )
                GhostButton("Retry quiz", { submitted = false; selections.indices.forEach { selections[it] = emptySet() } })
                Spacer(Modifier.width(10.dp))
                val nextLesson = state.course.lessons.getOrNull(state.course.indexOf(lesson.id) + 1)
                val moduleFinished = state.moduleDone(module) && module.lessons.last() == lesson
                when {
                    moduleFinished -> PrimaryButton("🏁 Take checkpoint", { state.navigate(Screen.TestRun(state.checkpointTest(module))) }, color = C.warning)
                    nextLesson != null -> PrimaryButton("Next lesson →", { state.navigate(Screen.LessonView(nextLesson.id)); onScrollTop() }, color = accent)
                    else -> PrimaryButton("Back to course", { state.navigate(Screen.CourseMap, root = true) }, color = accent)
                }
            }
        }
    }
}
