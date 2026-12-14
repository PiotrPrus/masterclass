#!/bin/bash
# Dev launch: reads courses straight from ./courses (no .mcourse import needed).
# Needs JDK 17+; uses JetBrains Runtime 21 if present.
cd "$(dirname "$0")"
JBR="$HOME/Library/Java/JavaVirtualMachines/jbr-21.0.6/Contents/Home"
[ -d "$JBR" ] && export JAVA_HOME="$JBR"
MASTERCLASS_COURSES_DIR="$PWD/courses" ./gradlew :composeApp:run -q
