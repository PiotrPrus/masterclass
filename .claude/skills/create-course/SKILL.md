---
name: create-course
description: Research and write a new Masterclass course (courses/<id>/ + curriculum + .mcourse) the same way as the AI, BLE and Fabric courses. Interviews the user first (language, sources, learner level, focus and skips, depth, length), then researches, plans, writes modules with parallel agents, validates and packs. Use when the user asks to create, generate or research a new course for the Masterclass app.
argument-hint: "[topic]"
---

# Create a Masterclass course

You build a new course for the Masterclass app in this repository. The result is the same kind of course as the three
that exist: `courses/ai` (English, no code), `courses/ble` (English, short Kotlin/Swift code) and `courses/fabric`
(Polish with English product terms in quotes, short SQL/DAX/M/PySpark/KQL code). Read those as your reference for
quality, tone and structure.

The topic is `$ARGUMENTS`. If it is empty, ask for it in the first interview round.

## Step 0 – Read before you ask

Read these, so your questions and plan fit the app:
- `CONTENT_SCHEMA.md` – the JSON format, block types, style rules. This is the contract. Every agent must follow it.
- One existing curriculum that is closest to the new course: `CURRICULUM.md` (concepts only),
  `BLE_CURRICULUM.md` (engineer, with code) or `FABRIC_CURRICULUM.md` (non-English, product terms kept in English).
- `courses/<closest>/course.json` – fields for the course card, texts and the 12 level names.
- `ls courses/` – the course ids already taken.

## Step 1 – Interview the user

Ask all questions before you do any research. Use `AskUserQuestion` for the multiple-choice questions (one call,
up to 4 questions), then ask the open questions in one plain message and wait for the answer. If the user gives
"no preference" or skips a question, use the default in brackets and say so in the plan.

Multiple choice (`AskUserQuestion`):
1. **Language of the course** – English / Polish / other. If not English: keep tool, product and established
   technical names in English, in double quotes in running text (the Fabric rule). [English]
2. **Ideal length** –
   - **Overview (~4 h)**: 3 modules × 3 lessons = 9 lessons, 12-question checkpoints.
   - **Medium (12–16 h)**: 6 modules × 5 lessons = 30 lessons, 15-question checkpoints.
   - **Deep dive (30+ h)**: 12 modules × 6 lessons = 72 lessons, 15-question checkpoints (like the existing courses).
3. **Depth of detail** –
   - **High level**: concepts, mental models, vocabulary, decisions. No code (like the AI course).
   - **Practitioner**: concepts first, plus short `code` blocks (≤ 20 lines, ≤ 3 per lesson) where they help (like BLE and Fabric).
   - **Expert detail**: internals, edge cases, specs, numbers, troubleshooting; code where useful.
4. **Learner's current level** – Complete beginner / Knows the basics / Experienced in a neighbouring field
   (for example: a Power BI developer learning Fabric, an Android developer learning BLE) / Already practising, wants mastery.

Open questions (one message):
5. **Who is the learner?** You or someone else; their job and what they already know well. The course connects new ideas
   to what they know. For languages with grammatical gender (Polish), ask which form to use for level titles and
   direct address.
6. **Resources** – sources they trust or want used (docs, books, courses, blogs, YouTube channels, people), and any
   to avoid. Local files or links they want included. [official docs plus well-known free sources]
7. **Must have** – specific knowledge, tasks or questions the course must cover; their goal ("pass certification X",
   "talk with firmware engineers", "design a solution end to end").
8. **Worth skipping** – topics they already know or do not care about.

## Step 2 – Research (parallel agents)

Research before you plan, so the curriculum reflects the current state of the topic (today's date, not your training
data). Start 3–5 research agents in one message (`Agent`, general-purpose), each with one area of the topic, for example:
fundamentals and mental models; current tools, products and versions (with GA vs preview status); common problems,
mistakes and known errors; how practitioners talk about it (jargon, debates); the best free learning resources.

Each research agent prompt contains: the topic, the learner profile and the interview answers, its own area,
"use WebSearch/WebFetch, prefer primary sources, note the date and status of every fast-changing fact",
and "return concise notes with source URLs; do not write course files". Each agent writes its notes to
its own scratchpad subfolder, never to a shared file.

## Step 3 – Plan and get approval

1. Pick the course id: short, lowercase, `[a-z0-9_-]`, not in `courses/`. Pick a one-letter (or two-letter)
   module id prefix not used by other courses where possible (ai uses `m`, ble `b`, fabric `f`).
2. Write `<ID>_CURRICULUM.md` at the repo root, in English, using the structure of `FABRIC_CURRICULUM.md`:
   - folder, file names (`m01.json` …), module id / lesson id / question id patterns;
   - size line ("N modules × L lessons = … lessons (~30 min each)"), checkpoint size;
   - **Learner and goal** (from the interview);
   - **Language rules** (only if not English: the quotes rule, inflection, which fields stay in English);
   - **Content rules**: depth, code policy and allowed `language` values, "In the wild" jargon callout ideas,
     preferred resources (from the interview and research), fast-changing facts to verify, names that changed recently;
   - **Modules** table: `# | id | Module | Icon | Color | Lessons` with a one-line scope for every lesson.
3. Show the user the module table and the key choices (id, size, depth, language, code policy) and ask for approval.
   **Do not start writing modules before the user approves.** Writing a deep dive costs many agent hours.

## Step 4 – course.json

Create `courses/<id>/course.json` with every field of the existing ones: `id`, `title`, `short` (2–4 letters),
`subtitle`, `description`, `icon`, `color`, `color2`, `welcome`, `keepGoing`, `glossaryTitle`, `blitzSubtitle`, `tags`,
and exactly 12 `levels` (title + emoji), themed on the course, from beginner to "<topic> Hero". All learner-facing text
in the course language. Level XP thresholds scale with the number of lessons automatically, so a short course also
reaches the last level.

## Step 5 – Write the modules (parallel agents)

Start one writer agent per module (general-purpose) in one message; for a deep dive, two batches of six are fine.
Give each agent this brief, filled in:

```
You write module <mNN> (<module id> – <title>) of the "<course title>" course in the Masterclass app
(repository root: <absolute path of the repo>). Output: courses/<id>/<mNN>.json.
Read first: CONTENT_SCHEMA.md (the format and style rules – follow them exactly), <ID>_CURRICULUM.md
(learner, language rules, content rules, your module's lesson list), and courses/<closest>/m03.json as a
quality example (structure and richness, not its content).
Lessons: <L> lessons, ids <prefix>NN-l1…, ~30 min each, 18–30 blocks each, ≥ 2 visuals (diagram/chart),
≥ 2 interactive blocks, an "In the wild" jargon callout, recap bullets, 5–12 terms, 4–5 quiz questions,
2–5 resources. Checkpoint: <12|15> questions covering all lessons, passPercent 70.
Research: verify current facts with WebSearch/WebFetch. Every resource URL must be free and opened by you;
drop any you could not confirm. Say "preview" where something is in preview. When unsure, be general rather than wrong.
Language: <course language + quotes rule, or English>.
Use your own scratchpad subfolder <name> for any helper files; never write outside it except your module file.
When done, run python3 tools/validate_course.py courses/<id>/<mNN>.json and fix every error.
Reply with: lessons written, block/term/question counts, facts you were unsure about.
```

Keep the scope of each agent to its own file. Do not let two agents write the same file.

## Step 6 – Verify

Run, from the repo root, and fix what fails (send fixes back to the module's agent or edit yourself):
1. `python3 tools/validate_course.py courses/<id>` – must print `OK`.
2. `python3 tools/check_links.py courses/<id>` – replace every `BROKEN` URL; confirm `blocked` ones by search.
3. Content stats and the game loop, on a throwaway profile:
   `MASTERCLASS_HOME=$(mktemp -d) MASTERCLASS_COURSES_DIR=$PWD/courses MASTERCLASS_CHECK=1 MASTERCLASS_SIMULATE=1 ./gradlew :composeApp:run -q`
   (needs JDK 21; check the new course appears with the expected lesson, term and question counts).
4. Spot-check lessons visually: open one lesson per few modules with `MASTERCLASS_COURSE=<id>
   MASTERCLASS_SCREEN=lesson:<lesson id>` and capture only the app window by its window id. Do not simulate mouse
   clicks or cursor moves. Look for cramped diagrams, overflowing labels and wrong language.
5. If the course is not English, read a few lessons for language: correct grammar and diacritics, product terms in
   English as agreed.
6. `python3 tools/pack_course.py courses/<id>` – writes `dist/courses/<id>.mcourse`.

## Step 7 – Document and hand over

- Add the course to the course table in `README.md` and in `CONTENT_SCHEMA.md`.
- Tell the user: size (modules, lessons, terms, questions, code blocks), where the `.mcourse` is, facts the agents
  flagged as uncertain, prices or versions that will date.
- Ask before you commit, push or tag. A pushed tag `vX.Y.Z` publishes a public GitHub release with every course.
  If the course is private or personal, say so before pushing: the repository is public.
