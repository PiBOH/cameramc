#!/usr/bin/env bash
# Materialise a dependency branch (Moonlight, codecui) so the Vista build can
# resolve it, without writing anything outside this repository.
#
#   scripts/dependency.sh 26.1 moonlight
#   scripts/dependency.sh 26.1 codecui
#
# What it does:
#   1. checks the branch <dep>-<target> out into <dep>-<target> at the
#      repository root (a git worktree, so the branch stays the single source
#      of truth; the folder is gitignored);
#   2. builds it and publishes it into the repository-local maven .ignore/maven;
#   3. leaves the published version in that maven for `scripts/build.sh`.
#
# The version it publishes is whatever the branch's version.txt says, so pin the
# same value in the Vista branch's version.txt afterwards.

set -euo pipefail

if [[ $# -lt 1 ]]; then
    echo "usage: scripts/dependency.sh <minecraft target> [dep]" >&2
    echo "  e.g. scripts/dependency.sh 26.1 moonlight" >&2
    exit 2
fi

target="$1"
dep="${2:-moonlight}"

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root"

branch="$dep-$target"
tree="$root/$branch"
maven="$root/.ignore/maven"

mkdir -p "$root/.ignore" "$maven"

if [[ -d "$tree" ]]; then
    # Reuse the existing worktree and bring it to the branch head.
    git -C "$tree" checkout --quiet "$branch"
    git -C "$tree" reset --quiet --hard "origin/$branch" 2>/dev/null || true
else
    if ! git rev-parse --verify --quiet "$branch" >/dev/null; then
        echo "error: branch '$branch' does not exist; a dependency branch is" >&2
        echo "       created only once it compiles (see AGENTS.md section 2)." >&2
        exit 1
    fi
    git worktree add --quiet "$tree" "$branch"
fi

export GRADLE_USER_HOME="$root/.ignore/gradle-home"
mkdir -p "$GRADLE_USER_HOME"

if [[ -n "${VISTA_JDK25:-}" ]]; then
    export JAVA_HOME="$VISTA_JDK25"
elif [[ -n "${VISTA_JDK21:-}" ]]; then
    export JAVA_HOME="$VISTA_JDK21"
fi

# publishToMavenLocal honours maven.repo.local, which keeps the artifacts inside
# the repository instead of the user's ~/.m2.
"$tree/gradlew" --no-daemon -p "$tree" \
    -g "$GRADLE_USER_HOME" \
    -Dmaven.repo.local="$maven" \
    publishToMavenLocal

echo
echo "published '$branch' into $maven"
echo "pin its version (from $tree/version.txt) in this branch's version.txt"
