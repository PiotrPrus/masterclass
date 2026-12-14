package app.masterclass.ui.blocks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.model.Block
import app.masterclass.model.Question
import app.masterclass.ui.C
import app.masterclass.ui.Chip
import app.masterclass.ui.GhostButton
import app.masterclass.ui.PrimaryButton
import app.masterclass.ui.RichText
import app.masterclass.ui.lerpColor

/** Callback when an exercise is completed successfully; returns XP awarded (0 if already rewarded). */
typealias OnExerciseDone = (key: String) -> Int

@Composable
fun ExerciseFrame(label: String, emoji: String, title: String?, accent: Color, xpBadge: Int?, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(lerpColor(C.surface, accent, 0.06f))
            .border(1.5.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 18.sp)
            Spacer(Modifier.width(8.dp))
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.weight(1f))
            if (xpBadge != null && xpBadge > 0) Chip("+$xpBadge XP", C.gold, filled = false)
        }
        if (!title.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            RichText(title, style = MaterialTheme.typography.titleMedium, color = C.text)
        }
        Spacer(Modifier.height(16.dp))
        content()
    }
}

// ------------------------------------------------------------------ flashcards

@Composable
fun FlashcardsBlock(b: Block, accent: Color, key: String, onDone: OnExerciseDone) {
    var index by remember { mutableStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    val seen = remember { mutableStateListOf<Int>() }
    var xp by remember { mutableStateOf<Int?>(null) }
    val rot by animateFloatAsState(if (flipped) 180f else 0f, tween(450))
    val cards = b.cards
    if (cards.isEmpty()) return
    ExerciseFrame("Flashcards · ${index + 1}/${cards.size}", "🃏", b.title, accent, xp) {
        val card = cards[index]
        Box(
            Modifier.fillMaxWidth().heightIn(min = 170.dp)
                .graphicsLayer { rotationX = rot; cameraDistance = 14f * density }
                .clip(RoundedCornerShape(18.dp))
                .background(if (rot <= 90f) lerpColor(C.surface2, accent, 0.25f) else lerpColor(C.surface2, C.primary2, 0.18f))
                .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .clickable {
                    flipped = !flipped
                    if (index !in seen) seen += index
                    if (seen.size == cards.size && xp == null) xp = onDone(key)
                }
                .padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (rot <= 90f) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RichText(card.front, style = MaterialTheme.typography.headlineSmall, color = C.text)
                    Spacer(Modifier.height(10.dp))
                    Text("click to flip", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
                }
            } else {
                Box(Modifier.graphicsLayer { rotationX = 180f }) {
                    RichText(card.back, style = MaterialTheme.typography.bodyLarge, color = C.text)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton("← Prev", { if (index > 0) { index--; flipped = false } }, enabled = index > 0)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cards.indices.forEach { i ->
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (i == index) accent else if (i in seen) accent.copy(alpha = 0.45f) else C.stroke))
                }
            }
            Spacer(Modifier.weight(1f))
            GhostButton("Next →", { if (index < cards.size - 1) { index++; flipped = false } }, enabled = index < cards.size - 1)
        }
    }
}

// ------------------------------------------------------------------ match

@Composable
fun MatchBlock(b: Block, accent: Color, key: String, onDone: OnExerciseDone) {
    val pairs = b.pairs
    val rightOrder = remember(b) { pairs.indices.shuffled() }
    var selectedLeft by remember { mutableStateOf<Int?>(null) }
    val matched = remember { mutableStateListOf<Int>() }
    var wrongFlash by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var mistakes by remember { mutableStateOf(0) }
    var xp by remember { mutableStateOf<Int?>(null) }
    ExerciseFrame("Match the pairs", "🔗", b.title ?: "Match each term with its meaning", accent, xp) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(0.4f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pairs.forEachIndexed { i, p ->
                    val done = i in matched
                    val sel = selectedLeft == i
                    val wrong = wrongFlash?.first == i
                    MatchTile(p.left, done, sel, wrong, accent, bold = true) { if (!done) { selectedLeft = i; wrongFlash = null } }
                }
            }
            Column(Modifier.weight(0.6f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rightOrder.forEach { j ->
                    val done = j in matched
                    val wrong = wrongFlash?.second == j
                    MatchTile(pairs[j].right, done, false, wrong, accent) {
                        val l = selectedLeft ?: return@MatchTile
                        if (done) return@MatchTile
                        if (l == j) {
                            matched += j; selectedLeft = null; wrongFlash = null
                            if (matched.size == pairs.size && xp == null) xp = onDone(key)
                        } else { wrongFlash = l to j; mistakes++ }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            when {
                matched.size == pairs.size -> "✅ All matched" + if (mistakes == 0) " — flawless!" else " ($mistakes mistake${if (mistakes == 1) "" else "s"})"
                selectedLeft == null -> "Pick a term on the left, then its meaning on the right."
                else -> "Now choose the matching meaning →"
            },
            style = MaterialTheme.typography.bodySmall, color = if (matched.size == pairs.size) C.success else C.textFaint,
        )
    }
}

@Composable
private fun MatchTile(text: String, done: Boolean, selected: Boolean, wrong: Boolean, accent: Color, bold: Boolean = false, onClick: () -> Unit) {
    val bg by animateColorAsState(
        when {
            done -> C.success.copy(alpha = 0.18f)
            wrong -> C.error.copy(alpha = 0.2f)
            selected -> accent.copy(alpha = 0.3f)
            else -> C.surface2
        }
    )
    val border = when { done -> C.success; wrong -> C.error; selected -> accent; else -> C.stroke }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        RichText(text, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, color = if (done) C.text else C.textDim)
    }
}

// ------------------------------------------------------------------ order

@Composable
fun OrderBlock(b: Block, accent: Color, key: String, onDone: OnExerciseDone) {
    val correct = b.stringItems()
    val shuffled = remember(b) { correct.indices.shuffled().let { if (it == correct.indices.toList() && it.size > 1) it.reversed() else it } }
    val picked = remember { mutableStateListOf<Int>() }
    var checked by remember { mutableStateOf(false) }
    var xp by remember { mutableStateOf<Int?>(null) }
    val allPicked = picked.size == correct.size
    val isRight = allPicked && picked.toList() == correct.indices.toList()
    ExerciseFrame("Put in order", "🔢", b.title, accent, xp) {
        if (!b.prompt.isNullOrBlank()) { RichText(b.prompt, style = MaterialTheme.typography.bodyMedium); Spacer(Modifier.height(12.dp)) }
        Text("Your sequence", style = MaterialTheme.typography.labelMedium, color = C.textFaint)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            picked.forEachIndexed { pos, idx ->
                val ok = checked && idx == pos
                val bad = checked && idx != pos
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(when { ok -> C.success.copy(alpha = 0.16f); bad -> C.error.copy(alpha = 0.16f); else -> accent.copy(alpha = 0.16f) })
                        .border(1.dp, when { ok -> C.success; bad -> C.error; else -> accent.copy(alpha = 0.6f) }, RoundedCornerShape(12.dp))
                        .clickable(enabled = !checked) { picked.removeAt(pos) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${pos + 1}", fontWeight = FontWeight.Bold, color = accent, modifier = Modifier.width(26.dp))
                    RichText(correct[idx], style = MaterialTheme.typography.bodyMedium, color = C.text, modifier = Modifier.weight(1f))
                    if (checked) Text(if (ok) "✓" else "✗", color = if (ok) C.success else C.error, fontWeight = FontWeight.Bold)
                }
            }
            if (picked.isEmpty()) Text("Click items below in the right order…", style = MaterialTheme.typography.bodySmall, color = C.textFaint)
        }
        if (!allPicked) {
            Spacer(Modifier.height(14.dp))
            Text("Available", style = MaterialTheme.typography.labelMedium, color = C.textFaint)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shuffled.filter { it !in picked }.forEach { idx ->
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.surface2)
                            .border(1.dp, C.stroke, RoundedCornerShape(12.dp)).clickable { picked += idx }.padding(12.dp)
                    ) { RichText(correct[idx], style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!checked) PrimaryButton("Check order", {
                checked = true
                if (isRight && xp == null) xp = onDone(key)
            }, color = accent, enabled = allPicked)
            GhostButton("Reset", { picked.clear(); checked = false })
            if (checked) Text(
                if (isRight) "🎉 Perfect order!" else "Not quite — green items are in the right spot. Reset and try again.",
                color = if (isRight) C.success else C.warning, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

// ------------------------------------------------------------------ reflect

@Composable
fun ReflectBlock(b: Block, accent: Color, key: String, note: String, onNote: (String) -> Unit, onDone: OnExerciseDone) {
    var text by remember { mutableStateOf(note) }
    var revealed by remember { mutableStateOf(false) }
    var xp by remember { mutableStateOf<Int?>(null) }
    ExerciseFrame("Think about it", "💭", b.prompt, accent, xp) {
        OutlinedTextField(
            value = text, onValueChange = { text = it; onNote(it) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp),
            placeholder = { Text("Write your answer in your own words (saved automatically)…", color = C.textFaint) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent, unfocusedBorderColor = C.stroke, focusedTextColor = C.text, unfocusedTextColor = C.text,
                cursorColor = accent,
            ),
            shape = RoundedCornerShape(14.dp),
        )
        Spacer(Modifier.height(12.dp))
        if (!revealed) {
            PrimaryButton("Reveal model answer", {
                revealed = true
                if (text.trim().length >= 15 && xp == null) xp = onDone(key)
            }, color = accent)
            if (text.trim().length < 15) Text("Tip: write at least a sentence first to earn XP.", style = MaterialTheme.typography.bodySmall, color = C.textFaint, modifier = Modifier.padding(top = 6.dp))
        }
        AnimatedVisibility(revealed, enter = fadeIn() + expandVertically()) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.success.copy(alpha = 0.10f))
                    .border(1.dp, C.success.copy(alpha = 0.4f), RoundedCornerShape(14.dp)).padding(16.dp)
            ) {
                Text("MODEL ANSWER", style = MaterialTheme.typography.labelSmall, color = C.success)
                Spacer(Modifier.height(6.dp))
                RichText(b.answer ?: "", style = MaterialTheme.typography.bodyMedium, color = C.text)
            }
        }
    }
}

// ------------------------------------------------------------------ question (inline check + test runner)

@Composable
fun QuestionView(
    q: Question,
    accent: Color,
    selected: Set<Int>,
    submitted: Boolean,
    onToggle: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RichText(q.question, style = MaterialTheme.typography.titleMedium, color = C.text)
        if (q.isMulti) Text("Select all that apply", style = MaterialTheme.typography.labelMedium, color = C.textFaint)
        Spacer(Modifier.height(4.dp))
        q.options.forEachIndexed { i, opt ->
            val isSel = i in selected
            val isAns = i in q.answer
            val bg = when {
                submitted && isAns -> C.success.copy(alpha = 0.16f)
                submitted && isSel && !isAns -> C.error.copy(alpha = 0.16f)
                isSel -> accent.copy(alpha = 0.22f)
                else -> C.surface2
            }
            val border = when {
                submitted && isAns -> C.success
                submitted && isSel && !isAns -> C.error
                isSel -> accent
                else -> C.stroke
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg).border(1.dp, border, RoundedCornerShape(14.dp))
                    .clickable(enabled = !submitted) { onToggle(i) }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(28.dp).clip(if (q.isMulti) RoundedCornerShape(8.dp) else CircleShape)
                        .background(if (isSel) border else C.surface).border(1.dp, border, if (q.isMulti) RoundedCornerShape(8.dp) else CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (submitted && isAns) "✓" else if (submitted && isSel) "✗" else ('A' + i).toString(),
                        color = if (isSel || (submitted && isAns)) Color.White else C.textDim, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.width(12.dp))
                RichText(opt, style = MaterialTheme.typography.bodyMedium, color = C.text, modifier = Modifier.weight(1f))
            }
        }
        AnimatedVisibility(submitted, enter = fadeIn() + expandVertically()) {
            val ok = q.isCorrect(selected)
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(14.dp))
                    .background((if (ok) C.success else C.warning).copy(alpha = 0.10f))
                    .border(1.dp, (if (ok) C.success else C.warning).copy(alpha = 0.4f), RoundedCornerShape(14.dp)).padding(16.dp)
            ) {
                Text(if (ok) "✅ Correct!" else "💡 Not quite", style = MaterialTheme.typography.titleSmall, color = if (ok) C.success else C.warning)
                Spacer(Modifier.height(6.dp))
                RichText(q.explanation, style = MaterialTheme.typography.bodyMedium, color = C.text)
            }
        }
    }
}

@Composable
fun CheckBlock(q: Question, accent: Color, key: String, onDone: OnExerciseDone) {
    var selected by remember { mutableStateOf(setOf<Int>()) }
    var submitted by remember { mutableStateOf(false) }
    var xp by remember { mutableStateOf<Int?>(null) }
    ExerciseFrame("Quick check", "🎯", null, accent, xp) {
        QuestionView(q, accent, selected, submitted) { i ->
            selected = if (q.isMulti) (if (i in selected) selected - i else selected + i) else setOf(i)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!submitted) PrimaryButton("Check answer", {
                submitted = true
                if (q.isCorrect(selected) && xp == null) xp = onDone(key)
            }, color = accent, enabled = selected.isNotEmpty())
            else GhostButton("Try again", { submitted = false; selected = emptySet() })
        }
    }
}

// ------------------------------------------------------------------ steps

@Composable
fun StepsBlock(b: Block, accent: Color) {
    var current by remember { mutableStateOf(0) }
    val steps = b.steps
    if (steps.isEmpty()) return
    ExerciseFrame("Walkthrough · step ${current + 1} of ${steps.size}", "🪜", b.title, accent, null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            steps.forEachIndexed { i, s ->
                val active = i == current
                val done = i < current
                Box(
                    Modifier.size(if (active) 34.dp else 28.dp).clip(CircleShape)
                        .background(if (active) accent else if (done) accent.copy(alpha = 0.45f) else C.surface2)
                        .border(1.dp, if (active || done) accent else C.stroke, CircleShape)
                        .clickable { current = i },
                    contentAlignment = Alignment.Center,
                ) { Text("${i + 1}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                if (i < steps.size - 1) Box(Modifier.weight(1f).height(2.dp).background(if (i < current) accent else C.stroke))
            }
        }
        Spacer(Modifier.height(16.dp))
        val s = steps[current]
        Column(
            Modifier.fillMaxWidth().heightIn(min = 110.dp).clip(RoundedCornerShape(14.dp)).background(C.surface2).padding(18.dp)
        ) {
            RichText(s.title, style = MaterialTheme.typography.titleMedium, color = C.text)
            Spacer(Modifier.height(8.dp))
            RichText(s.text, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        Row {
            GhostButton("← Back", { current-- }, enabled = current > 0)
            Spacer(Modifier.weight(1f))
            PrimaryButton(if (current < steps.size - 1) "Next step →" else "Done ✓", { if (current < steps.size - 1) current++ }, color = accent, enabled = current < steps.size - 1)
        }
    }
}
