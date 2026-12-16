package app.masterclass.ui.blocks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.model.Block
import app.masterclass.ui.C
import app.masterclass.ui.RichText
import app.masterclass.ui.lerpColor

class BlockContext(
    val lessonId: String,
    val accent: Color,
    val onExerciseDone: OnExerciseDone,
    val noteFor: (String) -> String,
    val onNote: (String, String) -> Unit,
)

/** Dev counters printed by the scroll benchmarks. */
object DevStats { var blockCompositions = 0 }

@Composable
fun RenderBlock(b: Block, index: Int, ctx: BlockContext) {
    DevStats.blockCompositions++
    val key = "${ctx.lessonId}#$index"
    val accent = ctx.accent
    when (b.type) {
        "heading" -> Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(5.dp).height(26.dp).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(accent, C.primary2))))
            Spacer(Modifier.width(12.dp))
            RichText(b.text ?: "", style = MaterialTheme.typography.headlineSmall, color = C.text)
        }
        "text" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            (b.text ?: "").split("\n\n").forEach { RichText(it.trim()) }
        }
        "bullets" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            b.stringItems().forEach {
                Row {
                    Box(Modifier.padding(top = 10.dp).size(7.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(12.dp))
                    RichText(it, modifier = Modifier.weight(1f))
                }
            }
        }
        "callout" -> Callout(b, accent)
        "quote" -> Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.bg2).padding(22.dp)
        ) {
            Text("“", fontSize = 48.sp, color = accent, modifier = Modifier.height(36.dp))
            RichText(b.text ?: "", style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic), color = C.text)
            if (!b.author.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text("— ${b.author}", style = MaterialTheme.typography.labelLarge, color = C.textDim)
            }
        }
        "table" -> TableBlock(b, accent)
        "compare" -> CompareBlock(b, accent)
        "steps" -> StepsBlock(b, accent)
        "flashcards" -> FlashcardsBlock(b, accent, key, ctx.onExerciseDone)
        "match" -> MatchBlock(b, accent, key, ctx.onExerciseDone)
        "order" -> OrderBlock(b, accent, key, ctx.onExerciseDone)
        "reflect" -> ReflectBlock(b, accent, key, ctx.noteFor(key), { ctx.onNote(key, it) }, ctx.onExerciseDone)
        "check" -> b.question?.let { CheckBlock(it, accent, key, ctx.onExerciseDone) }
        "diagram" -> DiagramBlock(b, accent)
        "scatter" -> ScatterBlock(b, accent)
        "linechart" -> LineChartBlock(b, accent)
        "barchart" -> BarChartBlock(b, accent)
        "code" -> CodeBlock(b, accent)
        else -> if (!b.text.isNullOrBlank()) RichText(b.text)
    }
}

private data class CalloutStyle(val emoji: String, val label: String, val color: Color)

private fun calloutStyle(s: String?) = when (s) {
    "tip" -> CalloutStyle("💡", "Tip", Color(0xFF22C55E))
    "analogy" -> CalloutStyle("🪄", "Analogy", Color(0xFFA855F7))
    "jargon" -> CalloutStyle("🗣️", "In the wild", Color(0xFF00B8D9))
    "warning" -> CalloutStyle("⚠️", "Watch out", Color(0xFFFFB020))
    "insight" -> CalloutStyle("✨", "Key insight", Color(0xFFFF5C8A))
    "example" -> CalloutStyle("🧪", "Example", Color(0xFF3B82F6))
    "history" -> CalloutStyle("📜", "History", Color(0xFFF97316))
    else -> CalloutStyle("📌", "Note", C.primary)
}

@Composable
private fun Callout(b: Block, accent: Color) {
    val st = calloutStyle(b.style)
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(16.dp))
            .background(st.color.copy(alpha = 0.09f))
            .border(1.dp, st.color.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    ) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(st.color))
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(st.emoji, fontSize = 18.sp)
                Spacer(Modifier.width(8.dp))
                Text(st.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = st.color)
                if (!b.title.isNullOrBlank()) {
                    Text("  ·  ", color = C.textFaint)
                    RichText(b.title, style = MaterialTheme.typography.titleSmall, color = C.text)
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                (b.text ?: "").split("\n\n").forEach { RichText(it.trim(), style = MaterialTheme.typography.bodyMedium, color = C.text.copy(alpha = 0.9f)) }
            }
        }
    }
}

@Composable
private fun TableBlock(b: Block, accent: Color) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, C.stroke, RoundedCornerShape(16.dp))
    ) {
        if (!b.title.isNullOrBlank()) {
            Text(b.title, style = MaterialTheme.typography.titleSmall, color = C.text, modifier = Modifier.padding(14.dp))
        }
        Row(Modifier.fillMaxWidth().background(lerpColor(C.surface2, accent, 0.25f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
            b.headers.forEachIndexed { i, h ->
                Text(h, style = MaterialTheme.typography.labelLarge, color = C.text, modifier = Modifier.weight(if (i == 0) 0.8f else 1f).padding(end = 10.dp))
            }
        }
        b.rows.forEachIndexed { r, row ->
            Row(
                Modifier.fillMaxWidth().background(if (r % 2 == 0) C.surface else C.bg2).padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                row.forEachIndexed { i, cell ->
                    RichText(
                        cell, style = MaterialTheme.typography.bodyMedium, color = if (i == 0) C.text else C.textDim,
                        modifier = Modifier.weight(if (i == 0) 0.8f else 1f).padding(end = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareBlock(b: Block, accent: Color) {
    val l = b.left ?: return
    val r = b.right ?: return
    if (!b.title.isNullOrBlank()) Text(b.title, style = MaterialTheme.typography.titleMedium, color = C.text, modifier = Modifier.padding(bottom = 10.dp))
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        CompareSide(l.title, l.points, accent, Modifier.weight(1f).fillMaxHeight())
        Box(Modifier.size(40.dp).clip(CircleShape).background(C.surface2).border(1.dp, C.stroke, CircleShape), contentAlignment = Alignment.Center) {
            Text("vs", style = MaterialTheme.typography.labelLarge, color = C.textDim)
        }
        CompareSide(r.title, r.points, C.primary2, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun CompareSide(title: String, points: List<String>, color: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(16.dp)).padding(18.dp)
    ) {
        RichText(title, style = MaterialTheme.typography.titleMedium, color = lerpColor(color, Color.White, 0.4f))
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            points.forEach {
                Row {
                    Text("•", color = color, modifier = Modifier.width(14.dp))
                    RichText(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
