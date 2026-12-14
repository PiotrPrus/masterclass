package app.masterclass.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.masterclass.AppState
import app.masterclass.ui.C
import app.masterclass.ui.GhostButton
import app.masterclass.ui.Panel
import app.masterclass.ui.PrimaryButton
import app.masterclass.ui.SectionTitle

@Composable
fun SettingsScreen(state: AppState) {
    val p = state.progress
    var name by remember { mutableStateOf(p.name) }
    var confirmReset by remember { mutableStateOf(false) }
    Page(maxWidth = 820) {
        Text("SETTINGS", style = MaterialTheme.typography.labelSmall, color = C.textFaint)
        Spacer(Modifier.height(6.dp))
        Text("Make it yours", style = MaterialTheme.typography.displaySmall, color = C.text)
        Spacer(Modifier.height(24.dp))
        Panel(Modifier.fillMaxWidth()) {
            SectionTitle("Your name")
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    name, { name = it }, Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.primary, unfocusedBorderColor = C.stroke, focusedTextColor = C.text, unfocusedTextColor = C.text),
                )
                Spacer(Modifier.width(12.dp))
                PrimaryButton("Save", { state.setName(name.ifBlank { "Learner" }) })
            }
        }
        Spacer(Modifier.height(16.dp))
        Panel(Modifier.fillMaxWidth()) {
            SectionTitle("Daily goal")
            Text("How many minutes do you want to study per day? Completing a lesson also counts as reaching the goal.", style = MaterialTheme.typography.bodyMedium, color = C.textDim)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(15, 20, 30, 45, 60).forEach { m ->
                    if (p.dailyGoalMinutes == m) PrimaryButton("$m min", {}) else GhostButton("$m min", { state.setDailyGoal(m) })
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Panel(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Unlock all lessons", style = MaterialTheme.typography.titleMedium, color = C.text)
                    Text("By default lessons unlock one by one (the zero-to-hero path). Turn on to browse freely.", style = MaterialTheme.typography.bodySmall, color = C.textDim)
                }
                Switch(p.unlockAll, { state.setUnlockAll(it) }, colors = SwitchDefaults.colors(checkedTrackColor = C.primary))
            }
        }
        Spacer(Modifier.height(16.dp))
        Panel(Modifier.fillMaxWidth()) {
            SectionTitle("Data")
            Text("Progress is stored locally at:", style = MaterialTheme.typography.bodySmall, color = C.textDim)
            Text(state.store.location, style = MaterialTheme.typography.bodySmall, color = C.primary2)
            Spacer(Modifier.height(6.dp))
            Text("${state.info.title}: ${state.course.modules.size} modules, ${state.course.lessons.size} lessons, ${state.course.glossary.size} glossary terms.", style = MaterialTheme.typography.bodySmall, color = C.textDim)
            Spacer(Modifier.height(14.dp))
            GhostButton("Reset this course…", { confirmReset = true }, color = C.error)
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progress in ${state.info.title}?") },
            text = { Text("XP, streaks, badges, lesson completions and test history of this course will be deleted. Other courses are not affected. This cannot be undone.") },
            confirmButton = { TextButton({ state.resetProgress(); confirmReset = false }) { Text("Reset", color = C.error) } },
            dismissButton = { TextButton({ confirmReset = false }) { Text("Cancel") } },
            containerColor = C.surface,
        )
    }
}
