#!/usr/bin/env python3
"""Validate AI Masterclass course JSON files against CONTENT_SCHEMA.md.

Usage: python3 tools/validate_course.py [file.json ...]
With no args validates every courses/*/m*.json.
A directory argument validates every m*.json inside it.
"""
import json, sys, glob, os

BLOCK_FIELDS = {
    "heading": ["text"], "text": ["text"], "bullets": ["items"],
    "callout": ["style", "title", "text"], "quote": ["text"], "table": ["headers", "rows"],
    "compare": ["left", "right"], "steps": ["steps"], "flashcards": ["cards"],
    "match": ["pairs"], "order": ["items"], "reflect": ["prompt", "answer"],
    "check": ["question"], "diagram": ["kind"], "scatter": ["points"],
    "linechart": ["series"], "barchart": ["bars"], "code": ["code"],
}
DIAGRAM_KINDS = {"flow", "stack", "nested", "cycle", "hub", "tree", "graph"}
CALLOUT = {"tip", "analogy", "jargon", "warning", "insight", "example", "history"}
errors = []
seen_ids = set()


def err(where, msg):
    errors.append(f"{where}: {msg}")


def check_question(q, where):
    for f in ["id", "type", "question", "options", "answer", "explanation"]:
        if f not in q:
            err(where, f"question missing '{f}'")
            return
    if q["id"] in seen_ids:
        err(where, f"duplicate id {q['id']}")
    seen_ids.add(q["id"])
    if q["type"] not in ("single", "multi", "truefalse"):
        err(where, f"bad question type {q['type']}")
    n = len(q["options"])
    if not q["answer"] or any((not isinstance(a, int)) or a < 0 or a >= n for a in q["answer"]):
        err(where, f"{q['id']} answer indices out of range")
    if q["type"] == "single" and len(q["answer"]) != 1:
        err(where, f"{q['id']} single must have 1 answer")
    if q["type"] == "multi" and len(q["answer"]) < 2:
        err(where, f"{q['id']} multi needs >=2 answers")
    if q["type"] == "truefalse" and q["options"] != ["True", "False"]:
        err(where, f"{q['id']} truefalse options must be ['True','False']")


def check_block(b, where):
    t = b.get("type")
    if t not in BLOCK_FIELDS:
        err(where, f"unknown block type {t}")
        return
    for f in BLOCK_FIELDS[t]:
        if f not in b:
            err(where, f"{t} block missing '{f}'")
    if t == "callout" and b.get("style") not in CALLOUT:
        err(where, f"bad callout style {b.get('style')}")
    if t == "check" and "question" in b:
        check_question(b["question"], where)
    if t == "diagram":
        k = b.get("kind")
        if k not in DIAGRAM_KINDS:
            err(where, f"bad diagram kind {k}")
        elif k == "tree":
            if "root" not in b:
                err(where, "tree needs root")
        elif k == "graph":
            ids = {n["id"] for n in b.get("nodes", [])}
            for n in b.get("nodes", []):
                if not (0 <= n.get("x", -1) <= 100 and 0 <= n.get("y", -1) <= 100):
                    err(where, f"graph node {n.get('id')} x/y out of 0..100")
            for e in b.get("edges", []):
                if e.get("from") not in ids or e.get("to") not in ids:
                    err(where, f"graph edge {e} refers to unknown node")
        else:
            if not b.get("items"):
                err(where, f"diagram {k} needs items")
            if k == "hub" and "center" not in b:
                err(where, "hub needs center")
    if t == "scatter":
        labels = {p["label"] for p in b["points"]}
        for a in b.get("arrows", []):
            if a.get("from") not in labels or a.get("to") not in labels:
                err(where, f"scatter arrow {a} refers to unknown point label")


def validate(path):
    where = os.path.join(os.path.basename(os.path.dirname(path)), os.path.basename(path))
    try:
        with open(path, encoding="utf-8") as fh:
            m = json.load(fh)
    except Exception as e:
        err(where, f"JSON parse error: {e}")
        return
    for f in ["id", "number", "title", "subtitle", "description", "icon", "color", "lessons", "checkpoint"]:
        if f not in m:
            err(where, f"module missing '{f}'")
    for i, l in enumerate(m.get("lessons", [])):
        lw = f"{where}/{l.get('id', i)}"
        for f in ["id", "title", "subtitle", "minutes", "objectives", "blocks", "terms", "resources", "quiz"]:
            if f not in l:
                err(lw, f"lesson missing '{f}'")
        if l.get("id") in seen_ids:
            err(lw, "duplicate lesson id")
        seen_ids.add(l.get("id"))
        for j, b in enumerate(l.get("blocks", [])):
            check_block(b, f"{lw}/block{j}")
        for q in l.get("quiz", []):
            check_question(q, f"{lw}/quiz")
        for t in l.get("terms", []):
            if "term" not in t or "definition" not in t:
                err(lw, "term missing term/definition")
        for r in l.get("resources", []):
            if not str(r.get("url", "")).startswith("http"):
                err(lw, f"resource bad url {r}")
        if len(l.get("blocks", [])) < 15:
            err(lw, f"only {len(l.get('blocks', []))} blocks (want 18+)")
    cp = m.get("checkpoint", {})
    for q in cp.get("questions", []):
        check_question(q, f"{where}/checkpoint")
    if len(cp.get("questions", [])) < 12:
        err(where, "checkpoint needs ~15 questions")


args = sys.argv[1:] or sorted(glob.glob(os.path.join(os.path.dirname(__file__), "..", "courses/*/")))
files = []
for a in args:
    files += sorted(glob.glob(os.path.join(a, "m*.json"))) if os.path.isdir(a) else [a]
# ids must be unique per course, not across courses
by_dir = {}
for p in files:
    by_dir.setdefault(os.path.dirname(os.path.abspath(p)), []).append(p)
for d, ps in by_dir.items():
    seen_ids.clear()
    for p in ps:
        validate(p)
if errors:
    print("\n".join(errors))
    print(f"FAILED: {len(errors)} problem(s)")
    sys.exit(1)
print(f"OK: {len(files)} file(s) valid")
