#!/usr/bin/env bash
# Builds Vista without writing anything outside the repository.
#
# Gradle's user home, the wrapper distribution, the module cache and the Loom
# Minecraft cache all live in .ignore/gradle-home, which is gitignored. The
# system drive is only read (the JDKs), never written to.
#
#   scripts/build.sh compileJava
#   scripts/build.sh build
#
# JDKs: set VISTA_JDK25 (Gradle and Loom) and VISTA_JDK21 (the toolchain the
# project pins) if they are not already in JAVA_HOME / on PATH.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export GRADLE_USER_HOME="$root/.ignore/gradle-home"
mkdir -p "$GRADLE_USER_HOME"

if [ -n "${VISTA_JDK25:-}" ]; then
    export JAVA_HOME="$VISTA_JDK25"
fi

args=("$@")
if [ -n "${VISTA_JDK21:-}" ]; then
    args+=("-Porg.gradle.java.installations.paths=$VISTA_JDK21")
fi

exec "$root/gradlew" \
    --project-dir "$root" \
    --console=plain \
    --no-daemon \
    "${args[@]}"
