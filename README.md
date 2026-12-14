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
- **Windows:** download `Masterclass-<version>.msi` from the latest [release](../../releases). The installer is per user and
  includes Java. It is not code-signed, so Windows SmartScreen asks once: "More info" → "Run anyway".
- **macOS:** build it yourself (below).
- **Courses:** download the `.mcourse` files you want from the same release, then in the app click "+ Add course…".
  To update a course, add the newer file again: your progress is kept.

## Build

```bash
./run.sh                                     # dev run; reads courses straight from ./courses
./gradlew :composeApp:createDistributable    # macOS .app in composeApp/build/compose/binaries/main/app
./gradlew :composeApp:packageDmg             # macOS .dmg
./gradlew :composeApp:packageMsi             # Windows .msi (must run on Windows)
python3 tools/pack_course.py                 # validate + pack every course into dist/courses/<id>.mcourse
```

GitHub Actions (`.github/workflows/build.yml`) validates and packs the courses and builds the Windows installer on every push.
Pushing a tag such as `v1.1.0` publishes a release with the `.msi` and all `.mcourse` files.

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
1. Create `courses/<id>/course.json` (title, colours, level names – copy an existing one) and an outline document.
2. Write `m01.json … m12.json` following `CONTENT_SCHEMA.md`.
3. Check with `python3 tools/validate_course.py courses/<id>`, try it with `./run.sh`, pack it with `tools/pack_course.py`.

Dev switches (environment variables):
- `MASTERCLASS_COURSES_DIR=/path/to/courses` – read course folders from disk (what `run.sh` does).
- `MASTERCLASS_HOME=/tmp/x` – use a throwaway data folder (progress, installed courses).
- `MASTERCLASS_COURSE=ble` opens a course; `MASTERCLASS_SCREEN=lesson:b01-l1|course|tests|stats|glossary` picks a screen.
- `MASTERCLASS_CHECK=1` prints content stats; with `MASTERCLASS_INSTALL=a.mcourse,…` it imports files first;
  `MASTERCLASS_SIMULATE=1` runs the game loop on a throwaway profile.
