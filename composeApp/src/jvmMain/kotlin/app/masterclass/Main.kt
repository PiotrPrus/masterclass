package app.masterclass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.masterclass.data.Catalog
import app.masterclass.data.Course
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.masterclass.ui.hex
import app.masterclass.ui.screens.DashboardScreen
import app.masterclass.game.Levels
import app.masterclass.game.streak
import app.masterclass.ui.AppTheme
import app.masterclass.ui.C
import app.masterclass.ui.PrimaryButton
import app.masterclass.ui.ProgressBar
import app.masterclass.ui.screens.CourseScreen
import app.masterclass.ui.screens.GlossaryScreen
import app.masterclass.ui.screens.HomeScreen
import app.masterclass.ui.screens.LessonScreen
import app.masterclass.ui.screens.SettingsScreen
import app.masterclass.ui.screens.StatsScreen
import app.masterclass.ui.screens.TestRunScreen
import app.masterclass.ui.screens.TestsScreen

fun main() {
    if (System.getenv("MASTERCLASS_CHECK") != null) {
        // dev: MASTERCLASS_INSTALL=a.mcourse,b.mcourse imports course files first (use with MASTERCLASS_HOME)
        System.getenv("MASTERCLASS_INSTALL")?.split(",")?.filter { it.isNotBlank() }?.forEach { path ->
            println("install $path -> " + Catalog.install(java.io.File(path)).fold({ "ok ${it.id}" }, { "FAILED ${it.message}" }))
        }
        println("courses root=${Catalog.root}")
        val catalog = Catalog.load()
        println("courses=${catalog.map { it.id }}")
        val only = System.getenv("MASTERCLASS_COURSE")
        catalog.filter { only == null || it.id == only }.forEach { info ->
            val c = Course.load(info)
            println("[${info.id}] modules=${c.modules.size} lessons=${c.lessons.size} terms=${c.glossary.size} questions=${c.questionIndex.size}")
            c.modules.forEach { m -> println("  ${m.id} ${m.title}: ${m.lessons.size} lessons, blocks=${m.lessons.sumOf { it.blocks.size }}, code=${m.lessons.sumOf { l -> l.blocks.count { it.type == "code" } }}, cp=${m.checkpoint.questions.size}") }
            c.loadErrors.forEach { println("ERROR $it") }
        }
        if (System.getenv("MASTERCLASS_SIMULATE") != null) {
            // run the game loop against a throwaway profile
            System.setProperty("user.home", java.nio.file.Files.createTempDirectory("mc-sim").toString())
            val root = RootState(catalog)
            root.all.first().setName("Sim")
            root.all.filter { it.course.modules.isNotEmpty() }.forEach { s -> simulate(s) }
            root.open(catalog.last().id)
            println("dashboard: total xp=${root.combined().totalXp} name carried=${root.current?.progress?.name}")
            println("files: ${app.masterclass.data.DataDir.dir.listFiles()?.map { it.name }?.sorted()}")
        }
        return
    }
    runApp()
}

private fun simulate(s: AppState) {
    val c = s.course
    val m = c.modules.first()
    println("--- simulate ${s.info.id}")
    m.lessons.forEach { l -> s.completeLesson(l, l.quiz.size - 1, l.quiz.size) }
    println("after module 1: xp=${s.progress.totalXp} level=${s.level.title} badges=${s.progress.badges.keys}")
    println("exercise xp=${s.rewardExercise("x#1")} again=${s.rewardExercise("x#1")}")
    val cp = s.checkpointTest(m)
    s.recordTest(cp, cp.questions.size, emptyList())
    println("checkpoint: xp=${s.progress.totalXp} best=${s.bestCheckpoint(m)?.percent} badges=${s.progress.badges.keys}")
    val w = s.weeklyTest()!!
    println("weekly questions=${w.questions.size} distinct=${w.questions.map { it.id }.toSet().size}")
    s.recordTest(w, 10, w.questions.take(5).map { it.id })
    println("mistakes gym=${s.mistakesTest()?.questions?.size} blitz=${s.blitzTest()?.questions?.size} xp=${s.progress.totalXp} mastery=${s.mastery(m)}")
    if (c.lessons.size > 8) println("next lesson=${s.nextLesson()?.id} unlocked=${s.isUnlocked(c.lessons[6])} locked8=${s.isUnlocked(c.lessons[8])}")
    println("saved to ${s.store.location}; reload xp=${s.store.load().totalXp}")
}

private fun runApp() = application {
    val root = remember {
        RootState().also { r ->
            // dev helpers: MASTERCLASS_COURSE=ai|ble opens a course,
            // MASTERCLASS_SCREEN=lesson:<id> | course | tests | stats | glossary picks its screen
            val id = System.getenv("MASTERCLASS_COURSE") ?: return@also
            val screen = when (val start = System.getenv("MASTERCLASS_SCREEN")) {
                "course" -> Screen.CourseMap
                "tests" -> Screen.Tests
                "stats" -> Screen.Stats
                "glossary" -> Screen.Glossary
                null -> Screen.Home
                else -> if (start.startsWith("lesson:")) Screen.LessonView(start.removePrefix("lesson:")) else Screen.Home
            }
            r.open(id, screen)
        }
    }
    val windowState = rememberWindowState(size = DpSize(1400.dp, 900.dp))
    val title = root.current?.let { "${it.info.title} — Zero to Hero" } ?: "Masterclass — Zero to Hero"
    Window(onCloseRequest = ::exitApplication, title = title, state = windowState) {
        window.minimumSize = java.awt.Dimension(1100, 720)
        AppTheme { Root(root) }
    }
}

@Composable
fun Root(root: RootState) {
    AnimatedContent(root.current, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) }) { s ->
        if (s == null) Box(Modifier.fillMaxSize().background(C.bg)) { DashboardScreen(root) }
        else App(root, s)
    }
}

@Composable
fun App(root: RootState, state: AppState) {
    Row(Modifier.fillMaxSize().background(C.bg)) {
        Sidebar(root, state)
        Box(Modifier.weight(1f).fillMaxHeight()) {
            AnimatedContent(state.screen, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) }) { s ->
                when (s) {
                    Screen.Home -> HomeScreen(state)
                    Screen.CourseMap -> CourseScreen(state)
                    is Screen.LessonView -> LessonScreen(state, s.lessonId)
                    Screen.Tests -> TestsScreen(state)
                    is Screen.TestRun -> TestRunScreen(state, s.test)
                    Screen.Glossary -> GlossaryScreen(state)
                    Screen.Stats -> StatsScreen(state)
                    Screen.Settings -> SettingsScreen(state)
                }
            }
        }
    }
    state.celebration?.let { CelebrationDialog(it) { state.celebration = null } }
}

/** Hamburger: jump to the All-courses dashboard or switch course. */
@Composable
private fun CourseMenu(root: RootState, state: AppState) {
    var open by remember { mutableStateOf(System.getenv("MASTERCLASS_MENU") != null) } // dev hook: start opened
    Box {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).clickable { open = true },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Menu, "Courses", tint = C.textDim, modifier = Modifier.size(22.dp)) }
        DropdownMenu(
            expanded = open, onDismissRequest = { open = false },
            modifier = Modifier.background(C.surface).width(380.dp),
        ) {
            DropdownMenuItem(
                text = { Text("All courses", style = MaterialTheme.typography.labelLarge, color = C.text) },
                leadingIcon = { Icon(Icons.Outlined.Dashboard, null, tint = C.primary2) },
                onClick = { open = false; root.showDashboard() },
            )
            HorizontalDivider(color = C.stroke)
            root.catalog.forEach { info ->
                val selected = info.id == state.info.id
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(info.title, style = MaterialTheme.typography.labelLarge, color = if (selected) C.text else C.textDim)
                            Text(info.subtitle, style = MaterialTheme.typography.bodySmall, color = C.textFaint, maxLines = 1)
                        }
                    },
                    leadingIcon = { Text(info.icon, fontSize = 20.sp) },
                    trailingIcon = if (selected) ({ Icon(Icons.Outlined.Check, null, tint = hex(info.color)) }) else null,
                    onClick = { open = false; if (!selected) root.open(info.id) },
                )
            }
        }
    }
}

private data class NavItem(val label: String, val icon: ImageVector, val screen: Screen)

@Composable
private fun Sidebar(root: RootState, state: AppState) {
    val items = listOf(
        NavItem("Today", Icons.Outlined.Home, Screen.Home),
        NavItem("Course", Icons.Outlined.AutoStories, Screen.CourseMap),
        NavItem("Tests", Icons.Outlined.Quiz, Screen.Tests),
        NavItem("Glossary", Icons.Outlined.MenuBook, Screen.Glossary),
        NavItem("Progress", Icons.Outlined.Insights, Screen.Stats),
        NavItem("Settings", Icons.Outlined.Settings, Screen.Settings),
    )
    val p = state.progress
    val level = Levels.forXp(p.totalXp, state.levels)
    val c1 = hex(state.info.color)
    val c2 = hex(state.info.color2, C.primary2)
    Column(
        Modifier.width(232.dp).fillMaxHeight().background(C.bg2).padding(vertical = 22.dp, horizontal = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CourseMenu(root, state)
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(c1, c2))),
                contentAlignment = Alignment.Center,
            ) { Text(state.info.short, color = Color.White, style = if (state.info.short.length > 2) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(state.info.short + " Masterclass", style = MaterialTheme.typography.titleSmall, color = C.text, maxLines = 1)
                Text("Zero → Hero", style = MaterialTheme.typography.bodySmall, color = C.textFaint)
            }
        }
        Spacer(Modifier.height(28.dp))
        items.forEach { item ->
            val selected = when (val s = state.screen) {
                is Screen.LessonView -> item.screen == Screen.CourseMap
                is Screen.TestRun -> item.screen == Screen.Tests
                else -> s == item.screen
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (selected) C.primary.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { state.navigate(item.screen, root = true) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(item.icon, null, tint = if (selected) C.primary else C.textDim, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(item.label, style = MaterialTheme.typography.labelLarge, color = if (selected) C.text else C.textDim)
            }
        }
        Spacer(Modifier.weight(1f))
        // mini profile
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.surface).border(1.dp, C.stroke, RoundedCornerShape(16.dp))
                .clickable { state.navigate(Screen.Stats, root = true) }.padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(level.emoji, fontSize = 22.sp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Level ${level.number}", style = MaterialTheme.typography.labelMedium, color = C.textFaint)
                    Text(level.title, style = MaterialTheme.typography.titleSmall, color = C.text, maxLines = 1)
                }
            }
            Spacer(Modifier.height(10.dp))
            ProgressBar(Levels.fraction(p.totalXp, state.levels), Modifier.fillMaxWidth(), color = C.primary, color2 = C.primary2, height = 6.dp)
            Spacer(Modifier.height(8.dp))
            Row {
                Text("⚡ ${p.totalXp} XP", style = MaterialTheme.typography.labelMedium, color = C.gold, modifier = Modifier.weight(1f))
                Text("🔥 ${p.streak()}", style = MaterialTheme.typography.labelMedium, color = C.flame)
            }
        }
    }
}

@Composable
private fun CelebrationDialog(c: Celebration, onDismiss: () -> Unit) {
    val pulse = rememberInfiniteTransition()
    val scale by pulse.animateFloat(0.94f, 1.06f, infiniteRepeatable(tween(900), RepeatMode.Reverse))
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.width(440.dp).clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2A2160), C.surface)))
                .border(1.dp, C.primary.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
                .padding(30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(if (c.levelUp != null) c.levelUp.emoji else if (c.badges.isNotEmpty()) c.badges.first().emoji else "🎉", fontSize = 64.sp, modifier = Modifier.scale(scale))
            Spacer(Modifier.height(10.dp))
            Text(c.title, style = MaterialTheme.typography.headlineMedium, color = C.text, textAlign = TextAlign.Center)
            if (c.subtitle.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(c.subtitle, style = MaterialTheme.typography.bodyMedium, color = C.textDim, textAlign = TextAlign.Center)
            }
            if (c.xp > 0) {
                Spacer(Modifier.height(18.dp))
                Text("+${c.xp} XP", style = MaterialTheme.typography.displaySmall, color = C.gold)
            }
            c.levelUp?.let {
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.primary.copy(alpha = 0.2f)).padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("LEVEL UP", style = MaterialTheme.typography.labelSmall, color = C.primary2)
                    Text("Level ${it.number} · ${it.title}", style = MaterialTheme.typography.titleLarge, color = C.text)
                }
            }
            if (c.badges.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("NEW BADGES", style = MaterialTheme.typography.labelSmall, color = C.gold)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    c.badges.forEach {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.surface2).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(it.emoji, fontSize = 24.sp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(it.title, style = MaterialTheme.typography.titleSmall, color = C.text)
                                Text(it.description, style = MaterialTheme.typography.bodySmall, color = C.textDim)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            PrimaryButton("Awesome!", onDismiss, Modifier.fillMaxWidth())
        }
    }
}
