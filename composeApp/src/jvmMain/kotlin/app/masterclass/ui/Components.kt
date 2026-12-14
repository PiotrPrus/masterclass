package app.masterclass.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Parses **bold**, *italic*, `code` into an AnnotatedString. */
fun rich(text: String, accent: Color = C.primary2): AnnotatedString = buildAnnotatedString {
    var i = 0
    val s = text
    while (i < s.length) {
        when {
            s.startsWith("**", i) -> {
                val end = s.indexOf("**", i + 2)
                if (end > i) { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = C.text)) { append(s.substring(i + 2, end)) }; i = end + 2 }
                else { append("**"); i += 2 }
            }
            s[i] == '`' -> {
                val end = s.indexOf('`', i + 1)
                if (end > i) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = accent, background = Color(0x2200D1FF), fontSize = 0.92.em)) {
                        append(" ${s.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else { append('`'); i++ }
            }
            s[i] == '*' && i + 1 < s.length && s[i + 1] != ' ' -> {
                val end = s.indexOf('*', i + 1)
                if (end > i) { withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(s.substring(i + 1, end)) }; i = end + 1 }
                else { append('*'); i++ }
            }
            else -> { append(s[i]); i++ }
        }
    }
}

private val Double.em get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Em)

@Composable
fun RichText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = C.textDim,
    maxLines: Int = Int.MAX_VALUE,
) {
    val annotated = remember(text) { rich(text) }
    Text(annotated, modifier = modifier, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = C.surface,
    border: Color = C.stroke,
    radius: Dp = 18.dp,
    padding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val b = if (onClick != null && hovered) border.copy(alpha = 1f).let { lerpColor(it, C.primary, 0.6f) } else border
    Column(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(color)
            .border(1.dp, b, RoundedCornerShape(radius))
            .hoverable(interaction)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

fun lerpColor(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t,
    a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t,
)

@Composable
fun ProgressBar(value: Float, modifier: Modifier = Modifier, color: Color = C.primary, color2: Color? = null, height: Dp = 8.dp, track: Color = C.surface2) {
    val anim by animateFloatAsState(value.coerceIn(0f, 1f), tween(700))
    Box(modifier.height(height).clip(RoundedCornerShape(height)).background(track)) {
        Box(
            Modifier.fillMaxWidth(anim).height(height).clip(RoundedCornerShape(height))
                .background(Brush.horizontalGradient(listOf(color, color2 ?: lerpColor(color, Color.White, 0.25f))))
        )
    }
}

@Composable
fun Ring(
    value: Float,
    size: Dp,
    stroke: Dp = 10.dp,
    color: Color = C.primary,
    color2: Color = C.primary2,
    track: Color = C.surface2,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val anim by animateFloatAsState(value.coerceIn(0f, 1f), tween(900))
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = stroke.toPx()
            val d = this.size.minDimension - sw
            val tl = Offset(sw / 2, sw / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
            drawArc(
                Brush.sweepGradient(listOf(color, color2, color)), -90f, 360f * anim, false, tl, Size(d, d),
                style = Stroke(sw, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

@Composable
fun Chip(text: String, color: Color = C.primary, modifier: Modifier = Modifier, filled: Boolean = false) {
    Box(
        modifier.clip(RoundedCornerShape(50))
            .background(if (filled) color else color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = if (filled) Color.White else lerpColor(color, Color.White, 0.35f))
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = C.text, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = C.primary, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White, disabledContainerColor = C.surface2, disabledContentColor = C.textFaint),
        contentPadding = PaddingValues(horizontal = 22.dp),
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = C.textDim, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier.height(42.dp), shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, C.stroke),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 18.dp),
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun IconBadge(emoji: String, color: Color, size: Dp = 44.dp, locked: Boolean = false) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 3.2f))
            .background(if (locked) C.surface2 else color.copy(alpha = 0.18f))
            .border(1.dp, if (locked) C.stroke else color.copy(alpha = 0.5f), RoundedCornerShape(size / 3.2f)),
        contentAlignment = Alignment.Center,
    ) { Text(if (locked) "🔒" else emoji, fontSize = (size.value * 0.45f).sp) }
}

@Composable
fun StatTile(label: String, value: String, emoji: String, color: Color, modifier: Modifier = Modifier, sub: String? = null) {
    Panel(modifier, padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(emoji, color, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(value, style = MaterialTheme.typography.headlineSmall, color = C.text)
                Text(label, style = MaterialTheme.typography.bodySmall, color = C.textDim)
            }
        }
        if (sub != null) {
            Spacer(Modifier.height(8.dp))
            Text(sub, style = MaterialTheme.typography.bodySmall, color = C.textFaint)
        }
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Box(Modifier.size(size).clip(CircleShape).background(color))

@Composable
fun EmptyHint(text: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = C.textFaint, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SpacedRow(gap: Dp = 16.dp, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap), content = content)
