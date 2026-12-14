package app.masterclass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.AppState
import app.masterclass.RootState
import app.masterclass.Screen
import app.masterclass.data.today
import app.masterclass.game.Levels
import app.masterclass.game.bestStreak
import app.masterclass.game.minutesOn
import app.masterclass.game.streak
import app.masterclass.game.totalMinutes
import app.masterclass.ui.C
import app.masterclass.ui.Chip
import app.masterclass.ui.GhostButton
import app.masterclass.ui.Panel
import app.masterclass.ui.PrimaryButton
import app.masterclass.ui.ProgressBar
import app.masterclass.ui.SectionTitle
import app.masterclass.ui.StatTile
import app.masterclass.ui.hex
import java.time.LocalTime

/** The level above all courses: pick a course, see overall progress. */
@Composable
fun DashboardScreen(root: RootState) {
    val courses = root.all
    val combined = root.combined()
    Page {
        val hour = LocalTime.now().hour
        val greet = when { hour < 12 -> "Good morning"; hour < 18 -> "Good afternoon"; else -> "Good evening" }
        Text("MASTERCLASS · ALL COURSES", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
        Spacer(Modifier.height(6.dp))
        Text("$greet, ${combined.name} 👋", style = MaterialTheme.typography.displaySmall, color = C.text)
        Spacer(Modifier.height(6.dp))
        Text("Pick a course. Each one has its own lessons, tests, levels and badges — your streak counts learning in any of them.",
            style = MaterialTheme.typography.bodyLarge, color = C.textDim)
        Spacer(Modifier.height(26.dp))

        val lessonsDone = courses.sumOf { it.progress.lessons.size }
        val lessonsTotal = courses.sumOf { it.course.lessons.size }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatTile("Total XP", "${combined.totalXp}", "⚡", C.gold, Modifier.weight(1f).fillMaxHeight(), sub = "across ${courses.size} courses")
            StatTile("Streak", combined.streak().let { if (it == 1) "1 day" else "$it days" }, "🔥", C.flame, Modifier.weight(1f).fillMaxHeight(), sub = "best ${combined.bestStreak()}")
            StatTile("Lessons", "$lessonsDone/$lessonsTotal", "📘", C.primary, Modifier.weight(1f).fillMaxHeight(), sub = "all courses")
            StatTile("Today", "${combined.minutesOn(today())} min", "⏱️", C.success, Modifier.weight(1f).fillMaxHeight(), sub = "${combined.totalMinutes()} min in total")
        }

        Spacer(Modifier.height(30.dp))
        SectionTitle("Your courses") {
            PrimaryButton("+ Add course…", { pickCourseFile()?.let(root::install) })
        }
        root.message?.let { (ok, text) ->
            Spacer(Modifier.height(12.dp))
            Panel(Modifier.fillMaxWidth(), color = (if (ok) C.success else C.error).copy(alpha = 0.1f), border = if (ok) C.success else C.error,
                padding = androidx.compose.foundation.layout.PaddingValues(14.dp), onClick = { root.message = null }) {
                Text(text, style = MaterialTheme.typography.bodyMedium, color = C.text)
            }
        }
        Spacer(Modifier.height(14.dp))
        if (courses.isEmpty()) {
            Panel(Modifier.fillMaxWidth()) {
                Text("📦", fontSize = 40.sp)
                Spacer(Modifier.height(8.dp))
                Text("No courses yet", style = MaterialTheme.typography.titleLarge, color = C.text)
                Spacer(Modifier.height(6.dp))
                Text("Courses come as .mcourse files. Click \"Add course…\" and pick the file you received. You can add as many as you like, and update a course the same way — your progress is kept.",
                    style = MaterialTheme.typography.bodyMedium, color = C.textDim)
                Spacer(Modifier.height(14.dp))
                PrimaryButton("+ Add course…", { pickCourseFile()?.let(root::install) })
            }
            Spacer(Modifier.height(18.dp))
        }
        courses.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { CourseCard(it, root, Modifier.weight(1f).fillMaxHeight()) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
        }

        Spacer(Modifier.height(12.dp))
        SectionTitle("Activity · all courses")
        Spacer(Modifier.height(12.dp))
        Panel(Modifier.fillMaxWidth()) { Heatmap(combined) }
    }
}

/** Native file chooser for a `.mcourse` file (a zip with course.json + modules). */
private fun pickCourseFile(): java.io.File? {
    val d = java.awt.FileDialog(null as java.awt.Frame?, "Add a course (.mcourse)", java.awt.FileDialog.LOAD)
    d.setFilenameFilter { _, name -> name.endsWith(".mcourse", true) || name.endsWith(".zip", true) }
    if (System.getProperty("os.name").lowercase().contains("win")) d.file = "*.mcourse"
    d.isVisible = true
    return d.files.firstOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseCard(s: AppState, root: RootState, modifier: Modifier) {
    var confirmRemove by remember { mutableStateOf(false) }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove ${s.info.title}?") },
            text = { Text("The lessons are removed from this computer. Your progress is kept: add the course file again to continue where you left off.") },
            confirmButton = { TextButton({ confirmRemove = false; root.remove(s.info.id) }) { Text("Remove", color = C.error) } },
            dismissButton = { TextButton({ confirmRemove = false }) { Text("Cancel") } },
        )
    }
    val info = s.info
    val c1 = hex(info.color)
    val c2 = hex(info.color2, C.primary2)
    val p = s.progress
    val total = s.course.lessons.size
    val done = p.lessons.size
    val level = Levels.forXp(p.totalXp, s.levels)
    val next = s.nextLesson()
    val ready = total > 0
    Panel(modifier, padding = androidx.compose.foundation.layout.PaddingValues(0.dp), onClick = if (ready) ({ root.open(info.id) }) else null) {
        Box(
            Modifier.fillMaxWidth().height(110.dp)
                .background(Brush.linearGradient(listOf(c1.copy(alpha = 0.85f), c2.copy(alpha = 0.55f))))
                .padding(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)).background(C.bg.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                    Text(info.icon, fontSize = 34.sp)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(info.title, style = MaterialTheme.typography.headlineSmall, color = C.text)
                    Text(info.subtitle, style = MaterialTheme.typography.bodyMedium, color = C.text.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).padding(22.dp)) {
            Text(info.description, style = MaterialTheme.typography.bodyMedium, color = C.textDim)
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                info.tags.forEach { Chip(it, c1) }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${s.course.modules.size} modules · $total lessons", style = MaterialTheme.typography.labelMedium, color = C.textFaint, modifier = Modifier.weight(1f))
                Text(if (total == 0) "" else "${done * 100 / total}%", style = MaterialTheme.typography.labelLarge, color = c1)
            }
            Spacer(Modifier.height(8.dp))
            ProgressBar(if (total == 0) 0f else done.toFloat() / total, Modifier.fillMaxWidth(), color = c1, color2 = c2, height = 8.dp)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(level.emoji, fontSize = 22.sp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Level ${level.number} · ${level.title}", style = MaterialTheme.typography.titleSmall, color = C.text)
                    Text("⚡ ${p.totalXp} XP   🔥 ${p.streak().let { if (it == 1) "1 day" else "$it days" }}   🏅 ${p.badges.size}", style = MaterialTheme.typography.labelMedium, color = C.textDim)
                }
            }
            Spacer(Modifier.height(18.dp))
            when {
                !ready -> Text(
                    if (s.course.loadErrors.isNotEmpty()) "Could not load: ${s.course.loadErrors.first()}" else "Lessons are on their way.",
                    style = MaterialTheme.typography.bodySmall, color = C.textFaint,
                )
                next == null -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Open course", { root.open(info.id) }, color = c1)
                    GhostButton("Tests", { root.open(info.id, Screen.Tests) })
                }
                else -> Column {
                    Text(if (done == 0) "START WITH" else "UP NEXT", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
                    Text(next.title, style = MaterialTheme.typography.titleSmall, color = C.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton(if (done == 0) "Start course" else "Continue", { root.open(info.id, Screen.LessonView(next.id)) }, color = c1)
                        GhostButton("Course map", { root.open(info.id, Screen.CourseMap) })
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Remove from this computer", style = MaterialTheme.typography.labelSmall, color = C.textFaint,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { confirmRemove = true }.padding(vertical = 4.dp))
        }
    }
}
