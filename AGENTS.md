# AGENTS.md

Instructions for AI coding agents working in this repository.

## 1. What this repository is

**Vista** (cassettes, TVs, view finders, mirrors, wave gates), ported to modern
Minecraft and **Fabric only**.

- **Loader**: Fabric Loader + Fabric API. Nothing else. Moonlight, Architectury,
  NeoForge, Cloth Config, Mod Menu and the bundled Sable companion are gone and
  must not come back: the port exists to depend on the Fabric API at most.
- **Language/build**: Java (per target, see `version.txt`), Gradle with Fabric
  Loom. One project, `src/main/java`.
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
| `main` | Development tree. Default branch. Its `version.txt` decides the target it builds. |
| `1.21.2` … `1.21.11` | One branch per Minecraft target actually ported. A branch exists only once its code compiles. |
| `26.2`, `26.3` | The unobfuscated 26.x trees: official class names, no Yarn mappings, Java 25, Loom's non-remapping plugin. They cannot share a tree with 1.21.x. |
| `releases` | Build output only, **one branch for every version of the mod**: `releases/<mod version>/vista-<mod version>+<minecraft>.jar`, one jar for each Minecraft version inside the same folder. No source files there, ever. |

- **One branch = one Minecraft version.** The source of a branch is written for
  the version in its `version.txt`; do not add a version-matrix to a branch.
- Never rewrite the `releases` branch history and never hand-edit a jar into it:
  `.github/workflows/release.yml` is the only writer. It picks up every version
  branch, builds it, and drops its jar into `releases/<mod version>/`, so a
  single folder holds the jar of the mod for every Minecraft version it supports.
- The website lives in `.website/` on `main` and is published to the `gh-pages`
  branch, which is what GitHub Pages serves.
- Patches release pairs may share a branch (`1.21.2` covers 1.21.2 and 1.21.3,
  `1.21.6` covers 1.21.6 and 1.21.7, `1.21.9` covers 1.21.9 and 1.21.10) through
  `minecraft_dep`, but only after the pair has been compiled.

## 3. version.txt is the single source of truth

Every branch carries a `version.txt` with **the mod version and every dependency
pin**. `build.gradle` reads it, `fabric.mod.json` is expanded from it, CI builds
whatever it says. Never hard-code a version in Java, Gradle or the JSON.

```
mod_version=6.0.0
minecraft_version=1.21.11
minecraft_dep=>=1.21.11 <1.21.12
yarn_mappings=1.21.11+build.6
fabric_loader_version=0.20.1
fabric_api_version=0.141.6+1.21.11
java_version=21
```

- The jar is `vista-<mod_version>+<minecraft_version>.jar`.
- A version bump is one commit: `version.txt` plus both changelog files plus the
  change that justifies it. Never a bump on its own.

## 4. Build, run, verify

**Nothing is installed or written outside this repository.** Gradle's user home,
the wrapper distribution, the module cache, the Loom Minecraft cache and the dev
run directory all live in `.ignore/`, which is gitignored. The system drive is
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
Loom refuses to run on the target's JVM, so Gradle and Loom need **JDK 25**
while the project pins the target toolchain (21 for 1.21.x, 25 for 26.x).
Never run `./gradlew` directly: it would put caches back on the system drive.

- A row in `version.txt` counts as supported only after `./gradlew build` has
  actually passed on that combination.
- **Never claim a verification that did not happen.** Compiling is not running:
  say "it compiles" when it compiles, and say the client was not launched when
  it was not. No in-game claim without having launched the game.

## 5. Commits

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

## 6. Changelogs: two files, two audiences

| File | Audience | Content |
| --- | --- | --- |
| `changelog.md` | Players | What changed for them, Keep a Changelog, `## [x.y.z] - YYYY-MM-DD`, sections only when they apply. No class names, no file paths. |
| `changelog.dev.md` | Developers | The port itself: APIs that moved, mixins retargeted, what was rewritten, what is still missing, per Minecraft version. |

- Both are updated in the same commit as the change. A player-visible change gets
  a bullet in both, worded for its reader; internal refactors get a
  `changelog.dev.md` entry only.
- Never rewrite a released entry except to correct a factual error, and say so.

## 7. Code conventions

- `src/main/java/net/mehvahdjukaar/vista/platform` owns everything the mod used
  to take from a library: `Registrar` (registration), `VistaPlatform` (environment
  and hooks), `platform/config/VistaConfig` (JSON config), `vista.network` (payloads).
  Do not re-implement those concerns elsewhere.
- Config values are `VistaConfig` settings and are read with `.get()`; no second
  settings store, no shadowing fields.
- Anything optional (Iris, Distant Horizons, Create, ComputerCraft, FFmpeg) is
  guarded by `CompatHandler` and **compiled against nothing when absent**: no
  hard class references outside the compat package.
- FFmpeg is an external **binary** downloaded at runtime, not a dependency; its
  download and extraction go through `vista.util.FileDownloadUtils` and
  `vista.util.ArchiveUtils`.
- Keep changes small and inside the existing structure; no new dependency for a
  few lines.

## 8. Golden rule

The product is a working, visually correct TV/mirror/view finder. If a rendering
path works, do not rewrite it to make it prettier, and do not swap a working
shader pipeline for a "cleaner" one without a build and an in-game check.
