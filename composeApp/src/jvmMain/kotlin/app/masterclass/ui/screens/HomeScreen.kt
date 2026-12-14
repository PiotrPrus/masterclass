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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.AppState
import app.masterclass.Screen
import app.masterclass.data.today
import app.masterclass.game.Levels
import app.masterclass.game.lessonsThisWeek
import app.masterclass.game.minutesOn
import app.masterclass.game.streak
import app.masterclass.game.weeklyDoneThisWeek
import app.masterclass.game.xpOn
import app.masterclass.ui.C
import app.masterclass.ui.Chip
import app.masterclass.ui.GhostButton
import app.masterclass.ui.IconBadge
import app.masterclass.ui.Panel
import app.masterclass.ui.PrimaryButton
import app.masterclass.ui.ProgressBar
import app.masterclass.ui.Ring
import app.masterclass.ui.SectionTitle
import app.masterclass.ui.StatTile
import app.masterclass.ui.blocks.MiniBars
import app.masterclass.ui.hex
import app.masterclass.ui.lerpColor
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(state: AppState) {
    val p = state.progress
    val course = state.course
    Page {
        val hour = LocalTime.now().hour
        val greet = when { hour < 12 -> "Good morning"; hour < 18 -> "Good afternoon"; else -> "Good evening" }
        val date = LocalDate.now()
        Text("${date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}, ${date.dayOfMonth} ${date.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}".uppercase(),
            style = MaterialTheme.typography.labelSmall, color = C.textFaint)
        Spacer(Modifier.height(6.dp))
        Text("$greet, ${p.name} 👋", style = MaterialTheme.typography.displaySmall, color = C.text)
        Spacer(Modifier.height(6.dp))
        Text(
            if (p.lessons.isEmpty()) state.info.welcome
            else state.info.keepGoing,
            style = MaterialTheme.typography.bodyLarge, color = C.textDim,
        )
        if (course.loadErrors.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Panel(color = C.error.copy(alpha = 0.1f), border = C.error) {
                Text("Some course files could not be loaded:", color = C.error)
                course.loadErrors.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = C.textDim) }
            }
        }
        Spacer(Modifier.height(26.dp))

        // ---------- hero row: continue + today ring
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            val next = state.nextLesson()
            val module = next?.let { course.moduleOf(it.id) }
            val accent = hex(module?.color)
            Column(
                Modifier.weight(1.8f).fillMaxHeight().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(lerpColor(accent, Color.Black, 0.25f), lerpColor(C.surface, accent, 0.25f), C.surface)))
                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                    .padding(28.dp)
            ) {
                if (next != null && module != null) {
                    val idx = module.lessons.indexOf(next) + 1
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Chip("Module ${module.number} · Lesson $idx of ${module.lessons.size}", Color.White)
                        Spacer(Modifier.width(8.dp))
                        Chip("⏱ ${next.minutes} min", Color.White)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(if (p.lessons.isEmpty()) "START YOUR JOURNEY" else "UP NEXT", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                    Spacer(Modifier.height(4.dp))
                    Text(next.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text(next.subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.82f))
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PrimaryButton("▶  Start today's lesson", { state.navigate(Screen.LessonView(next.id)) }, color = accent)
                        Spacer(Modifier.width(14.dp))
                        Text("${module.icon}  ${module.title}", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                    }
                } else if (course.lessons.isEmpty()) {
                    Text("No course content found", style = MaterialTheme.typography.headlineMedium, color = C.text)
                } else {
                    Text("🎓", fontSize = 48.sp)
                    Text("You finished every lesson!", style = MaterialTheme.typography.headlineMedium, color = C.text)
                    Text("Keep your knowledge sharp with weekly reviews and Jargon Blitz.", color = C.textDim)
                }
            }
            Panel(Modifier.weight(1f).fillMaxHeight()) {
                Text("TODAY'S GOAL", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
                Spacer(Modifier.height(14.dp))
                val mins = p.minutesOn(today())
                val lessonToday = p.lessons.values.any { it.completedDay == today() }
                val frac = if (lessonToday) 1f else mins.toFloat() / p.dailyGoalMinutes
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ring(frac, 130.dp, 13.dp, color = C.success, color2 = C.primary2) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$mins", style = MaterialTheme.typography.headlineMedium, color = C.text)
                            Text("of ${p.dailyGoalMinutes} min", style = MaterialTheme.typography.bodySmall, color = C.textDim)
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (frac >= 1f) "✅ Goal reached" else "🎯 In progress", style = MaterialTheme.typography.titleSmall, color = if (frac >= 1f) C.success else C.text)
                        Text("🔥 ${p.streak()} day streak", style = MaterialTheme.typography.bodyMedium, color = C.flame)
                        Text("⚡ +${p.xpOn(today())} XP today", style = MaterialTheme.typography.bodyMedium, color = C.gold)
                        Text("📘 ${p.lessonsThisWeek()} lessons this week", style = MaterialTheme.typography.bodyMedium, color = C.textDim)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        // ---------- stat tiles
        val level = Levels.forXp(p.totalXp, state.levels)
        val next = Levels.next(level, state.levels)
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatTile("Level ${level.number}", level.title, level.emoji, C.primary, Modifier.weight(1f).fillMaxHeight(),
                sub = next?.let { "${it.minXp - p.totalXp} XP to ${it.title}" } ?: "Max level reached")
            StatTile("Total XP", "${p.totalXp}", "⚡", C.gold, Modifier.weight(1f).fillMaxHeight(), sub = "Earn XP from lessons, exercises & tests")
            StatTile("Lessons", "${p.lessons.size}/${course.lessons.size}", "📘", C.primary2, Modifier.weight(1f).fillMaxHeight(),
                sub = "${(p.lessons.size * 100 / course.lessons.size.coerceAtLeast(1))}% of the course")
            StatTile("Badges", "${p.badges.size}/${state.allBadges.size}", "🏅", C.pink, Modifier.weight(1f).fillMaxHeight(), sub = "Collect them all")
        }

        // ---------- tests due
        val due = buildList {
            if (p.lessons.isNotEmpty() && !p.weeklyDoneThisWeek()) add(Triple("📅", "Weekly review is ready", "15 questions across everything you've learned. Worth up to 200 XP."))
            course.modules.filter { state.moduleDone(it) && state.bestCheckpoint(it)?.passed != true }.forEach {
                add(Triple(it.icon, "Checkpoint unlocked: ${it.title}", "You finished all lessons. Prove it! Up to 425 XP."))
            }
        }
        if (due.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            due.take(3).forEach { (emoji, title, sub) ->
                Panel(Modifier.fillMaxWidth().padding(bottom = 10.dp), color = lerpColor(C.surface, C.warning, 0.08f), border = C.warning.copy(alpha = 0.5f),
                    padding = PaddingValues(18.dp), onClick = { state.navigate(Screen.Tests) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(emoji, C.warning)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = C.text)
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = C.textDim)
                        }
                        GhostButton("Go to tests →", { state.navigate(Screen.Tests) }, color = C.warning)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Panel(Modifier.weight(1.5f)) {
                SectionTitle("Learning activity")
                Heatmap(p)
            }
            Panel(Modifier.weight(1f)) {
                SectionTitle("XP — last 14 days")
                val days = (13 downTo 0).map { today() - it }
                MiniBars(days.map { LocalDate.ofEpochDay(it).dayOfMonth.toString() to p.xpOn(it).toFloat() }, C.primary, 150.dp)
            }
        }

        Spacer(Modifier.height(20.dp))
        Panel(Modifier.fillMaxWidth()) {
            SectionTitle("Your journey", action = { GhostButton("Open course map →", { state.navigate(Screen.CourseMap, root = true) }) })
            course.modules.forEach { m ->
                val accent = hex(m.color)
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(m.icon, fontSize = 20.sp, modifier = Modifier.width(34.dp))
                    Text("${m.number}. ${m.title}", style = MaterialTheme.typography.bodyMedium, color = C.text, modifier = Modifier.width(330.dp), maxLines = 1)
                    ProgressBar(state.moduleProgress(m), Modifier.weight(1f), color = accent)
                    Spacer(Modifier.width(14.dp))
                    val cp = state.bestCheckpoint(m)
                    Box(Modifier.width(90.dp)) {
                        Text(
                            cp?.let { "🏁 ${it.percent}%" } ?: "${m.lessons.count { state.isDone(it.id) }}/${m.lessons.size}",
                            style = MaterialTheme.typography.labelMedium, color = if (cp?.passed == true) C.success else C.textDim,
                        )
                    }
                }
            }
        }
    }
}
