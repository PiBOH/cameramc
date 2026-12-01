# Developer changelog

The port itself: what moved, what was rewritten, what is still missing, per
Minecraft version. Player-facing changes live in `changelog.md`.

## [Unreleased]

### Rules

- `AGENTS.md` rewritten for the 26.x target: the mod is **Fabric only**, NeoForge
  support is dropped, and **Moonlight is a required dependency again** (it was
  declared forbidden in the previous rules, which no longer match the code:
  `common/` uses Moonlight's API in 87 files).
- Moonlight and, when needed, codecui live on their own branches
  (`moonlight-26.x`, `codecui-26.x`), not in a subfolder of a Vista branch. Vista
  pins them in `version.txt` and pulls them through `scripts/dependency.sh`,
  which materialises the branch into `.ignore/` and publishes it into the
  repository-local maven `.ignore/maven`.
- `version.txt` is the single source of truth on every branch, dependency
  branches included. `gradle.properties` keeps Gradle settings only.
- `scripts/build.sh` and `scripts/dependency.sh` are the only supported entry
  points; both keep Gradle's home, the Minecraft cache and the published
  dependencies inside `.ignore/`.

### Moonlight 26.1 — done

- Branch `moonlight-26.1`, version `26.1.2-4.4.2`: Fabric only, `neoforge/`
  removed, `settings.gradle.kts` includes `common` and `fabric` only.
- `version.txt` drives the build through an explicit `branchVersions` mapping in
  `build.gradle.kts`; no version is hard-coded in the Kotlin DSL.
- `compileJava` passes (7m36s). The jars are published into `.ignore/maven`, so
  Vista resolves `moonlight-common` / `moonlight-fabric` from there.
- The client has not been launched on 26.1: compiling is not running.

### Vista 26.1 — in progress, does not compile yet

- The tree lives in `.ignore/staging/vista-26.1`, not on a branch: a branch
  exists only once it compiles. It is a Fabric-only copy of `common/` (208 Java
  files) and `fabric/` (19), with `neoforge/` deleted.
- `settings.gradle.kts` is `include("common", "fabric")`, the build resolves
  Moonlight and codecui from `.ignore/maven`, and the shell finally reaches
  `:common:compileJava`.
- The access widener is rewritten for 26.1.2 (namespace `official`, one entry per
  member that actually exists) and the mixin configs are pruned of every compat
  entry.
- Every optional integration is **removed, not stubbed**: `integration/` and
  `mixins/compat/` are gone (`IrisCompat`, `SableCompat*`, `SuppCompat`,
  `RefurbishedFurnitureCompat*`, `SupernaturalCompat`, `VampirismCompat`,
  `CanvasTapeTextures`, `WatermediaSession`). None of those mods has a 26.x
  build, and `CompatHandler` cannot reference classes that do not exist.
- `:common:compileJava` currently reports 2012 errors across 94 of the 208 files.
  They group into:

  | group | what it is |
  | --- | --- |
  | `cannot find symbol` (1444) | `net.minecraft.resources.ResourceLocation` → `Identifier`, moved helpers, the removed compat symbols |
  | record accessors | `ChunkPos.x()` / `z()` replaced by the record components; same for `SpriteContents.FrameInfo`, `Vec3i` users |
  | `does not override` (132) | `BlockEntityRenderer<T>` became `BlockEntityRenderer<T, S>` and `render` now takes a render state |
  | visibility | `Level.isClientSide` is private on 26.1; callers go through `isClientSide()` |

- After the mechanical pass the render path needs judgement, not search and
  replace: 26.1 draws through a framegraph (`LevelRenderer` targets collected in
  `LevelTargetBundle`, `PostChain` replacing the `ShaderInstance` post chain,
  `GpuBufferSlice` replacing the saved `RenderSystem` matrices). That is the
  largest remaining piece and it is what the TV, mirror and view finder feeds
  hang on.

### Still missing

- codecui 26.1.2-1.4.7 may not be published on a public maven; if it is missing,
  it gets the same branch treatment as Moonlight (`codecui-26.1`).
- No player-facing 26.x jar exists, so `changelog.md` has no 26.x entry yet.
