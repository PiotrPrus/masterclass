# Masterclass – Course Content Schema

The app is a course player. Each course lives in its own folder `courses/<courseId>/` at the repository root:
`course.json` (title, colours, level names – see existing courses) plus one JSON file per module: `m01.json`, `m02.json`, … (any number up to `m30.json`).
Course sizes used so far: overview 3 modules × 3 lessons, medium 6 × 5, deep dive 12 × 6 (all three existing courses).
`tools/pack_course.py` packs a folder into a `<courseId>.mcourse` file that the app imports ("Add course…").
Files must be valid UTF-8 JSON (no comments, no trailing commas). Ids (module, lesson, question) must be unique within a course.

| Course | Folder | Module ids | Audience & rules |
|---|---|---|---|
| AI Masterclass – Zero to Hero | `courses/ai` | `m01`…`m12` | Engineer with zero ML knowledge. Goal: follow any conversation about AI, LLMs, RAG and agents. **No code.** See `CURRICULUM.md`. |
| Mobile BLE – Zero to Hero | `courses/ble` | `b01`…`b12` | Android engineer (Kotlin) new to Bluetooth. Concepts first; short Kotlin/Swift `code` blocks allowed. See `BLE_CURRICULUM.md`. |
| Microsoft Fabric – od zera do bohatera | `courses/fabric` | `f01`…`f12` | Power BI developer new to Fabric. **Written in Polish**, product terms in English in quotes; short SQL/DAX/M/PySpark/KQL `code` blocks allowed. See `FABRIC_CURRICULUM.md`. |

Each lesson = ~30 minutes of focused learning. Explain with analogies, diagrams, examples, comparisons.

## Module file

```json
{
  "id": "m01",
  "number": 1,
  "title": "The AI Landscape",
  "subtitle": "Short tagline",
  "description": "2-3 sentences what the learner will be able to do after this module.",
  "icon": "🧭",
  "color": "#7C5CFF",
  "lessons": [ <Lesson>, ... ],          // 3-6 lessons, same number in every module
  "checkpoint": {
    "title": "Checkpoint: The AI Landscape",
    "description": "One sentence.",
    "passPercent": 70,
    "questions": [ <Question>, ... ]      // 15 questions (12 in an overview course), mix of easy/medium/hard, covering ALL lessons
  }
}
```

## Lesson

```json
{
  "id": "m01-l1",                          // unique: <moduleId>-l<n>
  "title": "AI, ML, Deep Learning, GenAI – the Russian dolls",
  "subtitle": "One sentence hook",
  "minutes": 30,
  "objectives": ["After this lesson you can ...", "..."],   // 3-4 items
  "blocks": [ <Block>, ... ],              // the lesson body, 18-35 blocks, rich & varied
  "terms": [ { "term": "Machine Learning (ML)", "definition": "1-2 sentences, plain English." } ],  // 5-12 jargon terms introduced in this lesson
  "resources": [ { "title": "...", "url": "https://...", "kind": "article|video|course|paper|interactive|book|docs", "source": "e.g. 3Blue1Brown", "minutes": 15, "note": "Why to read/watch it" } ],  // 2-5 REAL, verified, free URLs
  "quiz": [ <Question>, ... ]              // 4-5 quick-check questions about THIS lesson
}
```

## Question

```json
{
  "id": "m01-l1-q1",                       // unique across the whole course (checkpoint: m01-cp-q1)
  "type": "single",                        // "single" | "multi" | "truefalse"
  "question": "Which statement is true?",
  "options": ["A", "B", "C", "D"],         // truefalse: exactly ["True", "False"]
  "answer": [1],                            // 0-based indices of correct options (multi: 2+ indices)
  "explanation": "Why the right answer is right AND why tempting wrong answers are wrong."
}
```
Make wrong options plausible (common misconceptions), not silly. Prefer scenario questions ("Your colleague says X – what do they mean?") over trivia.

## Blocks

Inline text formatting supported in every text field: `**bold**`, `*italic*`, `` `code/term` ``. No other markdown (no headers, no links inside text, no lists inside text – use blocks for those). Use `\n\n` for a paragraph break inside a text block.

| type | fields | use for |
|---|---|---|
| `heading` | `text` | section titles inside a lesson |
| `text` | `text` | explanatory paragraphs (keep them short: 2-5 sentences) |
| `bullets` | `items: [string]` | lists |
| `callout` | `style` (`tip` \| `analogy` \| `jargon` \| `warning` \| `insight` \| `example` \| `history`), `title`, `text` | analogies, "in the wild you'll hear…", pitfalls, fun facts |
| `quote` | `text`, `author` | famous quotes |
| `table` | `headers: [string]`, `rows: [[string]]` | comparisons |
| `compare` | `left: {title, points:[string]}`, `right: {title, points:[string]}` | X vs Y |
| `steps` | `title`, `steps: [{title, text}]` | processes, walkthroughs (rendered as interactive stepper) |
| `flashcards` | `title`, `cards: [{front, back}]` | flip cards to memorise jargon |
| `match` | `title`, `pairs: [{left, right}]` (3-6 pairs) | exercise: learner matches term ↔ meaning |
| `order` | `title`, `prompt`, `items: [string]` (CORRECT order, 3-7 items; app shuffles) | exercise: put steps in order |
| `reflect` | `prompt`, `answer` | "think about it" exercise, learner writes/thinks then reveals model answer |
| `check` | `question: <Question>` | single inline knowledge check in the middle of a lesson |
| `diagram` | see below | visuals |
| `scatter` | `title`, `caption`, `xLabel`, `yLabel`, `points: [{label, x, y, group}]`, `arrows: [{from, to}]` (labels) | vector spaces, clusters, embeddings. x,y in -10..10 |
| `linechart` | `title`, `caption`, `xLabel`, `yLabel`, `series: [{name, points: [[x,y],...]}]` | loss curves, scaling laws, over/underfitting |
| `barchart` | `title`, `caption`, `bars: [{label, value}]`, `unit` | probabilities, comparisons (e.g. next-token probabilities) |
| `code` | `language` (`kotlin` \| `swift` \| `sql` \| `dax` \| `m` \| `python` \| `kql` \| `text` …), `title?`, `code` (use `\n` for line breaks), `caption?` | short code snippets (≤ 25 lines), log excerpts, packet layouts. Not allowed in the AI course. |

### Diagram block

```json
{ "type": "diagram", "kind": "flow", "title": "...", "caption": "...", ... }
```

Kinds (pick the one that fits; the app renders them beautifully):

- `flow` – left→right pipeline. `items: [{label, sub?}]`. 3-7 items. Example: RAG pipeline.
- `stack` – vertical layers top→bottom. `items: [{label, sub?}]`. Example: the AI tech stack, NN layers.
- `nested` – concentric/nested boxes, outermost first. `items: [{label, sub?}]`. Example: AI ⊃ ML ⊃ DL ⊃ GenAI.
- `cycle` – loop of steps. `items: [{label, sub?}]`, `center?: string`. Example: agent loop Think→Act→Observe.
- `hub` – one central node with spokes. `center: string`, `items: [{label, sub?}]`. Example: an agent with its tools.
- `tree` – hierarchy. `root: {label, sub?, children: [ {label, sub?, children:[...]} ]}`. Max depth 3, max 4 children per node. Example: types of ML.
- `graph` – free layout. `nodes: [{id, label, sub?, x, y}]` with x,y in 0..100 (x left→right, y top→bottom, keep nodes ≥ 18 apart horizontally or ≥ 15 vertically), `edges: [{from, to, label?, dashed?}]`, `height?: 40..100` (relative height, default 60). Example: neural network, attention, multi-agent.

`sub` = optional small secondary line under a label (keep labels ≤ 24 chars, sub ≤ 40 chars).

## Style rules
- Write like a great course author: warm, clear, concrete, occasionally witty. Second person ("you").
- Every lesson: hook → intuition/analogy → proper explanation → visual (≥ 2 diagram/scatter/chart blocks) → at least 2 interactive blocks (flashcards / match / order / reflect / check) → "In the wild" jargon callout (how people actually use these words in meetings, papers, Twitter) → recap bullets.
- Mention real names: people (Hinton, LeCun, Vaswani…), papers ("Attention Is All You Need"), products/models (GPT-4o, Claude, Llama, Gemini, Mistral), tools (LangChain, LlamaIndex, Pinecone, pgvector…) where helpful — accurately.
- Be accurate and current as of late 2026; when unsure, be general rather than wrong.
- Resources: only free, real URLs you have verified exist (WebSearch/WebFetch). Prefer: 3Blue1Brown, Andrej Karpathy, Jay Alammar (Illustrated Transformer), Google ML Crash Course, fast.ai, Hugging Face course, Lilian Weng's blog, Anthropic & OpenAI docs/blogs, Pinecone learning center, DeepLearning.AI short courses, Chip Huyen, Sebastian Raschka, Simon Willison, StatQuest, Elements of AI.
