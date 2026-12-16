# Masterclass — Zero to Hero

A gamified Compose Multiplatform desktop app (macOS, Windows) for learning in ~30-minute daily lessons.
The app is a **course player**: it ships without courses. Each course is a `.mcourse` file that you add from the
**All courses** screen ("+ Add course…"). Everyone installs only the courses they want.

| Course | Folder | Language | Outline |
|---|---|---|---|
| AI Masterclass — ML, LLMs, embeddings, RAG, agents (no code) | `courses/ai` | English | `CURRICULUM.md` |
| Mobile BLE Masterclass — Bluetooth Low Energy on Android & iOS | `courses/ble` | English | `BLE_CURRICULUM.md` |
| Microsoft Fabric Masterclass — for Power BI developers | `courses/fabric` | Polish | `FABRIC_CURRICULUM.md` |

## Get the app and courses

### Windows
1. Open the latest [release](../../releases) and download `Masterclass-<version>.msi` plus the `.mcourse` file(s) you want
   (for example `fabric.mcourse`).
2. Run the installer. It installs for the current user only (no admin rights) and includes Java.
   The installer is not code-signed, so Windows SmartScreen asks once: click "More info", then "Run anyway".
3. Start Masterclass, click "+ Add course…" and pick the `.mcourse` file.

### macOS
Build the app yourself (see [Build](#build)), copy `Masterclass.app` to `/Applications`, then add courses with
"+ Add course…" as on Windows.

### Updating
- **A course changed:** download the newer `.mcourse` and add it again with "+ Add course…". Progress is kept.
- **The app changed:** install the newer `.msi` over the old one (same upgrade code, so it replaces it). Courses and
  progress live in the data folder and are kept.

Each person installs only the courses they want; a course that is not added never shows up in the app.

## Build

```bash
./run.sh                                     # dev run; reads courses straight from ./courses
./gradlew :composeApp:createDistributable    # macOS .app in composeApp/build/compose/binaries/main/app
./gradlew :composeApp:packageDmg             # macOS .dmg
./gradlew :composeApp:packageMsi             # Windows .msi (must run on Windows)
python3 tools/pack_course.py                 # validate + pack every course into dist/courses/<id>.mcourse
python3 tools/check_links.py                 # check every resource URL in every course
```

GitHub Actions (`.github/workflows/build.yml`) validates and packs the courses and builds the Windows installer on every push
(see [Publishing a release](#publishing-a-release)).

## What's inside the app
- **All courses** – one card per course with progress, level and next lesson; combined XP, streak and activity;
  add, update or remove courses. Inside a course, the ☰ menu (top left) goes back here or switches course.
- **Today** – next lesson, daily goal ring, streak, XP, activity heatmap, tests due.
- **Course** – module map with sequential unlock and a checkpoint test per module.
- **Lessons** – articles, callouts, diagrams (flow, stack, nested, cycle, hub, tree, graph), scatter plots, charts,
  code snippets, flashcards, matching, ordering, reflection prompts, inline checks, key terms, free resources, lesson quiz.
- **Tests** – weekly review (spaced repetition, extra weight on past mistakes), module checkpoints, Jargon Blitz,
  Mistakes Gym, history with score trend.
- **Glossary** and **Progress** (course-themed levels, knowledge radar, XP curve, study minutes, badges).

App data (installed courses and progress, one file per course) lives in
`~/Library/Application Support/Masterclass/` on macOS and `%APPDATA%\Masterclass\` on Windows.

## Writing a course

### With Claude Code (recommended)
Run `/create-course <topic>` in Claude Code inside this repository (skill: `.claude/skills/create-course/SKILL.md`).
It asks you first:
- the course language (product and tool names stay in English, in quotes);
- the sources to use or avoid;
- the learner's current level and background;
- what the course must cover and what to skip;
- the depth: high level (no code), practitioner (short code snippets) or expert detail;
- the length: **overview** (~4 h, 3 modules × 3 lessons), **medium** (12–16 h, 6 × 5) or **deep dive** (30+ h, 12 × 6).

Then it researches the topic with parallel agents, writes `<ID>_CURRICULUM.md` and asks you to approve the plan,
writes the modules with one agent per module, validates everything, checks the links, and packs the `.mcourse`.

### By hand
1. Create `courses/<id>/course.json` (title, colours, 12 level names – copy an existing one) and an outline document.
2. Write `m01.json`, `m02.json`, … following `CONTENT_SCHEMA.md`. Any number of modules and lessons works; level XP
   thresholds scale with the course size.
3. Check it:
   - `python3 tools/validate_course.py courses/<id>` – format and content rules;
   - `python3 tools/check_links.py courses/<id>` – every resource URL answers;
   - `./run.sh` – try it in the app.
4. Pack it with `python3 tools/pack_course.py courses/<id>` (writes `dist/courses/<id>.mcourse`).

## Publishing a release
1. Commit and push the changes in `courses/` (and the app, if it changed) to `main`. GitHub Actions validates the courses
   and builds the installer; the files are attached to the run as artifacts.
2. Tag a version and push the tag:
   ```bash
   git tag v1.1.0 && git push origin v1.1.0
   ```
3. The workflow publishes a GitHub release with `Masterclass-1.1.0.msi` and every `.mcourse` file.

The repository is public, so every course in `courses/` is public too.

## Known limits
- The Windows installer is not code-signed (SmartScreen warning on first run).
- The app's own interface (buttons, headings such as "Weekly Review") is in English; course content can be in any language.
- Course content was researched and written by AI agents in December 2026 and checked by validators, not by subject
  experts. Fast-moving facts (product names, preview status, prices) date; lessons say so where it matters.
- There is no licence file yet: the code and courses can be read but not formally reused.

Dev switches (environment variables):
- `MASTERCLASS_COURSES_DIR=/path/to/courses` – read course folders from disk (what `run.sh` does).
- `MASTERCLASS_HOME=/tmp/x` – use a throwaway data folder (progress, installed courses).
- `MASTERCLASS_COURSE=ble` opens a course; `MASTERCLASS_SCREEN=lesson:b01-l1|course|tests|stats|glossary` picks a screen.
- `MASTERCLASS_CHECK=1` prints content stats; with `MASTERCLASS_INSTALL=a.mcourse,…` it imports files first;
  `MASTERCLASS_SIMULATE=1` runs the game loop on a throwaway profile.
- `MASTERCLASS_SCROLL_BENCH=1` (with `MASTERCLASS_SCREEN=lesson:…`) scrolls the lesson down and up, prints frame times and
  how many times lesson blocks recomposed, then exits. Scrolling should not recompose blocks.
