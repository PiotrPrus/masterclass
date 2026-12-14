package app.masterclass.ui.blocks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.masterclass.model.Block
import app.masterclass.ui.C
import app.masterclass.ui.RichText

/** A code snippet: language label, optional title, monospace body with light syntax colouring, caption. */
@Composable
fun CodeBlock(b: Block, accent: Color) {
    val code = (b.code ?: b.text ?: "").trimEnd()
    val lang = b.language?.lowercase() ?: "text"
    val highlighted = remember(code, lang) { highlight(code, lang) }
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0A0B16))
                .border(1.dp, C.stroke, RoundedCornerShape(14.dp))
        ) {
            Row(
                Modifier.fillMaxWidth().background(C.surface).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(lang.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                if (!b.title.isNullOrBlank()) {
                    Spacer(Modifier.width(10.dp))
                    Text(b.title, style = MaterialTheme.typography.labelMedium, color = C.textDim)
                }
            }
            SelectionContainer {
                Text(
                    highlighted,
                    fontFamily = FontFamily.Monospace, fontSize = 13.5.sp, lineHeight = 20.sp, color = Color(0xFFD7DAFF),
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(16.dp),
                )
            }
        }
        if (!b.caption.isNullOrBlank()) {
            RichText(b.caption, style = MaterialTheme.typography.bodySmall, color = C.textFaint, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        }
    }
}

private val KEYWORDS = setOf(
    // Kotlin
    "fun", "val", "var", "if", "else", "when", "return", "class", "object", "interface", "override", "private", "public",
    "internal", "suspend", "import", "package", "null", "true", "false", "is", "in", "for", "while", "try", "catch",
    "finally", "throw", "data", "sealed", "enum", "companion", "this", "super", "lateinit", "by", "as", "const",
    // Swift
    "func", "let", "guard", "struct", "extension", "protocol", "self", "nil", "init", "case", "switch", "default",
    "weak", "async", "await", "throws", "some", "static", "final",
    // XML-ish / C
    "void", "int", "uint8_t", "uint16_t", "static", "struct", "define", "include",
    // Python
    "def", "from", "with", "not", "and", "or", "None", "True", "False", "lambda", "elif", "pass", "yield",
)

/** Case-insensitive keywords for SQL-like and BI languages (T-SQL, Spark SQL, DAX, KQL, M). */
private val CI_KEYWORDS = setOf(
    "select", "from", "where", "join", "left", "right", "inner", "outer", "on", "group", "by", "order", "having", "as",
    "insert", "into", "update", "delete", "merge", "using", "matched", "then", "values", "set", "create", "alter",
    "drop", "table", "view", "procedure", "function", "returns", "begin", "end", "case", "when", "else", "and", "or",
    "not", "null", "is", "in", "exists", "distinct", "top", "limit", "union", "all", "with", "over", "partition",
    "declare", "exec", "grant", "deny", "to", "copy", "clone", "optimize", "vacuum", "zorder", "describe", "history",
    // DAX
    "evaluate", "define", "measure", "var", "return", "calculate", "filter", "summarizecolumns", "true", "false",
    // KQL
    "let", "where", "summarize", "project", "extend", "render", "take", "count", "bin", "ago", "sort", "top", "datatable",
    // M
    "let", "in", "each", "if", "then", "else", "type",
)
private fun commentStart(lang: String) = when (lang) {
    "sql", "tsql", "sparksql" -> listOf("--")
    "python", "bash", "shell", "yaml", "powershell" -> listOf("#")
    "dax" -> listOf("//", "--")
    else -> listOf("//")
}

private val KEYWORD = SpanStyle(color = Color(0xFFC792EA))
private val STRING = SpanStyle(color = Color(0xFFC3E88D))
private val COMMENT = SpanStyle(color = Color(0xFF6D71A8), fontStyle = FontStyle.Italic)
private val NUMBER = SpanStyle(color = Color(0xFFF78C6C))
private val ANNOTATION = SpanStyle(color = Color(0xFFFFCB6B))

/** Tiny tokenizer: good enough for short teaching snippets, never fails. */
private fun highlight(code: String, lang: String): AnnotatedString {
    if (lang == "text" || lang == "log") return AnnotatedString(code)
    return buildAnnotatedString {
        var i = 0
        val n = code.length
        while (i < n) {
            val c = code[i]
            when {
                commentStart(lang).any { code.startsWith(it, i) } -> {
                    val end = code.indexOf('\n', i).let { if (it < 0) n else it }
                    withStyle(COMMENT) { append(code, i, end) }; i = end
                }
                c == '/' && i + 1 < n && code[i + 1] == '*' -> {
                    val end = code.indexOf("*/", i + 2).let { if (it < 0) n else it + 2 }
                    withStyle(COMMENT) { append(code, i, end) }; i = end
                }
                c == '<' && i + 3 < n && code.startsWith("<!--", i) -> {
                    val end = code.indexOf("-->", i).let { if (it < 0) n else it + 3 }
                    withStyle(COMMENT) { append(code, i, end) }; i = end
                }
                c == '"' || c == '\'' && lang !in setOf("kotlin", "swift", "dax") -> {
                    var j = i + 1
                    while (j < n && code[j] != c && code[j] != '\n') { if (code[j] == '\\') j++; j++ }
                    val end = minOf(n, j + 1)
                    withStyle(STRING) { append(code, i, end) }; i = end
                }
                c == '@' -> {
                    var j = i + 1
                    while (j < n && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                    withStyle(ANNOTATION) { append(code, i, j) }; i = j
                }
                c.isDigit() -> {
                    var j = i
                    while (j < n && (code[j].isLetterOrDigit() || code[j] == '_' || code[j] == '.')) j++
                    withStyle(NUMBER) { append(code, i, j) }; i = j
                }
                c.isLetter() || c == '_' -> {
                    var j = i
                    while (j < n && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                    val word = code.substring(i, j)
                    val kw = if (lang in setOf("sql", "tsql", "sparksql", "dax", "kql", "m")) word.lowercase() in CI_KEYWORDS else word in KEYWORDS
                    if (kw) withStyle(KEYWORD) { append(word) } else append(word)
                    i = j
                }
                else -> { append(c); i++ }
            }
        }
    }
}
