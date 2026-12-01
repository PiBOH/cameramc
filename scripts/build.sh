#!/usr/bin/env bash
# Build this repository without writing anything outside it.
#
#   scripts/build.sh compileJava
#   scripts/build.sh build
#   scripts/build.sh runClient
#
# GRADLE_USER_HOME lives in .ignore/, which is gitignored. Gradle and Loom need a
# JDK newer than the project toolchain; point VISTA_JDK25 at it when it is not
# already JAVA_HOME / on PATH. VISTA_JDK21 is kept for the 1.21.x branches, whose
# toolchain is pinned to 21.

set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root"

export GRADLE_USER_HOME="$root/.ignore/gradle-home"
mkdir -p "$GRADLE_USER_HOME"

# JDK that runs Gradle and Loom. VISTA_JDK25 wins, then VISTA_JDK21 for the old
# branches, then whatever the machine already points at.
if [[ -n "${VISTA_JDK25:-}" ]]; then
    export JAVA_HOME="$VISTA_JDK25"
elif [[ -n "${VISTA_JDK21:-}" ]]; then
    export JAVA_HOME="$VISTA_JDK21"
fi

# The 1.21.x branches pin a toolchain older than the JVM above; hand its path to
# Gradle so the toolchain is found without touching the user's global config.
args=("$@")
if [[ -n "${VISTA_JDK21:-}" ]]; then
    args+=("-Porg.gradle.java.installations.paths=$VISTA_JDK21")
fi

exec ./gradlew --no-daemon -g "$GRADLE_USER_HOME" --console=plain "${args[@]}"
