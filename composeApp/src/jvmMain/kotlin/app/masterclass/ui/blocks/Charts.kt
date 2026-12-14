package app.masterclass.ui.blocks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.model.Block
import app.masterclass.ui.C
import app.masterclass.ui.Dot
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private fun fmt(v: Float): String = if (v == v.toInt().toFloat()) v.toInt().toString() else "%.2f".format(v).trimEnd('0').trimEnd('.')

@Composable
fun Legend(names: List<Pair<String, Color>>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        names.forEach { (n, c) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(c, 10.dp); Spacer(Modifier.width(6.dp))
                Text(n, style = MaterialTheme.typography.bodySmall, color = C.textDim)
            }
        }
    }
}

private fun DrawScope.axes(m: TextMeasurer, left: Float, top: Float, right: Float, bottom: Float, xLabel: String?, yLabel: String?) {
    val grid = C.stroke.copy(alpha = 0.5f)
    for (i in 0..4) {
        val y = top + (bottom - top) * i / 4
        drawLine(grid, Offset(left, y), Offset(right, y), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)))
        val x = left + (right - left) * i / 4
        drawLine(grid, Offset(x, top), Offset(x, bottom), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)))
    }
    drawLine(C.textFaint, Offset(left, bottom), Offset(right, bottom), 1.5f)
    drawLine(C.textFaint, Offset(left, top), Offset(left, bottom), 1.5f)
    val st = TextStyle(fontSize = 11.sp, color = C.textFaint)
    if (!xLabel.isNullOrBlank()) {
        val l = m.measure(xLabel, st)
        drawText(l, topLeft = Offset(right - l.size.width, bottom + 6f))
    }
    if (!yLabel.isNullOrBlank()) {
        val l = m.measure(yLabel, st)
        drawText(l, topLeft = Offset(left + 6f, top - l.size.height - 2f))
    }
}

@Composable
fun ScatterBlock(b: Block, accent: Color, height: Dp = 380.dp) {
    val m = rememberTextMeasurer()
    val groups = b.points.mapNotNull { it.group }.distinct()
    val colorOf = { g: String? -> if (g == null) accent else Palette[(groups.indexOf(g) + 1) % Palette.size] }
    var shown by remember(b) { mutableStateOf(false) }
    LaunchedEffect(b) { shown = true }
    val t by animateFloatAsState(if (shown) 1f else 0f, tween(900))
    DiagramFrame("Vector space", b.title, b.caption, accent) {
        if (b.points.isEmpty()) return@DiagramFrame
        val minX = min(b.points.minOf { it.x }, -1f); val maxX = max(b.points.maxOf { it.x }, 1f)
        val minY = min(b.points.minOf { it.y }, -1f); val maxY = max(b.points.maxOf { it.y }, 1f)
        val padX = (maxX - minX) * 0.08f; val padY = (maxY - minY) * 0.1f
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val left = 20f; val top = 24f; val right = size.width - 20f; val bottom = size.height - 26f
            axes(m, left, top, right, bottom, b.xLabel, b.yLabel)
            fun px(x: Float) = left + (x - (minX - padX)) / ((maxX + padX) - (minX - padX)) * (right - left)
            fun py(y: Float) = bottom - (y - (minY - padY)) / ((maxY + padY) - (minY - padY)) * (bottom - top)
            val byLabel = b.points.associateBy { it.label }
            b.arrows.forEach { a ->
                val p1 = byLabel[a.from] ?: return@forEach
                val p2 = byLabel[a.to] ?: return@forEach
                val s = Offset(px(p1.x), py(p1.y)); val e0 = Offset(px(p2.x), py(p2.y))
                val e = s + (e0 - s) * t
                drawLine(C.gold.copy(alpha = 0.9f), s, e, 2.5f, cap = StrokeCap.Round)
                val ang = atan2(e.y - s.y, e.x - s.x)
                val path = Path().apply {
                    moveTo(e.x, e.y)
                    lineTo(e.x - 13f * cos(ang - 0.45f), e.y - 13f * sin(ang - 0.45f))
                    lineTo(e.x - 13f * cos(ang + 0.45f), e.y - 13f * sin(ang + 0.45f)); close()
                }
                drawPath(path, C.gold)
            }
            b.points.forEach { p ->
                val c = colorOf(p.group)
                val o = Offset(px(p.x), py(p.y))
                drawCircle(c.copy(alpha = 0.25f), 13f * t, o)
                drawCircle(c, 6f * t, o)
                val l = m.measure(p.label, TextStyle(fontSize = 12.sp, color = C.text, fontWeight = FontWeight.Medium))
                val tx = (o.x + 10f).coerceAtMost(right - l.size.width.toFloat())
                drawText(l, topLeft = Offset(tx, o.y - l.size.height - 4f), alpha = t)
            }
        }
        if (groups.isNotEmpty()) { Spacer(Modifier.height(10.dp)); Legend(groups.map { it to colorOf(it) }) }
    }
}

@Composable
fun LineChartBlock(b: Block, accent: Color) {
    val m = rememberTextMeasurer()
    var shown by remember(b) { mutableStateOf(false) }
    LaunchedEffect(b) { shown = true }
    val t by animateFloatAsState(if (shown) 1f else 0f, tween(1200))
    DiagramFrame("Chart", b.title, b.caption, accent) {
        val all = b.series.flatMap { it.points }.filter { it.size >= 2 }
        if (all.isEmpty()) return@DiagramFrame
        val minX = all.minOf { it[0] }; val maxX = all.maxOf { it[0] }
        val minY = min(0f, all.minOf { it[1] }); val maxY = all.maxOf { it[1] }
        Canvas(Modifier.fillMaxWidth().height(300.dp)) {
            val left = 44f; val top = 24f; val right = size.width - 16f; val bottom = size.height - 26f
            axes(m, left, top, right, bottom, b.xLabel, b.yLabel)
            val st = TextStyle(fontSize = 10.sp, color = C.textFaint)
            for (i in 0..4) {
                val v = minY + (maxY - minY) * (4 - i) / 4
                val l = m.measure(fmt(v), st)
                drawText(l, topLeft = Offset(left - l.size.width - 6f, top + (bottom - top) * i / 4 - l.size.height / 2))
            }
            fun px(x: Float) = left + (x - minX) / max(maxX - minX, 1e-6f) * (right - left)
            fun py(y: Float) = bottom - (y - minY) / max(maxY - minY, 1e-6f) * (bottom - top)
            b.series.forEachIndexed { i, s ->
                val c = if (i == 0) accent else Palette[(i + 1) % Palette.size]
                val pts = s.points.filter { it.size >= 2 }.sortedBy { it[0] }
                if (pts.isEmpty()) return@forEachIndexed
                val clipX = left + (right - left) * t
                val path = Path()
                pts.forEachIndexed { j, p ->
                    val o = Offset(px(p[0]), py(p[1]))
                    if (j == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
                }
                clipRectSafe(left, clipX) { drawPath(path, c, style = Stroke(3.5f, cap = StrokeCap.Round)) }
                pts.forEach { p -> val o = Offset(px(p[0]), py(p[1])); if (o.x <= clipX) drawCircle(c, 3.5f, o) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Legend(b.series.mapIndexed { i, s -> s.name to (if (i == 0) accent else Palette[(i + 1) % Palette.size]) })
    }
}

private inline fun DrawScope.clipRectSafe(l: Float, r: Float, block: DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.canvas.clipRect(l - 6f, 0f, r + 6f, size.height)
    block()
    drawContext.canvas.restore()
}

@Composable
fun BarChartBlock(b: Block, accent: Color) {
    var shown by remember(b) { mutableStateOf(false) }
    LaunchedEffect(b) { shown = true }
    val t by animateFloatAsState(if (shown) 1f else 0f, tween(900))
    DiagramFrame("Chart", b.title, b.caption, accent) {
        val maxV = b.bars.maxOfOrNull { it.value }?.takeIf { it > 0 } ?: 1f
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            b.bars.forEachIndexed { i, bar ->
                val c = if (bar.value == maxV) accent else Palette[(i + 1) % Palette.size].copy(alpha = 0.8f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(bar.label, style = MaterialTheme.typography.bodyMedium, color = C.text, modifier = Modifier.width(170.dp), maxLines = 2)
                    Box(Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(8.dp)).background(C.surface2)) {
                        Box(
                            Modifier.fillMaxWidth((bar.value / maxV * t).coerceIn(0.01f, 1f)).height(26.dp).clip(RoundedCornerShape(8.dp))
                                .background(Brush.horizontalGradient(listOf(c.copy(alpha = 0.7f), c)))
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(fmt(bar.value) + (b.unit ?: ""), style = MaterialTheme.typography.labelLarge, color = C.textDim, modifier = Modifier.width(64.dp))
                }
            }
        }
    }
}

/** Small reusable chart for stats screens: values over labeled x. */
@Composable
fun MiniBars(values: List<Pair<String, Float>>, color: Color, height: Dp = 140.dp, highlightLast: Boolean = true) {
    val m = rememberTextMeasurer()
    val maxV = values.maxOfOrNull { it.second }?.takeIf { it > 0 } ?: 1f
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val t by animateFloatAsState(if (shown) 1f else 0f, tween(800))
    Canvas(Modifier.fillMaxWidth().height(height)) {
        val n = values.size
        if (n == 0) return@Canvas
        val labelH = 18f
        val slot = size.width / n
        val bw = slot * 0.6f
        values.forEachIndexed { i, (label, v) ->
            val h = (size.height - labelH - 18f) * (v / maxV) * t
            val x = i * slot + (slot - bw) / 2
            val c = if (highlightLast && i == n - 1) C.gold else color
            drawRoundRect(C.surface2, Offset(x, 14f), androidx.compose.ui.geometry.Size(bw, size.height - labelH - 18f), androidx.compose.ui.geometry.CornerRadius(6f))
            if (h > 0) drawRoundRect(
                Brush.verticalGradient(listOf(c, c.copy(alpha = 0.5f)), startY = size.height - labelH - h - 4f, endY = size.height - labelH),
                Offset(x, size.height - labelH - 4f - h), androidx.compose.ui.geometry.Size(bw, h), androidx.compose.ui.geometry.CornerRadius(6f),
            )
            if (v > 0) {
                val vl = m.measure(fmt(v), TextStyle(fontSize = 9.sp, color = C.textDim))
                drawText(vl, topLeft = Offset(x + bw / 2 - vl.size.width / 2, (size.height - labelH - 4f - h - vl.size.height).coerceAtLeast(0f)))
            }
            val l = m.measure(label, TextStyle(fontSize = 9.sp, color = C.textFaint))
            drawText(l, topLeft = Offset(x + bw / 2 - l.size.width / 2, size.height - labelH + 2f))
        }
    }
}

/** Line of values (0..100 scores etc.). */
@Composable
fun MiniLine(values: List<Float>, color: Color, height: Dp = 140.dp, maxValue: Float? = null) {
    Canvas(Modifier.fillMaxWidth().height(height)) {
        if (values.isEmpty()) return@Canvas
        val maxV = maxValue ?: values.max().coerceAtLeast(1f)
        val step = if (values.size > 1) size.width / (values.size - 1) else 0f
        for (i in 0..4) {
            val y = size.height * i / 4
            drawLine(C.stroke.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)))
        }
        val pts = values.mapIndexed { i, v -> Offset(if (values.size == 1) size.width / 2 else i * step, size.height - (v / maxV) * (size.height - 8f) - 4f) }
        val fill = Path().apply {
            moveTo(pts.first().x, size.height)
            pts.forEach { lineTo(it.x, it.y) }
            lineTo(pts.last().x, size.height); close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent)))
        val line = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        drawPath(line, color, style = Stroke(3f, cap = StrokeCap.Round))
        pts.forEach { drawCircle(C.bg, 5f, it); drawCircle(color, 3.5f, it) }
    }
}

/** Radar chart for module mastery. */
@Composable
fun Radar(labels: List<String>, values: List<Float>, color: Color, height: Dp = 320.dp) {
    val m = rememberTextMeasurer()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val t by animateFloatAsState(if (shown) 1f else 0f, tween(1000))
    Canvas(Modifier.fillMaxWidth().height(height)) {
        val n = labels.size
        if (n < 3) return@Canvas
        val c = Offset(size.width / 2, size.height / 2)
        val r = min(size.width, size.height) / 2 - 46f
        fun pt(i: Int, f: Float): Offset {
            val a = -Math.PI / 2 + 2 * Math.PI * i / n
            return Offset(c.x + (r * f * cos(a)).toFloat(), c.y + (r * f * sin(a)).toFloat())
        }
        for (ring in 1..4) {
            val p = Path().apply { for (i in 0 until n) { val o = pt(i, ring / 4f); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
            drawPath(p, C.stroke, style = Stroke(1f))
        }
        for (i in 0 until n) drawLine(C.stroke, c, pt(i, 1f), 1f)
        val poly = Path().apply { for (i in 0 until n) { val o = pt(i, (values.getOrElse(i) { 0f } * t).coerceIn(0.02f, 1f)); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
        drawPath(poly, color.copy(alpha = 0.3f))
        drawPath(poly, color, style = Stroke(2.5f))
        for (i in 0 until n) {
            drawCircle(color, 4f, pt(i, (values.getOrElse(i) { 0f } * t).coerceIn(0.02f, 1f)))
            val l = m.measure(labels[i], TextStyle(fontSize = 11.sp, color = C.textDim))
            val o = pt(i, 1.13f)
            drawText(l, topLeft = Offset(o.x - l.size.width / 2, o.y - l.size.height / 2))
        }
    }
}
