package app.masterclass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.masterclass.data.Progress
import app.masterclass.data.today
import app.masterclass.game.minutesOn
import app.masterclass.game.xpOn
import app.masterclass.ui.C
import app.masterclass.ui.lerpColor
import java.time.DayOfWeek
import java.time.LocalDate

/** Scrollable page with centered max-width content and a scrollbar. */
@Composable
fun Page(
    scroll: ScrollState = rememberScrollState(),
    maxWidth: Int = 1180,
    padding: PaddingValues = PaddingValues(horizontal = 40.dp, vertical = 32.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().verticalScroll(scroll), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = maxWidth.dp).fillMaxWidth().padding(padding), content = content)
        }
        VerticalScrollbar(rememberScrollbarAdapter(scroll), Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(10.dp).padding(vertical = 6.dp))
    }
}

/** GitHub-style activity heatmap of the last [weeks] weeks. */
@Composable
fun Heatmap(p: Progress, weeks: Int = 22) {
    val todayDate = LocalDate.ofEpochDay(today())
    val start = todayDate.minusWeeks((weeks - 1).toLong()).with(DayOfWeek.MONDAY)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cell = ((maxWidth - 30.dp) / weeks - 4.dp).coerceIn(8.dp, 20.dp)
        Row {
            Column(Modifier.width(30.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("M", "", "W", "", "F", "", "S").forEach {
                    Box(Modifier.height(cell), contentAlignment = Alignment.CenterStart) {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = C.textFaint)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (w in 0 until weeks) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (d in 0 until 7) {
                            val date = start.plusDays((w * 7 + d).toLong())
                            val day = date.toEpochDay()
                            val future = date.isAfter(todayDate)
                            val intensity = if (future) -1f else {
                                val m = p.minutesOn(day); val x = p.xpOn(day)
                                when {
                                    m >= 45 || x >= 250 -> 1f
                                    m >= 30 || x >= 150 -> 0.75f
                                    m >= 10 || x >= 60 -> 0.5f
                                    m >= 1 || x > 0 -> 0.28f
                                    else -> 0f
                                }
                            }
                            Box(
                                Modifier.size(cell).clip(RoundedCornerShape(4.dp)).background(
                                    when {
                                        intensity < 0 -> C.bg
                                        intensity == 0f -> C.surface2
                                        else -> lerpColor(C.surface2, C.success, intensity)
                                    }
                                ).then(if (day == today()) Modifier.background(C.gold.copy(alpha = 0.25f)) else Modifier)
                            )
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Less", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
        Spacer(Modifier.width(6.dp))
        listOf(0f, 0.28f, 0.5f, 0.75f, 1f).forEach {
            Box(Modifier.padding(horizontal = 2.dp).size(10.dp).clip(RoundedCornerShape(3.dp)).background(if (it == 0f) C.surface2 else lerpColor(C.surface2, C.success, it)))
        }
        Spacer(Modifier.width(6.dp))
        Text("More", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
    }
}
