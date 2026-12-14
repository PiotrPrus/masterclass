package app.masterclass.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.AppState
import app.masterclass.Screen
import app.masterclass.model.Module
import app.masterclass.ui.C
import app.masterclass.ui.Chip
import app.masterclass.ui.PrimaryButton
import app.masterclass.ui.ProgressBar
import app.masterclass.ui.RichText
import app.masterclass.ui.hex
import app.masterclass.ui.lerpColor

@Composable
fun CourseScreen(state: AppState) {
    val course = state.course
    Page {
        Text("COURSE MAP", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
        Spacer(Modifier.height(6.dp))
        Text("${state.info.title}: Zero → Hero", style = MaterialTheme.typography.displaySmall, color = C.text)
        Spacer(Modifier.height(8.dp))
        Text(
            "${course.modules.size} modules · ${course.lessons.size} daily lessons (~30 min each) · ${course.modules.size} checkpoint tests · weekly reviews",
            style = MaterialTheme.typography.bodyLarge, color = C.textDim,
        )
        Spacer(Modifier.height(10.dp))
        val done = state.progress.lessons.size
        ProgressBar(done.toFloat() / course.lessons.size.coerceAtLeast(1), Modifier.fillMaxWidth(), height = 10.dp, color2 = C.primary2)
        Spacer(Modifier.height(6.dp))
        Text("$done of ${course.lessons.size} lessons completed", style = MaterialTheme.typography.bodySmall, color = C.textFaint)
        Spacer(Modifier.height(28.dp))
        val currentModuleId = state.nextLesson()?.let { course.moduleOf(it.id)?.id }
        course.modules.forEach { m ->
            ModuleSection(state, m, initiallyOpen = m.id == currentModuleId)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ModuleSection(state: AppState, m: Module, initiallyOpen: Boolean) {
    var open by remember { mutableStateOf(initiallyOpen) }
    val accent = hex(m.color)
    val progress = state.moduleProgress(m)
    val unlocked = m.lessons.firstOrNull()?.let { state.isUnlocked(it) } ?: false
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.surface)
            .border(1.dp, if (open) accent.copy(alpha = 0.6f) else C.stroke, RoundedCornerShape(24.dp))
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.18f), Color.Transparent)))
                .padding(22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(if (unlocked) accent.copy(alpha = 0.25f) else C.surface2)
                    .border(1.5.dp, if (unlocked) accent else C.stroke, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(if (unlocked) m.icon else "🔒", fontSize = 30.sp) }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text("MODULE ${m.number}", style = MaterialTheme.typography.labelSmall, color = accent)
                Text(m.title, style = MaterialTheme.typography.headlineSmall, color = C.text)
                Text(m.subtitle, style = MaterialTheme.typography.bodyMedium, color = C.textDim)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressBar(progress, Modifier.width(260.dp), color = accent)
                    Spacer(Modifier.width(12.dp))
                    Text("${m.lessons.count { state.isDone(it.id) }}/${m.lessons.size} lessons", style = MaterialTheme.typography.labelMedium, color = C.textDim)
                    Spacer(Modifier.width(12.dp))
                    state.bestCheckpoint(m)?.let {
                        Chip(if (it.passed) "🏁 Checkpoint ${it.percent}%" else "Checkpoint ${it.percent}% — retry", if (it.passed) C.success else C.warning)
                    }
                    if (state.moduleDone(m)) { Spacer(Modifier.width(8.dp)); Chip("✓ Complete", C.success) }
                }
            }
            Text(if (open) "▲" else "▼", color = C.textFaint)
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(start = 22.dp, end = 22.dp, bottom = 22.dp)) {
                if (m.description.isNotBlank()) {
                    RichText(m.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 10.dp))
                }
                m.lessons.forEachIndexed { i, l ->
                    val done = state.isDone(l.id)
                    val unlockedL = state.isUnlocked(l)
                    val current = !done && unlockedL
                    TimelineRow(
                        accent = accent, first = i == 0, last = false,
                        node = {
                            Box(
                                Modifier.size(38.dp).clip(CircleShape)
                                    .background(when { done -> accent; current -> accent.copy(alpha = 0.25f); else -> C.surface2 })
                                    .border(2.dp, if (done || current) accent else C.stroke, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(if (done) "✓" else if (!unlockedL) "🔒" else "${i + 1}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = if (!unlockedL) 13.sp else 15.sp)
                            }
                        },
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp))
                                .background(if (current) lerpColor(C.surface2, accent, 0.15f) else C.bg2)
                                .border(1.dp, if (current) accent.copy(alpha = 0.7f) else C.stroke, RoundedCornerShape(16.dp))
                                .clickable(enabled = unlockedL) { state.navigate(Screen.LessonView(l.id)) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Day ${state.course.indexOf(l.id) + 1} · ${l.minutes} min", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
                                Text(l.title, style = MaterialTheme.typography.titleMedium, color = if (unlockedL) C.text else C.textFaint)
                                if (l.subtitle.isNotBlank()) Text(l.subtitle, style = MaterialTheme.typography.bodySmall, color = C.textDim, maxLines = 1)
                            }
                            if (l.id in state.progress.bookmarks) Text("🔖 ", fontSize = 14.sp)
                            state.progress.lessons[l.id]?.let { Chip("quiz ${it.quizCorrect}/${it.quizTotal}", C.success) }
                            if (current) PrimaryButton("Start →", { state.navigate(Screen.LessonView(l.id)) }, color = accent)
                        }
                    }
                }
                // checkpoint node
                val cpUnlocked = state.checkpointUnlocked(m)
                val best = state.bestCheckpoint(m)
                TimelineRow(accent, first = false, last = true, node = {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (best?.passed == true) C.gold else if (cpUnlocked) C.gold.copy(alpha = 0.2f) else C.surface2)
                            .border(2.dp, if (cpUnlocked) C.gold else C.stroke, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text("🏁", fontSize = 16.sp) }
                }) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp))
                            .background(lerpColor(C.bg2, C.gold, if (cpUnlocked) 0.08f else 0f))
                            .border(1.dp, if (cpUnlocked) C.gold.copy(alpha = 0.6f) else C.stroke, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("CHECKPOINT TEST · ${m.checkpoint.questions.size} questions · pass ${m.checkpoint.passPercent}%", style = MaterialTheme.typography.labelSmall, color = C.gold)
                            Text(m.checkpoint.title, style = MaterialTheme.typography.titleMedium, color = if (cpUnlocked) C.text else C.textFaint)
                            Text(
                                if (cpUnlocked) (best?.let { "Best score: ${it.percent}%" } ?: "Ready when you are!") else "Finish all lessons in this module to unlock",
                                style = MaterialTheme.typography.bodySmall, color = C.textDim,
                            )
                        }
                        if (cpUnlocked) PrimaryButton(if (best == null) "Take test" else "Retake", {
                            state.navigate(Screen.TestRun(state.checkpointTest(m)))
                        }, color = C.warning)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(accent: Color, first: Boolean, last: Boolean, node: @Composable () -> Unit, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(54.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(3.dp).weight(1f).background(if (first) Color.Transparent else accent.copy(alpha = 0.35f)))
                Box(Modifier.width(3.dp).weight(1f).background(if (last) Color.Transparent else accent.copy(alpha = 0.35f)))
            }
            node()
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}

@Suppress("unused")
private val gap = Arrangement.spacedBy(8.dp)
