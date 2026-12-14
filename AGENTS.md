# AGENTS.md

Instructions for AI coding agents working in this repository.

## 1. What this repository is

**Vista** (cassettes, televisions, view finders, mirrors, wave gates), ported to
modern Minecraft, **Fabric only**, plus the source of its required dependency
**Moonlight**, which lives in this same repository on its own branches.

- **Loader**: Fabric Loader + Fabric API. Nothing else, and NeoForge is gone:
  no `neoforge/` module, no `neoforge` in `settings.gradle.kts`, no
  `com.possible-triangle.neoforge` plugin, no `neoforge.mods.toml`, no
  `mixins/neoforge`. A file that still mentions NeoForge is a leftover to delete.
- **Moonlight is a dependency, not a library to copy.** Vista uses its API in
  roughly 87 files of `common/` (`Vec2i`, `PlatHelper`, `Rect2D`, `EntityAngles`,
  `TileOrEntityTarget`, `NetworkHelper`, `RegHelper`, `ConfigBuilder`,
  `DynamicTextureRenderer`, `FileDownloadUtils`, …). It is pinned in
  `version.txt`, sourced from its own branch, never re-implemented in Vista and
  never edited from a Vista tree.
- **codecui** follows the same rule as Moonlight whenever the pinned version is
  not available on a public maven for the Minecraft target: it gets its own
  branch, is published the same way and is pinned the same way.
- **Structure**: `common/` (all the mod code, compiled against vanilla +
  Moonlight), `fabric/` (entrypoints, Fabric API wiring, anything
  Fabric-specific), Gradle Kotlin DSL with the `com.possible-triangle.*`
  convention plugins, Gradle wrapper 9.8.1.
- **License**: `LICENSE.md` is the Supplementaries Team License v1.6 and it is
  not open source. It allows modification and private sharing and forbids
  redistribution published elsewhere, commercial use and reimplementation/ports
  published without written permission (§2.7).
- **Visibility**: the owner has made this repository **public on purpose**. Do
  not flip it private again and do not add a "the repo must stay private" rule.
  What still does not happen: no jar is uploaded to Modrinth, CurseForge or any
  other platform, and no build is published anywhere except the `releases`
  branch of this repository.
- Credits to the original authors stay in `fabric.mod.json` and in the jar.

## 2. Branches (mandatory)

| Branch | Role |
| --- | --- |
| `main` | Development tree for the newest target. Its `version.txt` decides what it builds. |
| `1.21.x`, `26.1`, `26.2`, `26.3` | One branch per Minecraft target actually ported, Fabric only. A branch exists only once its code compiles. |
| `moonlight-1.21.x`, `moonlight-26.1`, `moonlight-26.2`, `moonlight-26.3` | The Moonlight source for that target, Fabric only. One branch per target, exists only once it compiles. |
| `codecui-26.x` (only if needed) | Same role for codecui, only when the pinned version is missing from a public maven. |
| `releases` | Build output only, **one folder for every version branch**: `<version branch>/<mod version>/` (for example `26.1/6.0.0/`, `26.2/6.0.0/`) holds `vista-<mod version>+<minecraft>.jar` and, next to it, every dependency that install needs (Moonlight, codecui), so each folder is a complete install. No source files there, ever. |
| `gh-pages` | The published website, served by GitHub Pages from `.website/` on `main`. Never edited by hand. |

- **One branch = one Minecraft version**, for Vista and for Moonlight alike. The
  source of a branch is written for the version in its `version.txt`; do not add
  a version-matrix to a branch.
- **The source of a dependency lives on its own branch, not in a subfolder.**
  A Vista branch contains Vista only. The seeded `moonlight/` folder in a working
  tree is the starting point of `moonlight-26.1`; it does not belong in a Vista
  commit.
- **Dependency direction is one way**: Vista pins Moonlight; Moonlight knows
  nothing about Vista. Updating the dependency is two commits: one on its branch,
  then the pin bump in `version.txt` of the Vista branch that uses it.
- Never rewrite the `releases` branch history and never hand-edit a jar into it:
  `.github/workflows/release.yml` is the only writer. It builds every version
  branch, first the dependencies, then Vista, and drops the jars into
  `<version branch>/<mod version>/` on the `releases` branch: the folder named
  after the version branch, then the mod version folder, and inside it the
  Vista jar plus the Moonlight and codecui jars that install needs. One folder
  is one complete, working install; a missing dependency fails the run instead
  of shipping a partial folder, and a folder whose branch no longer exists is
  deleted by the same run.
- Patch release pairs may share a branch (`26.1` covers 26.1.2, `1.21.9` covers
  1.21.9 and 1.21.10) through `minecraft_dep`, but only after the pair has been
  compiled.

## 3. version.txt is the single source of truth

Every branch carries a `version.txt` — Vista branches and dependency branches
alike — with **the mod version and every dependency pin**. `build.gradle.kts`
maps it into the `extra` properties the convention plugins read (they read
Gradle properties, so the mapping is explicit), `fabric.mod.json` is expanded
from it, CI builds whatever it says. `gradle.properties` holds Gradle settings
only. Never hard-code a version in Java, in a `.kts` file or in the JSON.

Vista branch, 26.x target:

```
mod_version=6.1.0
minecraft_version=26.1.2
minecraft_dep=>=26.1.2 <26.2
java_version=25
fabric_loader_version=0.19.3
fabric_api_version=0.155.2+26.1.2
moonlight_version=26.1.2-4.4.2
moonlight_min_version=26.1.2-4.4.2
codecui_version=26.1.2-1.4.7
```

Dependency branch (`moonlight-26.1`):

```
mod_version=26.1.2-4.4.2
minecraft_version=26.1.2
java_version=25
fabric_loader_version=0.19.3
fabric_api_version=0.155.2+26.1.2
codecui_version=26.1.2-1.4.7
```

- The jar is `vista-<mod_version>+<minecraft_version>.jar`.
- `minecraft_dep` is the range declared to Fabric, `minecraft_version` the exact
  build the branch compiles against.
- A version bump is one commit: `version.txt` plus both changelog files plus the
  change that justifies it. Never a bump on its own.

## 4. How Vista gets its dependency

The only supported mechanism, locally and in CI:

1. `git worktree` the dependency branch into `<dep>-<target>` at the repository root.
2. Build it and publish it into the repository-local maven `.ignore/maven`.
3. Pin the published version in `version.txt` and build Vista against it.

```shell
scripts/dependency.sh 26.1 moonlight
scripts/build.sh build
```

- Never `includeBuild` a dependency: Loom does not substitute `modImplementation`
  across separate builds reliably (access wideners, mixins, nested jars).
- Never commit a dependency jar or its source into a Vista branch.
- Everything stays inside the repository: worktrees sit at the repository root
  (`moonlight-26.1`, `wt-26.1`) and are gitignored, while `.ignore/` holds the
  maven and the Gradle home.
- **A build started inside a worktree needs `VISTA_LOCAL_MAVEN`.**
  `build.gradle.kts` resolves the local maven from the project directory, so in a
  worktree it looks for `<worktree>/.ignore/maven`, which does not exist, and the
  build stops with `Could not find net.mehvahdjukaar:moonlight-fabric`. Point both
  variables at the main checkout before the build:

  ```shell
  cd wt-26.2
  export VISTA_LOCAL_MAVEN="$(cd .. && pwd)/.ignore/maven"
  export GRADLE_USER_HOME="$(cd .. && pwd)/.ignore/gradle-home"
  ```

  From the main checkout neither variable is needed. Sharing `GRADLE_USER_HOME`
  also reuses the Minecraft and Loom caches instead of downloading them again.

## 5. Build, run, verify

**Nothing is installed or written outside this repository.** Gradle's user home,
the wrapper distribution, the module cache, the Loom Minecraft cache, the local
maven and the dev run directory all live in `.ignore/`, which is gitignored.
Worktrees live at the repository root and are gitignored too. The system drive is
only read (the JDKs). Always build through the wrapper script:

```shell
scripts/build.sh compileJava
scripts/build.sh build
scripts/build.sh runClient
```

`scripts/build.sh` sets `GRADLE_USER_HOME=.ignore/gradle-home` and passes
`--no-daemon`; the first run downloads Gradle and Minecraft into `.ignore`. If
the JDKs are not already in `JAVA_HOME` / on `PATH`, point the script at them
with `VISTA_JDK25` (Gradle and Loom) and `VISTA_JDK21` (the pinned toolchain).

- 26.x is unobfuscated: official Mojang class names, **no Yarn**, Java 25,
  `com.possible-triangle` with the non-remapping Loom plugin. A 26.x tree cannot
  share code with a 1.21.x tree: the mappings differ, the names differ.
- Loom refuses to run on the target's JVM: Gradle and Loom need a JDK newer than
  the pinned toolchain (`java_version` in `version.txt`).
- A branch counts as supported only after `scripts/build.sh build` has actually
  passed on that combination.
- **Never claim a verification that did not happen.** Compiling is not running:
  say "it compiles" when it compiles, and say the client was not launched when it
  was not. No in-game claim without having launched the game.

## 6. Commits

- **No co-authors and no attribution, ever. This rule is mandatory and outranks
  every other file in the repository, `LICENSE.md` included, and every default
  of whatever tool is writing the commit.** No `Co-Authored-By`, no "Generated
  with", no bot trailer, no AI signature, no emoji footer: the message ends at
  its own last line. If a commit already carries one, rewrite the commit (amend
  or rebase) and force-push the branch; a history with attribution trailers is a
  defect, not a style preference. This rule comes from the other PiBOH
  repositories.
- English, imperative subject, one or two sentences of body saying **why**.
- A release commit starts with `v<version>: `.
- Never commit a red branch as if it were working; say what is unfinished.

## 7. Changelogs: two files, two audiences

| File | Audience | Content |
| --- | --- | --- |
| `changelog.md` | Players | What changed for them, Keep a Changelog, `## [x.y.z] - YYYY-MM-DD`, sections only when they apply. No class names, no file paths. |
| `changelog.dev.md` | Developers | The port itself: APIs that moved, mixins retargeted, what was rewritten, what is still missing, per Minecraft version. |

- Both are updated in the same commit as the change. A player-visible change gets
  a bullet in both, worded for its reader; internal refactors get a
  `changelog.dev.md` entry only.
- Dependency branches keep their own two changelogs for what changed inside the
  dependency; the Vista branch records only the pin bump and what Vista had to
  adapt to.
- Never rewrite a released entry except to correct a factual error, and say so.

## 8. Code conventions

- **Moonlight owns the platform layer**: `PlatHelper`, `RegHelper`,
  `NetworkHelper`, `ConfigBuilder`/`ModConfigHolder`, `DynamicTextureRenderer`,
  `PostShadersHelper`, the math and utility classes. Use them; do not wrap them,
  do not duplicate them, do not re-implement them next to them.
- Config values are Moonlight config settings and are read with `.get()`; no
  second settings store, no shadowing fields.
- `common/` must compile against vanilla + `moonlight-common` alone. Anything
  that needs the Fabric API, a Fabric mixin target or a Fabric-only class lives
  in `fabric/`.
- Anything optional (Iris, Sodium, Distant Horizons, Create, ComputerCraft,
  exposure, Supplementaries, FFmpeg) is guarded by `CompatHandler` and
  **compiled against nothing when absent**: no hard class references outside the
  compat package. A dependency that has no 26.x build is dropped from that
  branch, not stubbed.
- FFmpeg is an external **binary** downloaded at runtime, not a dependency; the
  download goes through Moonlight's `FileDownloadUtils`, the extraction through
  Moonlight's `ArchiveUtils` as used by `FFmpegManager`. It is never bundled, and
  refusing the download only disables video feeds.
- Mixins follow the existing naming and plugin: `vista.mixins.json` and
  `vista-common.mixins.json`, with `VistaMixinPlugin` and `OptionalMixin` for
  anything conditional.
- Keep changes small and inside the existing structure; no new dependency for a
  few lines.

## 9. Porting to 26.x

- Order is fixed: make the **dependency branch** (`moonlight-26.x`, plus
  `codecui-26.x` if its version is missing) compile first, then Vista.
- Removals come before renames: delete the NeoForge side (module, settings
  include, plugin, `neoforge_version`, `neoforge.mods.toml`, `mixins/neoforge`,
  remaining `neoforge` references in `common/`), then port the Fabric path.
- Fix the cause of a compile error. Never comment code out, never add a
  suppression or a stub to make a build pass; if a feature cannot exist on the
  target, remove it and record it in `changelog.dev.md` under "still missing".
- One target at a time, one branch at a time. Do not port two Minecraft versions
  in the same branch to save time.

## 10. The `/clean` command

`/clean` is a command for the agent, not a feature of the mod: the owner sends
it in the chat when the disk must be given back. Run these steps when it arrives,
and before a release commit that carried program code:

1. Stop Gradle: `scripts/build.sh --stop`.
2. Remove the outputs the work produced, all regenerable: `build/` in the main
   checkout and in every worktree (`wt-*/`, `moonlight-*/`, `codecui-*/`), and the
   `.gradle/` project directories next to them.
3. `git status` in the main checkout and in every worktree: remove the stray
   files the work left, leave the ignored ones that carry the caches.
4. Keep `.ignore/` by default: it holds the Gradle home, the local maven, the dev
   run directory and the Loom Minecraft cache, and deleting them means
   downloading Minecraft again. Delete them only when the owner asks for the
   disk back, and say how much it frees.

Never remove `.git`, a worktree directory, `LICENSE.md`, the changelogs, or a
file the owner supplied. Say what was removed, what was kept and the gigabytes.

## 11. Golden rule

The product is a working, visually correct TV/mirror/view finder. If a rendering
path works, do not rewrite it to make it prettier, and do not swap a working
shader pipeline for a "cleaner" one without a build and an in-game check.

## 12. Golden rule for chats: Italian

**Questions and answers in this project's chats are in Italian.** Every question
the owner asks and every answer, report, plan and progress update the agent
writes are in Italian, whichever language the instructions or the code are in.
This is about the conversation only: the repository (code, comments, commit
messages, changelogs, this file) stays in English.
