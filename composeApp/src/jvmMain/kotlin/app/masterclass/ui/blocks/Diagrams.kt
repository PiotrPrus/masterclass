package app.masterclass.ui.blocks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.model.Block
import app.masterclass.model.DItem
import app.masterclass.model.TreeNode
import app.masterclass.ui.C
import app.masterclass.ui.RichText
import app.masterclass.ui.lerpColor
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

val Palette = listOf(
    Color(0xFF7C5CFF), Color(0xFF00B8D9), Color(0xFF22C55E), Color(0xFFFFB020),
    Color(0xFFFF5C8A), Color(0xFF3B82F6), Color(0xFFA855F7), Color(0xFF14B8A6),
)

fun paletteFor(accent: Color, i: Int): Color = if (i == 0) accent else Palette[(i + Palette.indexOfFirst { it == accent }.coerceAtLeast(0)) % Palette.size]

@Composable
fun DiagramFrame(label: String, title: String?, caption: String?, accent: Color, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(C.surface, C.bg2)))
            .border(1.dp, C.stroke, RoundedCornerShape(20.dp))
            .padding(22.dp)
    ) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
        if (!title.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = C.text)
        }
        Spacer(Modifier.height(18.dp))
        content()
        if (!caption.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            RichText(caption, style = MaterialTheme.typography.bodySmall, color = C.textFaint)
        }
    }
}

@Composable
fun NodeBox(label: String, sub: String?, color: Color, modifier: Modifier = Modifier, emphasis: Boolean = false) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp))
            .background(if (emphasis) Brush.linearGradient(listOf(color, lerpColor(color, Color.Black, 0.35f))) else Brush.linearGradient(listOf(lerpColor(C.surface2, color, 0.22f), lerpColor(C.surface, color, 0.10f))))
            .border(1.5.dp, color.copy(alpha = if (emphasis) 1f else 0.75f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            label, style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 16.sp), color = C.text,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        if (!sub.isNullOrBlank()) {
            Text(
                sub, style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 13.sp),
                color = if (emphasis) C.text.copy(alpha = 0.85f) else C.textDim, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DiagramBlock(b: Block, accent: Color) {
    val kind = b.kind ?: "flow"
    DiagramFrame("Diagram · $kind", b.title, b.caption, accent) {
        when (kind) {
            "flow" -> FlowDiagram(b.diagramItems(), accent)
            "stack" -> StackDiagram(b.diagramItems(), accent)
            "nested" -> NestedDiagram(b.diagramItems(), accent)
            "cycle" -> CycleDiagram(b.diagramItems(), b.center, accent)
            "hub" -> HubDiagram(b.diagramItems(), b.center ?: "", accent)
            "tree" -> b.root?.let { TreeDiagram(it, accent) }
            "graph" -> GraphDiagram(b, accent)
            else -> FlowDiagram(b.diagramItems(), accent)
        }
    }
}

// ------------------------------------------------------------------ flow / stack / nested

@Composable
fun FlowDiagram(items: List<DItem>, accent: Color) {
    if (items.isEmpty()) return
    val rows = if (items.size > 5) items.chunked((items.size + 1) / 2) else listOf(items)
    var index = 0
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        rows.forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (r > 0) { Text("↪", color = C.textFaint, fontSize = 20.sp); Spacer(Modifier.width(6.dp)) }
                row.forEachIndexed { i, it ->
                    val n = index++
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(24.dp).clip(RoundedCornerShape(50)).background(paletteFor(accent, n)),
                            contentAlignment = Alignment.Center,
                        ) { Text("${n + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.height(6.dp))
                        NodeBox(it.label, it.sub, paletteFor(accent, n), Modifier.fillMaxWidth().heightIn(min = 64.dp))
                    }
                    if (i < row.size - 1 || (r < rows.size - 1 && i == row.size - 1)) {
                        Text("→", color = C.textDim, fontSize = 22.sp, modifier = Modifier.padding(horizontal = 6.dp).padding(top = 30.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun StackDiagram(items: List<DItem>, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEachIndexed { i, it ->
            val c = paletteFor(accent, i)
            val inset = (items.size - 1 - i) * 0
            Row(
                Modifier.fillMaxWidth().padding(horizontal = inset.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(c.copy(alpha = 0.35f), c.copy(alpha = 0.08f))))
                    .border(1.dp, c.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${i + 1}", color = c, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.width(26.dp))
                Text(it.label, style = MaterialTheme.typography.titleSmall, color = C.text, modifier = Modifier.weight(0.4f))
                if (!it.sub.isNullOrBlank()) RichText(it.sub, style = MaterialTheme.typography.bodySmall, color = C.textDim, modifier = Modifier.weight(0.6f))
            }
        }
    }
}

@Composable
fun NestedDiagram(items: List<DItem>, accent: Color) {
    @Composable
    fun level(i: Int) {
        if (i >= items.size) return
        val c = paletteFor(accent, i)
        val last = i == items.size - 1
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(c.copy(alpha = if (last) 0.35f else 0.10f))
                .border(1.5.dp, c.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(items[i].label, style = MaterialTheme.typography.titleSmall, color = lerpColor(c, Color.White, 0.5f))
                if (!items[i].sub.isNullOrBlank()) {
                    Spacer(Modifier.width(10.dp))
                    RichText(items[i].sub!!, style = MaterialTheme.typography.bodySmall, color = C.textDim)
                }
            }
            if (!last) { Spacer(Modifier.height(10.dp)); Box(Modifier.padding(start = 18.dp)) { level(i + 1) } }
        }
    }
    level(0)
}

// ------------------------------------------------------------------ placed graphs (graph, cycle, hub, tree)

data class PNode(val id: String, val label: String, val sub: String?, val x: Float, val y: Float, val color: Color, val emphasis: Boolean = false, val round: Boolean = false)
data class PEdge(val from: String, val to: String, val label: String? = null, val dashed: Boolean = false, val arrow: Boolean = true, val color: Color = C.textDim)

@Composable
fun PlacedGraph(nodes: List<PNode>, edges: List<PEdge>, height: Dp, nodeWidthFraction: Float = 0.18f, maxNodeWidth: Dp = 180.dp, nodeHeight: Dp = 58.dp) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
        val w = maxWidth
        val nodeW = (w * nodeWidthFraction).coerceIn(70.dp, maxNodeWidth)
        val nodeH = nodeHeight
        val padX = nodeW / 2 + 2.dp
        val padY = nodeH / 2 + 2.dp
        fun cx(x: Float) = padX + (w - padX * 2) * x
        fun cy(y: Float) = padY + (maxHeight - padY * 2) * y
        val byId = nodes.associateBy { it.id }
        Canvas(Modifier.fillMaxSize()) {
            val hw = nodeW.toPx() / 2 + 4f
            val hh = nodeH.toPx() / 2 + 4f
            edges.forEach { e ->
                val a = byId[e.from] ?: return@forEach
                val b = byId[e.to] ?: return@forEach
                val ca = Offset(cx(a.x).toPx(), cy(a.y).toPx())
                val cb = Offset(cx(b.x).toPx(), cy(b.y).toPx())
                val start = boxEdge(ca, cb, hw, hh)
                val end = boxEdge(cb, ca, hw, hh)
                drawLine(
                    e.color.copy(alpha = 0.85f), start, end, strokeWidth = 2.2f, cap = StrokeCap.Round,
                    pathEffect = if (e.dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
                )
                if (e.arrow) arrowHead(end, start, e.color)
            }
        }
        nodes.forEach { n ->
            NodeBox(
                n.label, n.sub, n.color, emphasis = n.emphasis,
                modifier = Modifier.offset(cx(n.x) - nodeW / 2, cy(n.y) - nodeH / 2).width(nodeW).height(nodeH),
            )
        }
        // edge labels on top of nodes so short edges never hide them
        Canvas(Modifier.fillMaxSize()) {
            val hw = nodeW.toPx() / 2 + 4f
            val hh = nodeH.toPx() / 2 + 4f
            edges.forEach { e ->
                if (e.label.isNullOrBlank()) return@forEach
                val a = byId[e.from] ?: return@forEach
                val b = byId[e.to] ?: return@forEach
                val ca = Offset(cx(a.x).toPx(), cy(a.y).toPx())
                val cb = Offset(cx(b.x).toPx(), cy(b.y).toPx())
                val start = boxEdge(ca, cb, hw, hh)
                val end = boxEdge(cb, ca, hw, hh)
                val mid = Offset((start.x + end.x) / 2, (start.y + end.y) / 2)
                val layout = measurer.measure(e.label, TextStyle(fontSize = 10.5.sp, color = C.text))
                val tl = Offset(mid.x - layout.size.width / 2f, mid.y - layout.size.height / 2f)
                drawRoundRect(C.bg, tl - Offset(5f, 3f), Size(layout.size.width + 10f, layout.size.height + 6f), CornerRadius(8f))
                drawRoundRect(C.stroke, tl - Offset(5f, 3f), Size(layout.size.width + 10f, layout.size.height + 6f), CornerRadius(8f), style = Stroke(1f))
                drawText(layout, topLeft = tl)
            }
        }
    }
}

private fun boxEdge(from: Offset, to: Offset, hw: Float, hh: Float): Offset {
    val dx = to.x - from.x
    val dy = to.y - from.y
    if (dx == 0f && dy == 0f) return from
    val tx = if (dx != 0f) hw / abs(dx) else Float.MAX_VALUE
    val ty = if (dy != 0f) hh / abs(dy) else Float.MAX_VALUE
    val t = min(tx, ty).coerceAtMost(0.5f)
    return Offset(from.x + dx * t, from.y + dy * t)
}

private fun DrawScope.arrowHead(tip: Offset, from: Offset, color: Color) {
    val ang = atan2(tip.y - from.y, tip.x - from.x)
    val len = 12f
    val spread = 0.45f
    val p = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(tip.x - len * cos(ang - spread), tip.y - len * sin(ang - spread))
        lineTo(tip.x - len * cos(ang + spread), tip.y - len * sin(ang + spread))
        close()
    }
    drawPath(p, color)
}

@Composable
fun GraphDiagram(b: Block, accent: Color) {
    val h = (b.height ?: 60f).coerceIn(30f, 110f)
    if (b.nodes.isEmpty()) return
    // normalise coordinates to the used range so the diagram fills its box
    val xs = b.nodes.map { it.x }; val ys = b.nodes.map { it.y }
    val minX = xs.min(); val maxX = xs.max(); val minY = ys.min(); val maxY = ys.max()
    fun nx(x: Float) = if (maxX - minX < 1f) 0.5f else (x - minX) / (maxX - minX)
    fun ny(y: Float) = if (maxY - minY < 1f) 0.5f else (y - minY) / (maxY - minY)
    // rows = clusters of similar y; used to pick a sensible height
    val rows = ys.sorted().fold(mutableListOf<Float>()) { acc, y -> if (acc.isEmpty() || y - acc.last() > 8f) acc += y; acc }.size
    val heightDp = (rows * 105f + 20f).coerceIn(150f, h * 6.2f).coerceAtLeast(if (rows > 1) 200f else 110f)
    // smallest horizontal gap between nodes on (roughly) the same row, as a fraction of the width
    val yTol = 0.55f / rows.coerceAtLeast(1)
    var minGap = 1f
    for (i in b.nodes.indices) for (j in i + 1 until b.nodes.size) {
        val a = b.nodes[i]; val c = b.nodes[j]
        if (abs(ny(a.y) - ny(c.y)) < yTol) minGap = min(minGap, abs(nx(a.x) - nx(c.x)))
    }
    val many = b.nodes.size > 8
    val fraction = min(if (many) 0.15f else 0.18f, (minGap * 0.8f - 0.012f).coerceAtLeast(0.09f))
    val nodes = b.nodes.mapIndexed { i, n -> PNode(n.id, n.label, n.sub, nx(n.x), ny(n.y), paletteFor(accent, i % 4)) }
    val edges = b.edges.map { PEdge(it.from, it.to, it.label, it.dashed) }
    PlacedGraph(nodes, edges, height = heightDp.dp, nodeWidthFraction = fraction, nodeHeight = if (many || rows > 4) 50.dp else 58.dp)
}

@Composable
fun CycleDiagram(items: List<DItem>, center: String?, accent: Color) {
    val n = items.size
    if (n == 0) return
    val nodes = items.mapIndexed { i, it ->
        val a = -Math.PI / 2 + 2 * Math.PI * i / n
        PNode("n$i", it.label, it.sub, (0.5 + 0.42 * cos(a)).toFloat(), (0.5 + 0.42 * sin(a)).toFloat(), paletteFor(accent, i))
    }.toMutableList()
    val edges = (0 until n).map { PEdge("n$it", "n${(it + 1) % n}", color = C.textDim) }
    if (!center.isNullOrBlank()) nodes += PNode("c", center, null, 0.5f, 0.5f, accent, emphasis = true)
    PlacedGraph(nodes, edges, height = if (n <= 4) 330.dp else 400.dp, nodeWidthFraction = 0.2f)
}

@Composable
fun HubDiagram(items: List<DItem>, center: String, accent: Color) {
    val n = items.size
    val nodes = items.mapIndexed { i, it ->
        val a = -Math.PI / 2 + 2 * Math.PI * i / maxOf(n, 1)
        PNode("n$i", it.label, it.sub, (0.5 + 0.45 * cos(a)).toFloat(), (0.5 + 0.43 * sin(a)).toFloat(), paletteFor(accent, i + 1))
    } + PNode("c", center, null, 0.5f, 0.5f, accent, emphasis = true)
    val edges = items.indices.map { PEdge("c", "n$it", arrow = false, color = accent) }
    PlacedGraph(nodes, edges, height = if (n <= 4) 320.dp else 400.dp, nodeWidthFraction = 0.19f)
}

@Composable
fun TreeDiagram(root: TreeNode, accent: Color) {
    // layout: leaves get consecutive slots, parents centered over children
    fun leaves(t: TreeNode): Int = if (t.children.isEmpty()) 1 else t.children.sumOf { leaves(it) }
    fun depth(t: TreeNode): Int = 1 + (t.children.maxOfOrNull { depth(it) } ?: 0)
    val totalLeaves = leaves(root)
    val d = depth(root)
    fun maxSub(t: TreeNode): Int = maxOf(t.sub?.length ?: 0, t.label.length, t.children.maxOfOrNull { maxSub(it) } ?: 0)
    // wide trees with long text get cramped boxes: show them as an indented outline instead
    if (totalLeaves > 8 || (totalLeaves > 5 && maxSub(root) > 20)) { OutlineTree(root, accent); return }
    val nodes = mutableListOf<PNode>()
    val edges = mutableListOf<PEdge>()
    var slot = 0
    var counter = 0
    fun place(t: TreeNode, level: Int, colorIdx: Int): Pair<String, Float> {
        val id = "t${counter++}"
        val x: Float = if (t.children.isEmpty()) {
            (slot++ + 0.5f) / totalLeaves
        } else {
            val kids = t.children.mapIndexed { i, c -> place(c, level + 1, if (level == 0) i + 1 else colorIdx) }
            kids.forEach { edges += PEdge(id, it.first, color = C.textDim) }
            kids.map { it.second }.average().toFloat()
        }
        val y = if (d == 1) 0.5f else level.toFloat() / (d - 1)
        nodes += PNode(id, t.label, t.sub, ((x - 0.5f) * 1.0f + 0.5f).coerceIn(0f, 1f), y, paletteFor(accent, colorIdx), emphasis = level == 0)
        return id to x
    }
    place(root, 0, 0)
    // normalise x so that the extreme nodes touch the edges
    val minX = nodes.minOf { it.x }; val maxX = nodes.maxOf { it.x }
    val norm = nodes.map { it.copy(x = if (maxX > minX) (it.x - minX) / (maxX - minX) else 0.5f) }
    PlacedGraph(norm, edges, height = (d * 105).dp.coerceAtLeast(160.dp), nodeWidthFraction = (0.9f / totalLeaves).coerceIn(0.1f, 0.24f), maxNodeWidth = 200.dp)
}

@Composable
private fun OutlineTree(root: TreeNode, accent: Color) {
    @Composable
    fun node(t: TreeNode, level: Int, idx: Int) {
        val c = paletteFor(accent, idx)
        Row(Modifier.padding(start = (level * 26).dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (level > 0) Text("└─ ", color = C.textFaint)
            NodeBox(t.label, t.sub, c, Modifier.widthIn(220.dp), emphasis = level == 0)
        }
        t.children.forEachIndexed { i, ch -> node(ch, level + 1, if (level == 0) i + 1 else idx) }
    }
    Column { node(root, 0, 0) }
}

private fun Modifier.widthIn(min: Dp) = this.then(Modifier.width(min))

@Suppress("unused")
private fun dist(a: Offset, b: Offset) = sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y))
