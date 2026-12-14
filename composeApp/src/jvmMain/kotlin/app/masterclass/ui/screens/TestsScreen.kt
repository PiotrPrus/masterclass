package app.masterclass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.AppState
import app.masterclass.Screen
import app.masterclass.TestSpec
import app.masterclass.game.weeklyDoneThisWeek
import app.masterclass.ui.C
import app.masterclass.ui.Chip
import app.masterclass.ui.GhostButton
import app.masterclass.ui.IconBadge
import app.masterclass.ui.Panel
import app.masterclass.ui.PrimaryButton
import app.masterclass.ui.ProgressBar
import app.masterclass.ui.Ring
import app.masterclass.ui.SectionTitle
import app.masterclass.ui.EmptyHint
import app.masterclass.ui.blocks.MiniLine
import app.masterclass.ui.blocks.QuestionView
import app.masterclass.ui.hex
import app.masterclass.ui.lerpColor
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TestsScreen(state: AppState) {
    val p = state.progress
    Page {
        Text("TEST ARENA", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
        Spacer(Modifier.height(6.dp))
        Text("Prove what you know", style = MaterialTheme.typography.displaySmall, color = C.text)
        Spacer(Modifier.height(8.dp))
        Text("Weekly reviews use spaced repetition. Checkpoints close each module. Every attempt is recorded.", style = MaterialTheme.typography.bodyLarge, color = C.textDim)
        Spacer(Modifier.height(26.dp))

        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val weekly = remember(p.lessons.size) { state.weeklyTest() }
            ArenaCard(
                Modifier.weight(1f).fillMaxHeight(), "📅", "Weekly Review",
                if (p.weeklyDoneThisWeek()) "Done this week ✓ — practice again for bonus XP" else "15 mixed questions · up to 200 XP · once a week",
                C.warning, enabled = weekly != null, cta = if (p.weeklyDoneThisWeek()) "Practice again" else "Start review",
                disabledText = "Complete a lesson first",
            ) { state.weeklyTest()?.let { state.navigate(Screen.TestRun(it)) } }
            ArenaCard(
                Modifier.weight(1f).fillMaxHeight(), "⚡", "Jargon Blitz",
                "10 terms from lessons you've done. Know what people mean.", C.pink, enabled = state.blitzTest() != null,
                cta = "Play blitz", disabledText = "No terms yet",
            ) { state.blitzTest()?.let { state.navigate(Screen.TestRun(it)) } }
            val mistakes = state.mistakesTest()
            ArenaCard(
                Modifier.weight(1f).fillMaxHeight(), "🏋️", "Mistakes Gym",
                "Retry questions you got wrong in previous tests.", C.error, enabled = mistakes != null,
                cta = "Train", disabledText = "No mistakes yet — nice!",
            ) { state.mistakesTest()?.let { state.navigate(Screen.TestRun(it)) } }
        }

        Spacer(Modifier.height(28.dp))
        SectionTitle("Module checkpoints")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.course.modules.forEach { m ->
                val accent = hex(m.color)
                val unlocked = state.checkpointUnlocked(m)
                val best = state.bestCheckpoint(m)
                val tries = p.attempts.count { it.kind == "checkpoint" && it.moduleId == m.id }
                Panel(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(m.icon, accent, locked = !unlocked)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Module ${m.number} · ${m.checkpoint.questions.size} questions · pass ${m.checkpoint.passPercent}%", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
                            Text(m.title, style = MaterialTheme.typography.titleMedium, color = if (unlocked) C.text else C.textFaint)
                            if (!unlocked) Text("Finish ${m.lessons.count { !state.isDone(it.id) }} more lesson(s) to unlock", style = MaterialTheme.typography.bodySmall, color = C.textFaint)
                        }
                        if (best != null) {
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 16.dp)) {
                                Text("${best.percent}%", style = MaterialTheme.typography.titleLarge, color = if (best.passed) C.success else C.warning)
                                Text("best · $tries attempt${if (tries == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
                            }
                        }
                        if (unlocked) PrimaryButton(if (best == null) "Take test" else "Retake", { state.navigate(Screen.TestRun(state.checkpointTest(m))) }, color = accent)
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        SectionTitle("Test history")
        val attempts = p.attempts.sortedByDescending { it.timestamp }
        if (attempts.isEmpty()) EmptyHint("No tests taken yet. Your results will appear here.")
        else {
            Panel(Modifier.fillMaxWidth()) {
                Text("Score trend (%)", style = MaterialTheme.typography.labelMedium, color = C.textFaint)
                Spacer(Modifier.height(10.dp))
                MiniLine(attempts.reversed().takeLast(30).map { it.percent.toFloat() }, C.primary2, 120.dp, maxValue = 100f)
                Spacer(Modifier.height(16.dp))
                val fmt = DateTimeFormatter.ofPattern("d MMM, HH:mm")
                attempts.take(40).forEach { a ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(when (a.kind) { "checkpoint" -> "🏁"; "weekly" -> "📅"; "blitz" -> "⚡"; else -> "🏋️" }, fontSize = 18.sp, modifier = Modifier.width(34.dp))
                        Text(a.title, style = MaterialTheme.typography.bodyMedium, color = C.text, modifier = Modifier.weight(1f))
                        Text(fmt.format(Instant.ofEpochMilli(a.timestamp).atZone(ZoneId.systemDefault())), style = MaterialTheme.typography.bodySmall, color = C.textFaint, modifier = Modifier.width(120.dp))
                        ProgressBar(a.percent / 100f, Modifier.width(120.dp), color = if (a.passed) C.success else C.warning)
                        Text("  ${a.correct}/${a.total}", style = MaterialTheme.typography.labelMedium, color = C.textDim, modifier = Modifier.width(60.dp))
                        Text("+${a.xp} XP", style = MaterialTheme.typography.labelMedium, color = C.gold, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaCard(modifier: Modifier, emoji: String, title: String, sub: String, color: Color, enabled: Boolean, cta: String, disabledText: String, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(color.copy(alpha = 0.22f), C.surface)))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(22.dp)).padding(22.dp)
    ) {
        Text(emoji, fontSize = 34.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = C.text)
        Spacer(Modifier.height(4.dp))
        Text(sub, style = MaterialTheme.typography.bodySmall, color = C.textDim)
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(16.dp))
        if (enabled) PrimaryButton(cta, onClick, color = color) else Text(disabledText, style = MaterialTheme.typography.labelMedium, color = C.textFaint)
    }
}

// =================================================================== runner

@Composable
fun TestRunScreen(state: AppState, spec: TestSpec) {
    val accent = hex(spec.accent)
    val qs = spec.questions
    var index by remember(spec) { mutableStateOf(0) }
    var selected by remember(spec) { mutableStateOf(setOf<Int>()) }
    var submitted by remember(spec) { mutableStateOf(false) }
    val results = remember(spec) { mutableStateListOf<Boolean>() }
    var finished by remember(spec) { mutableStateOf(false) }
    var seconds by remember(spec) { mutableStateOf(0) }
    LaunchedEffect(spec, finished) {
        while (!finished) { delay(1000); seconds++; if (seconds % 30 == 0) state.addStudyTime(30) }
    }
    if (qs.isEmpty()) {
        Page { Text("This test has no questions yet.", color = C.textDim); GhostButton("Back", { state.back() }) }
        return
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(C.bg2).padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            GhostButton("✕ Quit", { state.back() })
            Spacer(Modifier.width(16.dp))
            Text(spec.title, style = MaterialTheme.typography.titleMedium, color = C.text, modifier = Modifier.weight(1f))
            Text("✅ ${results.count { it }}   ❌ ${results.count { !it }}", style = MaterialTheme.typography.labelLarge, color = C.textDim)
            Spacer(Modifier.width(16.dp))
            Chip("⏱ %d:%02d".format(seconds / 60, seconds % 60), C.primary2)
        }
        ProgressBar((index + if (submitted || finished) 1 else 0).toFloat() / qs.size, Modifier.fillMaxWidth(), color = accent, height = 5.dp, track = C.bg2)
        Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 820.dp).fillMaxWidth().padding(36.dp)) {
                if (!finished) {
                    // streak indicator
                    val streak = results.takeLastWhile { it }.size
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("QUESTION ${index + 1} / ${qs.size}", style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.weight(1f))
                        if (streak >= 2) Chip("🔥 $streak in a row", C.flame)
                    }
                    Spacer(Modifier.height(14.dp))
                    Panel(Modifier.fillMaxWidth(), padding = PaddingValues(26.dp)) {
                        val q = qs[index]
                        QuestionView(q, accent, selected, submitted) { i ->
                            selected = if (q.isMulti) (if (i in selected) selected - i else selected + i) else setOf(i)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row {
                        Spacer(Modifier.weight(1f))
                        if (!submitted) {
                            PrimaryButton("Check", {
                                submitted = true
                                results += qs[index].isCorrect(selected)
                            }, color = accent, enabled = selected.isNotEmpty())
                        } else {
                            PrimaryButton(if (index < qs.size - 1) "Next question →" else "See results", {
                                if (index < qs.size - 1) { index++; selected = emptySet(); submitted = false }
                                else {
                                    finished = true
                                    val wrong = qs.indices.filter { !results[it] }.map { qs[it].id }.filterNot { it.startsWith("blitz-") }
                                    state.recordTest(spec, results.count { it }, wrong)
                                }
                            }, color = accent)
                        }
                    }
                } else {
                    TestResults(state, spec, results, accent)
                }
            }
        }
    }
}

@Composable
private fun TestResults(state: AppState, spec: TestSpec, results: List<Boolean>, accent: Color) {
    val correct = results.count { it }
    val total = spec.questions.size
    val pct = correct * 100 / total.coerceAtLeast(1)
    val passed = pct >= spec.passPercent
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Ring(pct / 100f, 190.dp, 16.dp, color = if (passed) C.success else C.warning, color2 = if (passed) C.primary2 else C.flame) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$pct%", style = MaterialTheme.typography.displaySmall, color = C.text)
                Text("$correct / $total", style = MaterialTheme.typography.bodyMedium, color = C.textDim)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            when {
                pct == 100 -> "Flawless! 💎"
                passed -> "Passed! 🎉"
                else -> "Not yet — ${spec.passPercent}% needed"
            },
            style = MaterialTheme.typography.headlineMedium, color = C.text,
        )
        Spacer(Modifier.height(6.dp))
        Text(spec.subtitle, style = MaterialTheme.typography.bodyMedium, color = C.textDim, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GhostButton("Back to tests", { state.navigate(Screen.Tests, root = true) })
            PrimaryButton("Retake", {
                val again = spec.copy(questions = spec.questions.shuffled())
                state.navigate(Screen.TestRun(again))
            }, color = accent)
        }
    }
    val wrong = spec.questions.indices.filter { !results.getOrElse(it) { false } }
    if (wrong.isNotEmpty()) {
        Spacer(Modifier.height(36.dp))
        SectionTitle("Review your mistakes (${wrong.size})")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            wrong.forEach { i ->
                val q = spec.questions[i]
                Panel(Modifier.fillMaxWidth(), color = lerpColor(C.surface, C.error, 0.04f)) {
                    QuestionView(q, accent, emptySet(), true) {}
                    state.course.questionIndex[q.id]?.second?.let { src ->
                        state.course.lesson(src)?.let { l ->
                            Spacer(Modifier.height(8.dp))
                            GhostButton("📖 Revisit: ${l.title}", { state.navigate(Screen.LessonView(l.id)) })
                        }
                    }
                }
            }
        }
    }
}
