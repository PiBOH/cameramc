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
- The mechanical pass is done and its four groups are at zero:

  | before | after |
  | --- | --- |
  | `ResourceLocation` → `Identifier` (42 files) | 0 left |
  | record accessors: `ChunkPos.x()`/`z()`, `pack()`, `unpack()`, `containing()`, `SpriteContents.FrameInfo.time()`/`index()` | 0 left |
  | `Level.isClientSide` → `isClientSide()` (21 call sites) | 0 left |
  | private fields the feed renderer swaps (`LevelRenderer` camera state, `applyFrustum`, `sectionRenderDispatcher` → getter, `Level.getRandom()`, `Inventory.getSelectedSlot()`) | 0 left, widened in the access widener where 26.1 has no getter |

- `:common:compileJava` went from 2012 errors in 94 of the 208 files to 1410 in
  74. What remains is not a rename:

  | group | what it is |
  | --- | --- |
  | `cannot find symbol` (980) | classes 26.1 removed or moved: `GuiGraphics`, `RenderType` (now `client.renderer.rendertype`), `ShaderInstance`, `ShaderStateShard`, `TexturingStateShard`, `LightTexture`, `PaintingVariant`, `Input`, `Util`, `Material` (now a sprite record), `ItemInteractionResult` |
  | `does not override` (132) | `BlockEntityRenderer<T, S>` and the rest of the render-state refactor |

- `BlockEntityRenderer` is a redraw, not a signature change. 26.1 wants
  `createRenderState()`, `extractRenderState(T, S, float, Vec3, CrumblingOverlay)`
  and `submit(S, PoseStack, SubmitNodeCollector, CameraRenderState)`; geometry is
  submitted as custom geometry or, for models, through
  `submitModel(..., SpriteId, SpriteGetter, ...)`, and `Material` no longer has
  `buffer()` at all. Its blocker is gone: `VistaRenderTypes` is rebuilt below.

### Vista 26.1 — render types rebuilt on RenderPipeline

- The four custom render types are `RenderPipeline`s now (`camera_view`,
  `mirror_material`, `noise`, `wave_gate`), built with `RenderPipeline.builder()`:
  shaders named by id, samplers with `withSampler`, uniform buffers with
  `withUniform` (`DynamicTransforms`, `Projection`, `Fog`, `Lighting`, `Globals`),
  vertex format `ENTITY` in `QUADS`, depth and blend state instead of
  `CompositeState` shards.
- The `RenderType`s themselves come from a `RenderSetup`: textures, lightmap,
  layering (`VIEW_OFFSET_Z_LAYERING` instead of `POLYGON_OFFSET_LAYERING`) and
  buffer size. `RenderType.create` is package private in 26.1, so it is widened
  in the access widener.
- 26.1 has no loose uniforms: a draw only gets the default uniform buffers, the
  textures and the buffers its setup names. The per-draw values (sprite size,
  overlay index, triads per pixel, smear, vignette, fade animation, noise,
  mirror tiles/fade/distortion) travel in the setup's texture matrix, which 26.1
  writes into `DynamicTransforms` before every draw; the shaders read it as
  `TextureMat` and build their own UVs, so the matrix costs nothing and is
  evaluated per draw, like the old `setTexturingState` callbacks. The layout is
  documented on `VistaRenderTypes` and in the shader headers.
- The four core shaders are rewritten for 26.1 (`#version 330`, `#moj_import
  <minecraft:...>` UBO includes, `sample_lightmap`, `fog_spherical_distance` /
  `apply_fog`), and their `shaders/core/*.json` definitions are deleted: a
  pipeline names its `vsh`/`fsh` directly. `shaders/post/*` and
  `shaders/program/*` are untouched and still belong to the post-chain work.
- Moonlight 26.1 has no `CoreShaderContainer` and no
  `ClientHelper.addShaderRegistration`, so the four shader containers and
  `registerShaders` are gone from `VistaModClient`.
- `VistaRenderTypes` is at zero errors (from 122). The tree is at **622 errors
  in 73 files** (from 1410 in 74), `VistaModClient` from 88 to 44. What is left
  in those two is the rest of the port, not the render types.
- Nothing has been drawn: the client has never been launched on 26.1, so the new
  GLSL has not been compiled by the game and there is no visual check.
- The render path itself still needs judgement: 26.1 draws through a framegraph
  (`LevelRenderer` targets collected in `LevelTargetBundle`, `PostChain`
  replacing the `ShaderInstance` post chain, `GpuBufferSlice` replacing the saved
  `RenderSystem` matrices). That is the largest remaining piece and it is what
  the TV, mirror and view finder feeds hang on.

### Still missing

- codecui 26.1.2-1.4.7 may not be published on a public maven; if it is missing,
  it gets the same branch treatment as Moonlight (`codecui-26.1`).
- No player-facing 26.x jar exists, so `changelog.md` has no 26.x entry yet.
