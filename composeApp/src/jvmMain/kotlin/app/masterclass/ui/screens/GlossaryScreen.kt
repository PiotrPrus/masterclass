package app.masterclass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.AppState
import app.masterclass.Screen
import app.masterclass.ui.C
import app.masterclass.ui.Chip
import app.masterclass.ui.EmptyHint
import app.masterclass.ui.RichText
import app.masterclass.ui.hex
import app.masterclass.ui.lerpColor

@Composable
fun GlossaryScreen(state: AppState) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("learned") } // learned | all | known | unknown
    var moduleFilter by remember { mutableStateOf<String?>(null) }
    val all = state.course.glossary
    val p = state.progress
    Page {
        Text("GLOSSARY", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
        Spacer(Modifier.height(6.dp))
        Text(state.info.glossaryTitle, style = MaterialTheme.typography.displaySmall, color = C.text)
        Spacer(Modifier.height(8.dp))
        Text(
            "${all.size} terms in the course · ${state.learnedTermsCount()} unlocked by your lessons · ${p.knownTerms.size} marked as “I know it”",
            style = MaterialTheme.typography.bodyLarge, color = C.textDim,
        )
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth(),
            placeholder = { Text("Search terms and definitions… (e.g. embedding, RAG, LoRA)", color = C.textFaint) },
            singleLine = true, shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.primary, unfocusedBorderColor = C.stroke, focusedTextColor = C.text, unfocusedTextColor = C.text),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("learned" to "Unlocked", "all" to "All terms", "unknown" to "To review", "known" to "I know it").forEach { (k, label) ->
                Text(
                    label, style = MaterialTheme.typography.labelLarge,
                    color = if (filter == k) Color.White else C.textDim,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (filter == k) C.primary else C.surface2)
                        .clickable { filter = k }.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Text("Module:", style = MaterialTheme.typography.labelMedium, color = C.textFaint)
            Text(
                "All", style = MaterialTheme.typography.labelMedium, color = if (moduleFilter == null) Color.White else C.textDim,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (moduleFilter == null) C.surface2 else Color.Transparent).clickable { moduleFilter = null }.padding(8.dp),
            )
            state.course.modules.forEach { m ->
                Text(
                    m.icon, fontSize = 16.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (moduleFilter == m.id) hex(m.color).copy(alpha = 0.35f) else Color.Transparent)
                        .clickable { moduleFilter = if (moduleFilter == m.id) null else m.id }.padding(6.dp),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        val q = query.trim().lowercase()
        val list = all.filter { e ->
            val learned = state.isDone(e.lesson.id) || p.unlockAll
            val known = e.term.term in p.knownTerms
            (when (filter) {
                "learned" -> learned
                "known" -> known
                "unknown" -> learned && !known
                else -> true
            }) && (moduleFilter == null || e.module.id == moduleFilter) &&
                (q.isEmpty() || e.term.term.lowercase().contains(q) || e.term.definition.lowercase().contains(q))
        }
        if (list.isEmpty()) EmptyHint(if (filter == "learned" && state.learnedTermsCount() == 0) "Complete your first lesson to unlock its jargon here. Or switch to “All terms”." else "No terms match.")
        var lastLetter = ' '
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            list.forEach { e ->
                val letter = e.term.term.first().uppercaseChar()
                if (letter != lastLetter && q.isEmpty()) {
                    lastLetter = letter
                    Text(letter.toString(), style = MaterialTheme.typography.headlineSmall, color = C.primary, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
                }
                val accent = hex(e.module.color)
                val learned = state.isDone(e.lesson.id)
                val known = e.term.term in p.knownTerms
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.surface)
                        .border(1.dp, if (known) C.success.copy(alpha = 0.5f) else C.stroke, RoundedCornerShape(14.dp)).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(e.term.term, style = MaterialTheme.typography.titleMedium, color = lerpColor(accent, Color.White, 0.5f))
                            Spacer(Modifier.width(10.dp))
                            Chip("${e.module.icon} M${e.module.number}", accent)
                            if (!learned) { Spacer(Modifier.width(6.dp)); Chip("not studied yet", C.textFaint) }
                        }
                        Spacer(Modifier.height(4.dp))
                        RichText(e.term.definition, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "From: ${e.lesson.title}", style = MaterialTheme.typography.labelSmall, color = C.textFaint,
                            modifier = Modifier.padding(top = 6.dp).clickable { if (state.isUnlocked(e.lesson)) state.navigate(Screen.LessonView(e.lesson.id)) },
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (known) "✓ I know it" else "Mark known",
                        style = MaterialTheme.typography.labelMedium, color = if (known) C.success else C.textDim,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (known) C.success.copy(alpha = 0.15f) else C.surface2)
                            .clickable { state.toggleKnownTerm(e.term.term) }.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
