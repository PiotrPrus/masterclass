package app.masterclass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import app.masterclass.AppState
import app.masterclass.data.today
import app.masterclass.game.Levels
import app.masterclass.game.bestStreak
import app.masterclass.game.minutesOn
import app.masterclass.game.streak
import app.masterclass.game.totalMinutes
import app.masterclass.ui.C
import app.masterclass.ui.Panel
import app.masterclass.ui.ProgressBar
import app.masterclass.ui.SectionTitle
import app.masterclass.ui.StatTile
import app.masterclass.ui.blocks.MiniBars
import app.masterclass.ui.blocks.MiniLine
import app.masterclass.ui.blocks.Radar
import app.masterclass.ui.hex
import java.time.LocalDate

@Composable
fun StatsScreen(state: AppState) {
    val p = state.progress
    val level = Levels.forXp(p.totalXp, state.levels)
    Page {
        Text("YOUR PROGRESS", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
        Spacer(Modifier.height(6.dp))
        Text("${level.emoji}  ${level.title}", style = MaterialTheme.typography.displaySmall, color = C.text)
        Spacer(Modifier.height(12.dp))
        val next = Levels.next(level, state.levels)
        ProgressBar(Levels.fraction(p.totalXp, state.levels), Modifier.fillMaxWidth(), height = 12.dp, color2 = C.primary2)
        Spacer(Modifier.height(6.dp))
        Text(
            next?.let { "Level ${level.number} · ${p.totalXp} XP · ${it.minXp - p.totalXp} XP to Level ${it.number} “${it.title}”" } ?: "Max level · ${p.totalXp} XP",
            style = MaterialTheme.typography.bodySmall, color = C.textDim,
        )
        Spacer(Modifier.height(24.dp))
        Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatTile("Current streak", "${p.streak()} days", "🔥", C.flame, Modifier.weight(1f).fillMaxHeight(), sub = "Best: ${p.bestStreak()} days")
            StatTile("Time studied", "${p.totalMinutes() / 60}h ${p.totalMinutes() % 60}m", "⏱️", C.primary2, Modifier.weight(1f).fillMaxHeight())
            val tests = p.attempts.filter { it.kind == "checkpoint" || it.kind == "weekly" }
            StatTile("Avg test score", if (tests.isEmpty()) "—" else "${tests.map { it.percent }.average().toInt()}%", "🎯", C.success, Modifier.weight(1f).fillMaxHeight(), sub = "${p.attempts.size} tests taken")
            StatTile("Exercises", "${p.exercises.size}", "🛠️", C.warning, Modifier.weight(1f).fillMaxHeight(), sub = "interactive exercises solved")
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Panel(Modifier.weight(1f)) {
                SectionTitle("Knowledge radar")
                Text("Mastery per module: lessons + quizzes + checkpoint score", style = MaterialTheme.typography.bodySmall, color = C.textFaint)
                val mods = state.course.modules
                Radar(mods.map { "${it.icon} ${it.number}" }, mods.map { state.mastery(it) }, C.primary, 330.dp)
            }
            Panel(Modifier.weight(1f)) {
                SectionTitle("Cumulative XP")
                val start = (p.xpEvents.minOfOrNull { it.day } ?: today())
                val days = (start..today()).toList().takeLast(60)
                var acc = p.xpEvents.filter { it.day < days.first() }.sumOf { it.amount }
                val cum = days.map { d -> acc += p.xpEvents.filter { it.day == d }.sumOf { it.amount }; acc.toFloat() }
                if (cum.size < 2) Text("Your XP curve appears after your second day of learning.", style = MaterialTheme.typography.bodySmall, color = C.textFaint, modifier = Modifier.height(150.dp))
                else MiniLine(cum, C.gold, 150.dp)
                Spacer(Modifier.height(18.dp))
                SectionTitle("Minutes studied — last 14 days")
                val d14 = (13 downTo 0).map { today() - it }
                MiniBars(d14.map { LocalDate.ofEpochDay(it).dayOfMonth.toString() to p.minutesOn(it).toFloat() }, C.primary2, 130.dp)
            }
        }
        Spacer(Modifier.height(20.dp))
        Panel(Modifier.fillMaxWidth()) {
            SectionTitle("Activity")
            Heatmap(p, weeks = 30)
        }
        Spacer(Modifier.height(20.dp))
        Panel(Modifier.fillMaxWidth()) {
            SectionTitle("Module mastery")
            state.course.modules.forEach { m ->
                val accent = hex(m.color)
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(m.icon, fontSize = 18.sp, modifier = Modifier.width(32.dp))
                    Text(m.title, style = MaterialTheme.typography.bodyMedium, color = C.text, modifier = Modifier.width(340.dp), maxLines = 1)
                    ProgressBar(state.mastery(m), Modifier.weight(1f), color = accent, height = 10.dp)
                    Text("${(state.mastery(m) * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = C.textDim, modifier = Modifier.width(56.dp), textAlign = TextAlign.End)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Panel(Modifier.fillMaxWidth()) {
            SectionTitle("Badges · ${p.badges.size}/${state.allBadges.size}")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.allBadges.forEach { b ->
                    val earned = b.id in p.badges
                    Column(
                        Modifier.width(150.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (earned) C.gold.copy(alpha = 0.10f) else C.bg2)
                            .border(1.dp, if (earned) C.gold.copy(alpha = 0.6f) else C.stroke, RoundedCornerShape(16.dp))
                            .padding(14.dp).alpha(if (earned) 1f else 0.45f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(if (earned) b.emoji else "🔒", fontSize = 30.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(b.title, style = MaterialTheme.typography.titleSmall, color = C.text, textAlign = TextAlign.Center, maxLines = 2)
                        Text(b.description, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = C.textDim, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Panel(Modifier.fillMaxWidth()) {
            SectionTitle("Level ladder")
            state.levels.forEach { l ->
                val reached = p.totalXp >= l.minXp
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).alpha(if (reached) 1f else 0.5f), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(40.dp)) { Text(l.emoji, fontSize = 20.sp) }
                    Text("Level ${l.number}", style = MaterialTheme.typography.labelLarge, color = C.textFaint, modifier = Modifier.width(80.dp))
                    Text(l.title, style = MaterialTheme.typography.titleSmall, color = if (l == level) C.primary2 else C.text, modifier = Modifier.weight(1f))
                    Text("${l.minXp} XP", style = MaterialTheme.typography.labelMedium, color = C.textDim)
                    if (l == level) Text("  ← you", color = C.primary2, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
