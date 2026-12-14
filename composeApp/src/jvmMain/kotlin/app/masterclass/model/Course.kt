package app.masterclass.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class Module(
    val id: String,
    val number: Int = 0,
    val title: String,
    val subtitle: String = "",
    val description: String = "",
    val icon: String = "📘",
    val color: String = "#7C5CFF",
    val lessons: List<Lesson> = emptyList(),
    val checkpoint: Checkpoint = Checkpoint(),
)

@Serializable
data class Checkpoint(
    val title: String = "Checkpoint",
    val description: String = "",
    val passPercent: Int = 70,
    val questions: List<Question> = emptyList(),
)

@Serializable
data class Lesson(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val minutes: Int = 30,
    val objectives: List<String> = emptyList(),
    val blocks: List<Block> = emptyList(),
    val terms: List<Term> = emptyList(),
    val resources: List<Resource> = emptyList(),
    val quiz: List<Question> = emptyList(),
)

@Serializable
data class Term(val term: String, val definition: String)

@Serializable
data class Resource(
    val title: String,
    val url: String,
    val kind: String = "article",
    val source: String = "",
    val minutes: Int? = null,
    val note: String = "",
)

@Serializable
data class Question(
    val id: String,
    val type: String = "single",
    val question: String,
    val options: List<String> = emptyList(),
    val answer: List<Int> = emptyList(),
    val explanation: String = "",
) {
    val isMulti get() = type == "multi"
    fun isCorrect(selected: Set<Int>) = selected == answer.toSet()
}

/**
 * One flexible block type: the JSON "type" field selects which fields matter.
 * Kept as a single class so unknown / partially filled blocks never crash the app.
 */
@Serializable
data class Block(
    val type: String,
    val text: String? = null,
    val title: String? = null,
    val style: String? = null,
    val author: String? = null,
    val items: List<JsonElement> = emptyList(),
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val left: Side? = null,
    val right: Side? = null,
    val steps: List<Step> = emptyList(),
    val cards: List<Card> = emptyList(),
    val pairs: List<MatchPair> = emptyList(),
    val prompt: String? = null,
    val answer: String? = null,
    val question: Question? = null,
    // diagrams
    val kind: String? = null,
    val caption: String? = null,
    val center: String? = null,
    val root: TreeNode? = null,
    val nodes: List<GraphNode> = emptyList(),
    val edges: List<GraphEdge> = emptyList(),
    val height: Float? = null,
    // charts
    val xLabel: String? = null,
    val yLabel: String? = null,
    val points: List<ScatterPoint> = emptyList(),
    val arrows: List<Arrow> = emptyList(),
    val series: List<Series> = emptyList(),
    val bars: List<Bar> = emptyList(),
    val unit: String? = null,
    // code
    val code: String? = null,
    val language: String? = null,
) {
    /** `items` as plain strings (bullets, order). */
    fun stringItems(): List<String> = items.map { it.asLabel().label }

    /** `items` as diagram items (label + optional sub). */
    fun diagramItems(): List<DItem> = items.map { it.asLabel() }
}

data class DItem(val label: String, val sub: String? = null)

fun JsonElement.asLabel(): DItem = when (this) {
    is JsonPrimitive -> DItem(contentOrNull ?: "")
    is JsonObject -> DItem(
        label = (this["label"] ?: this["title"] ?: this["text"])?.jsonPrimitive?.contentOrNull ?: "",
        sub = (this["sub"] ?: this["description"])?.jsonPrimitive?.contentOrNull,
    )
    else -> DItem(toString())
}

@Serializable
data class Side(val title: String = "", val points: List<String> = emptyList())

@Serializable
data class Step(val title: String = "", val text: String = "")

@Serializable
data class Card(val front: String, val back: String)

@Serializable
data class MatchPair(val left: String, val right: String)

@Serializable
data class TreeNode(val label: String, val sub: String? = null, val children: List<TreeNode> = emptyList())

@Serializable
data class GraphNode(val id: String, val label: String, val sub: String? = null, val x: Float = 50f, val y: Float = 50f)

@Serializable
data class GraphEdge(val from: String, val to: String, val label: String? = null, val dashed: Boolean = false)

@Serializable
data class ScatterPoint(val label: String, val x: Float, val y: Float, val group: String? = null)

@Serializable
data class Arrow(val from: String, val to: String)

@Serializable
data class Series(val name: String = "", val points: List<List<Float>> = emptyList())

@Serializable
data class Bar(val label: String, val value: Float)
