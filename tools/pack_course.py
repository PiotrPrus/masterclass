#!/usr/bin/env python3
"""Pack course folders into .mcourse files that the Masterclass app imports ("Add course…").

A .mcourse file is a plain zip with course.json and m01.json … m30.json at the top level.
Each course is validated first; a course that fails validation is not packed.

Usage:
  python3 tools/pack_course.py                 # every folder in courses/ -> dist/courses/<id>.mcourse
  python3 tools/pack_course.py courses/ble     # one course
  python3 tools/pack_course.py -o out/ courses/ai courses/ble
"""
import argparse, glob, json, os, subprocess, sys, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

ap = argparse.ArgumentParser()
ap.add_argument("folders", nargs="*")
ap.add_argument("-o", "--out", default=os.path.join(ROOT, "dist", "courses"))
args = ap.parse_args()
folders = args.folders or sorted(d for d in glob.glob(os.path.join(ROOT, "courses", "*")) if os.path.isdir(d))
os.makedirs(args.out, exist_ok=True)
failed = False
for folder in folders:
    info_path = os.path.join(folder, "course.json")
    modules = sorted(glob.glob(os.path.join(folder, "m[0-9][0-9].json")))
    if not os.path.isfile(info_path) or not modules:
        print(f"skip {folder}: needs course.json and m01.json…")
        continue
    cid = json.load(open(info_path, encoding="utf-8"))["id"]
    check = subprocess.run([sys.executable, os.path.join(ROOT, "tools", "validate_course.py"), folder], capture_output=True, text=True)
    if check.returncode != 0:
        print(f"FAILED {cid}:\n{check.stdout}")
        failed = True
        continue
    target = os.path.join(args.out, f"{cid}.mcourse")
    with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as z:
        z.write(info_path, "course.json")
        for m in modules:
            z.write(m, os.path.basename(m))
    print(f"packed {cid}: {len(modules)} modules -> {target} ({os.path.getsize(target) // 1024} KB)")
sys.exit(1 if failed else 0)
