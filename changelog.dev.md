# Developer changelog

The port itself: what moved, what was rewritten, what is still missing, per
Minecraft version. Player-facing changes live in `changelog.md`.

## [Unreleased]

### Vista 26.1 — live feed filter, nested TV box, resolution and crash

- The colour filter reuses the existing lens slot and `DataComponents.DYE`; there is no new
  block-entity field, NBT key or packet. `ViewFinderBlockEntity#getFilterColor` recognises a dye
  first and falls back to `BlocksColorAPI` for the existing stained-glass panes. A sneaking dye
  click replaces the lens only when the slot is empty or already holds a filter; a brush removes
  only an actual colour filter, never a skull or a plain pane. Both paths update the container and
  send the existing block update, so the item's normal client update drives the post effect.
- `ViewFinderBlockEntityRenderer` resolves a dye to
  `textures/entity/view_finder/lenses/<dye>_stained_glass_pane.png` through the new
  `VistaModClient.VIEW_FINDER_FILTER_LENS_TEXTURES` map. `LiveFeedVideoSource` uses the same helper,
  so the view finder and any television showing it get the same existing tint post effect.
- A television screen is submitted even when its chunk section is not in the current pass, because
  `TvBlockEntityRenderer#shouldRenderOffScreen` is true on Fabric. A feed therefore showed the
  screen but not the television cube. The renderer now submits the block model through a
  `BlockModelRenderState` only when `LevelRenderer#isSectionCompiledAndVisible` is false during a
  feed, with the baked model parts cached per block state. Normal views are untouched and the
  fallback is not submitted when the section is already visible.
- A per-size multiplier on the live feed render target was tried and removed. `camera_view.fsh`
  derives its triad grid as `8 * pixel_density * pixelEffectRes` and divides the texture size back
  out of `normalizedTriadPerPixel`, so the screen always shows one texture texel per feed pixel: a
  larger target only paid for itself, about 2.9x the fill of a 1x1 refresh, and could not change the
  picture. The visible detail is the feed texture size (`live_feed.resolution_scale`);
  `pixel_density` only sets how many triad samples each texel receives.
- The live feed defaults are back to 10 max updates per second (4 minimum) and a 16.66 ms update
  budget, with the feed render distance at 8 chunks instead of 64. Each refresh is a full level
  render, so the refresh rate is what a television costs: 30 started from 10 tripled it on top of
  the larger targets above and cost more game fps than the shorter draw distance saved.
- The world-switch crash was `ProjectionMatrixBuffer` holding a GPU buffer that had already been
  closed, so the first feed in the new world died in `writeToBuffer`. `VistaLevelRenderer` now drops
  the wrapper in `onLevelRendererAllChanged`, which the existing `LevelRenderer#allChanged` mixin
  already calls on a world change and on a resource reload, so the next feed allocates a fresh one.
  It also checks the wrapped `GpuBuffer` with `isClosed()` before writing, through one
  `vista.accesswidener` field entry, so a buffer closed without that hook cannot come back either.
  No accessor mixin was needed.

- A second client crash, `Gizmos cannot be created here! No GizmoCollector has been registered`, came
  from `LevelRenderer#extractLevel` emitting the enabled debug renderers while a feed was drawing.
  The feed pass runs outside the frame graph that normally installs a collector, so it now wraps
  `extractLevel` in `Gizmos.withCollector(GizmoCollector.NOOP)` and drops those gizmos.

Checks for this pass: `:common:compileJava` and `:fabric:compileJava` pass. No client was launched,
so the filter, the nested box, the new refresh rate and the crash fix have not been seen in game.

### Rules

- `AGENTS.md` rewritten for the 26.x target: the mod is **Fabric only**, NeoForge
  support is dropped, and **Moonlight is a required dependency again** (it was
  declared forbidden in the previous rules, which no longer match the code:
  `common/` uses Moonlight's API in 87 files).
- Moonlight and, when needed, codecui live on their own branches
  (`moonlight-26.x`, `codecui-26.x`), not in a subfolder of a Vista branch. Vista
  pins them in `version.txt` and pulls them through `scripts/dependency.sh`,
  which materialises the branch at the repository root and publishes it into the
  repository-local maven `.ignore/maven`.
- `version.txt` is the single source of truth on every branch, dependency
  branches included. `gradle.properties` keeps Gradle settings only.
- `scripts/build.sh` and `scripts/dependency.sh` are the only supported entry
  points; both keep Gradle's home, the Minecraft cache and the published
  dependencies inside `.ignore/`.
- Worktrees live at the repository root and are gitignored, not under `.ignore/`:
  `wt-26.1` for this branch and `moonlight-26.1` for its dependency.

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

### Vista 26.1 — the moved gui and render classes

Three passes, each measured with a real `compileJava`:

- **Renames.** `RenderType` moved to `client.renderer.rendertype`, and its
  `lines()`, `entitySolid()`, `entityCutoutNoCull()`, `breezeEyes()`,
  `entityTranslucent*()` factories are now `RenderTypes`, its `guiOverlay()` is
  `RenderPipelines.GUI`. Also `Util` → `net.minecraft.util.Util`, `Input` →
  `world.entity.player.Input` (a record), `PaintingVariant` →
  `world.entity.decoration.painting`, `Material` →
  `client.resources.model.sprite`, `ClickType` → `ContainerInput` (a
  `world.inventory` enum). `LightTexture` is gone: brightness is
  `net.minecraft.util.Brightness`, a `(block, sky)` record with `pack()` and
  `FULL_BRIGHT`. `ItemInteractionResult` is gone: the item paths return
  `InteractionResult` (`PASS`, `SUCCESS`, `CONSUME`). `Level.getProfiler()` and
  `Minecraft.getProfiler()` became `Profiler.get()`, `getTimer()` became
  `getDeltaTracker()`, `Camera.getPosition()` became `position()`.
- **GUI.** `GuiGraphics` is `GuiGraphicsExtractor` and draws through render
  pipelines: `blit`/`blitSprite` take one (`RenderPipelines.GUI_TEXTURED` for our
  textures and sprites), `drawString` is `text`, and the GUI state setters
  (`RenderSystem.enableBlend`, `setShaderColor`, `disableDepthTest`) no longer
  exist at all, so the HUD dropped its setup/restore pair. `Screen.render` is
  `extractRenderState`, `AbstractWidget.renderWidget` is
  `extractWidgetRenderState`, `Screen.renderBg` is gone. `LayeredDraw` is gone
  too: the view finder HUD is a Fabric
  `HudElement` registered with `HudElementRegistry.addLast`. `SpriteSourceType`
  and `SpriteSource.type()` are replaced by `SpriteSource.codec()` plus the
  private `SpriteSources.ID_MAPPER`, which the fabric side fills through
  `SpriteSourcesAccessor`.
- **Integrations.** Every call site of an integration without a 26.x build is
  gone (14 files): Iris shadow-pass and feed-canvas hooks, Sable sub-level
  projections (they become the plain world positions), Watermedia sessions (the
  FFmpeg session is the only engine), Supplementaries shaders, Furniture's
  node/wires and power tooltip, JoP canvas clearing. `CompatHandler` keeps only
  the `PlatHelper.isModLoaded` flags, because code still reads them.

| | errors | files |
| --- | --- | --- |
| before the passes | 622 | 73 |
| after the renames | 550 | 69 |
| after the GUI pass | 543 | 69 |
| after the integrations | 482 | 66 |
| after the last fixes | **453** | **65** |

What is left is one block, and it is the framegraph, not a rename:
`VistaLevelRenderer` (90), `RenderSystemState` (82), `LiveFeedTexture` (54) and
`FabulousDeferredState` (36) are 58% of the remaining errors. They save and
restore `RenderSystem` matrices, bind framebuffer textures by hand through
`GlStateManager` and read the `LevelRenderer` targets that now live in
`LevelTargetBundle`; 26.1 wants a `RenderPass` and `PostChain` for that. The rest
is the `BlockEntityRenderer` render-state rewrite, the post chains, the loot
function `codec()` registration and the config accessors that now come back
wrapped in `Optional`.

Nothing has been drawn: the client has never been launched on 26.1.

### Vista 26.1 — why the framegraph block is not a RenderPass rewrite

The four files of the second-view path (`VistaLevelRenderer`, `RenderSystemState`,
`LiveFeedTexture`, `FabulousDeferredState`) were the next block. Two of them are
gone, because 26.1 has nothing for them to save:

- `RenderSystemState` saved and restored the global `RenderSystem` state around a
  second view (projection and model-view matrices, texture matrix, shader
  textures and colour, glint alpha, fog, light directions, game time, line
  width, clear colour, current `ShaderInstance`). In 26.1 that state does not
  exist: `RenderSystem.setProjectionMatrix` takes a `GpuBufferSlice` and a
  `ProjectionType`, `getShader()`, the shader colour, fog, texture units and
  `getShaderLineWidth()` are gone, and every `RenderPass` carries its own
  pipeline and uniforms. There is no equivalent, so the class and its call sites
  in `VistaLevelRenderer` are removed.
- `FabulousDeferredState` nulled `LevelRenderer.transparencyChain`,
  `translucentTarget`, `itemEntityTarget`, `weatherTarget`, `cloudsTarget` and
  `entityTarget`. Those are no longer `LevelRenderer` fields: they are
  `ResourceHandle`s inside the private `LevelTargetBundle targets`, resolved by
  the frame graph, so a mod cannot hide them for the duration of a draw.

What is left in the block is not a `RenderPass`/`PostChain` rewrite, and this is
the finding to record: **26.1 has no public path to draw a second view of the
level into a texture.**

- `Minecraft.mainRenderTarget` is `private final` (only the getter is public), so
  the old trick of swapping the render target is not available even with an
  access widener.
- `LevelRenderer.renderLevel` now takes
  `(GraphicsResourceAllocator, DeltaTracker, boolean, CameraRenderState,
  Matrix4fc, GpuBufferSlice, Vector4f, boolean, ChunkSectionsToRender)`: the
  camera state, the fog buffer and the chunk sections are extracted by the
  private `LevelRenderState`/`SubmitNodeStorage`/`ChunkSectionsToRender` pipeline
  of the main frame, and `targets` is private too.
- The post effects moved to `post_effect/*.json` (`PostChainConfig`) consumed by
  `ShaderManager.getPostChain(id, targets)` and `PostChain.process(target,
  GraphicsResourceAllocator)`; Moonlight's `refreshComposite` no longer exists,
  so the two chained effect files (posterize + lens) have to become one
  `post_effect` chain in resources, not two chains composited in code.

So the honest state of the port: the second-view renderer needs a design of its
own (extract a second `LevelRenderState` for a second camera and draw it through
its own frame graph) and an in-game check, not a mechanical rewrite. Removing the
two state holders takes the tree from 453 errors in 65 files to **394 in 63**;
`VistaLevelRenderer` (90) and `LiveFeedTexture` (54) are still red and are the
remaining heart of this block.

Still nothing drawn: the client has never been launched on 26.1.

### Vista 26.1 — second view rebuilt on extract/render

The 26.1 renderer splits the level draw into an extract pass and a frame graph execution, and
both take the camera as a parameter:

- `LevelRenderer.update(Camera)` culls and compiles sections for any camera
  (`cullTerrain` + `compileSections`).
- `LevelRenderer.extractLevel(DeltaTracker, Camera, float)` fills the private
  `LevelRenderState` (camera state, entities, block entities, weather, sky, particles,
  clouds, `ChunkSectionsToRender`) for that camera.
- `LevelRenderer.renderLevel(GraphicsResourceAllocator, DeltaTracker, boolean,
  CameraRenderState, Matrix4fc, GpuBufferSlice, Vector4f, boolean, ChunkSectionsToRender)`
  executes it.

`VistaLevelRenderer` now drives exactly that: set up a `DummyCamera` (position, rotation, fov,
`depthFar`, its own `Projection`, cull frustum through a helper), `update`, `extractLevel`,
`CameraRenderState` from `Camera#extractRenderState`, fog from our own `FogRenderer`, projection
through a `ProjectionMatrixBuffer`, then `renderLevel` with
`GraphicsResourceAllocator.UNPOOLED`.

The one thing the API does not expose is the target: `renderLevel` imports
`Minecraft.getMainRenderTarget()` into its frame graph and clears that target. So a
`Minecraft#getMainRenderTarget` mixin answers with the feed canvas while
`VistaLevelRenderer` is drawing in it (`getFeedTarget()`), which is what used to be
`mc.mainRenderTarget = canvas`. `RenderableDynamicTexture.redraw` already redirects
`RenderSystem.outputColorTextureOverride`, so nothing else is needed.

Removed, because 26.1 made them unnecessary or impossible:

- `LevelRendererFrustumState`, `FeedSectionOcclusionGraph` and `SectionOcclusionGraphMixin`: the
  previous code saved and swapped `visibleSections`, the occlusion graph and the camera section
  bookkeeping because `renderLevel` had no camera parameter. `update(Camera)` does that now.
- the `renderLevel` mixin hacks (detached camera, `getEntity` ordinal, fake player) and the
  `setupRender` injection, which no longer exist as injection points.
- `RenderSystemState` and `FabulousDeferredState` (see the entry above).

`LiveFeedTexture` follows the new post effect model: ids are files in `assets/vista/post_effect/`
(`posterize_camera`, `<dye>_tint`), loaded with `ShaderManager.getPostChain(id,
LevelTargetBundle.MAIN_TARGETS)` and applied with `PostChain.process(target,
GraphicsResourceAllocator.UNPOOLED)`. Text and the funny overlay go through
`DynamicTextureRenderer.drawAsInGUI` (`Font#drawInBatch` on the shared buffer source, and
`submitCustomGeometry` with `RenderTypes.text(overlay)` for the full-frame overlay).
Entity hiding for feeds moved to `LevelRenderer#extractVisibleEntities` TAIL, filtering
`entityRenderStates` by `entityType` tag.

Still open in this block, on purpose rather than half written:

- the post effect resources themselves: the old `shaders/post/*.json` (`targets`/`passes`) and
  `shaders/program/*.json` (named uniform arrays, `DiffuseSampler`, `ProjMat`) are not the 26.1
  `PostChainConfig` format, where each pass names `vertex_shader`/`fragment_shader`/`inputs`/
  `output` and custom values are UBO groups. `getColoredShader` and
  `VistaDynamicResources` already point at the new ids, but the files and the `#version 330`
  shaders (sampler `In`, `SamplerInfo` UBO, fullscreen triangle with
  `DefaultVertexFormat.EMPTY`) are still to be written and checked in game.
- the chunk pinning hooks were re-pointed at `onChunkReadyToRender`/`isSectionCompiledAndVisible`,
  but nothing verified that `visibleSections` being shared by several cameras per frame still
  behaves as before.

Compiling is all that happened: `compileJava` takes the staging tree from 453 errors in 65 files
to **313 in 58**, and both files of this block compile. The client has never been launched on
26.1, so no frame of this has been seen drawing.

### Vista 26.1 — post effects on PostChainConfig

The old format is gone: `shaders/post/*.json` was `{"targets": [...], "passes": [{"name", "intarget", "outtarget"}]}`
and `shaders/program/*.json` described named uniform arrays read through `ShaderInstance`
(`DiffuseSampler`, `ProjMat`, `InSize`, `OutSize`). 26.1 reads `assets/<ns>/post_effect/<id>.json`
as a `PostChainConfig` and gives a pass no loose uniforms at all.

What a pass has now, and what Vista uses:

- `vertex_shader` / `fragment_shader`, both named resources under `shaders/`.
- `inputs`: sampler name plus `target` (or a texture), so a sampler is bound as
  `<name>Sampler` and the shader gets no `DiffuseSampler`.
- `output`: a target id; a pass that reads and writes the same target needs an internal one,
  so every chain here goes `minecraft:main` → `vista:swap` → `minecraft:main`.
- `uniforms`: one UBO per named group. `uniforms` in a group are packed std140 in order, so
  the shader declares `layout(std140) uniform GroupName { ... }` and nothing else.
- The `SamplerInfo` UBO is written by vanilla and is `vec2 OutSize` followed by one `vec2`
  per input, in input order, so each shader declares exactly its inputs.
- The pipeline draws a fullscreen triangle from `DefaultVertexFormat.EMPTY` (no attributes,
  `glDrawArrays(0, 3)`), so `shaders/post/screenquad.vsh` builds the triangle from
  `gl_VertexID` and passes `texCoord`.

Files: `shaders/post/{screenquad.vsh, posterize, color_grade, ntsc_encode, ntsc_decode,
 deconverge, scan_pincushion, phosphor, blit}.fsh`, and `post_effect/{posterize_camera, empty,
ntsc_codec, ntsc_tv}.json`. The dye tints are still generated at runtime, now in the new format,
by `VistaDynamicResources` (`post_effect/<dye>_tint.json`, one `ColorGrade` UBO). The old
`shaders/post/*.json`, `shaders/program/*.json` and the `PostShadersHelper.refreshComposite`
path are removed; `getColoredShader` returns the `post_effect` id.

This is a format conversion, not a verified render: no shader has been compiled by the game and
no chain has been seen running, because the tree still does not build.

### Vista 26.1 — first error waves down to 231

`compileJava` went 313 → **231 errors in 50 files** while doing this:

- `BlockEntity#saveAdditional(ValueOutput)` / `loadAdditional(ValueInput)` for `TVBlockEntity`,
  `ViewFinderBlockEntity`, `MirrorBlockEntity`, `WaveGateBlockEntity`; `CompoundTag#getInt` and
  friends return `Optional`, UUIDs go through `UUIDUtil.CODEC` and `ValueInput#read`.
- loot functions and conditions are codecs now: `codec()` instead of `getType()`,
  `RegHelper.registerLoot*` returns `RegSupplier<MapCodec<T>>`.
- `InteractionResultHolder` is gone (`Item#use` returns `InteractionResult`), `Direction#getNormal`
  is `step()`, `GraphicsStatus` is `GraphicsPreset` behind `options.graphicsPreset()`,
  `Level#getMinBuildHeight` is `getMinY()`, `FastColor` is `ARGB`, `Equipable` moved to
  `world.item.equipment.Equippable`, `Parrot` moved to `world.entity.animal.parrot`.
- input snapshots are immutable records (`Input.EMPTY`, getters), `KeyMapping#matches` takes a
  `KeyEvent`.

Still red, and each of these is a refactor rather than a rename: `BlockEntityRenderer<T, S>`
now renders a `BlockEntityRenderState` (4 renderers), `Screen#render` became
`extractRenderState` with `GuiGraphicsExtractor` text/blit signatures (the whole UI package),
`AbstractTexture`/`SpriteContents`/`NativeImage` changed (animated strip and GIF sprite source),
`SimpleDebugRenderer#emitGizmos` replaced the debug render callbacks, and the block classes need
`updateShape`/`onRemove`/`Equippable` moved onto data components.

### Vista 26.1 — blocks, animated textures and one renderer: 182 errors in 44 files

`compileJava` went 231 → **182 errors in 44 files**. What is now green and how it was ported:

- `ViewFinderBlock`, `TVBlock` and `WaveGateBlock`: `updateShape` takes the 26.1 argument order
  (`LevelReader`, `ScheduledTickAccess`, `RandomSource`, water ticks through `ticks.scheduleTick`),
  `neighborChanged` receives a redstone `Orientation` instead of the neighbour position (the TV
  re-checks its speaker rather than the changed side), `onRemove` became the protected
  `affectNeighborsAfterRemoval(BlockState, ServerLevel, BlockPos, boolean)` with
  `Containers.dropContents(level, pos, Container)` instead of the deleted
  `dropContentsOnDestroy`, `propagatesSkylightDown`/`getOcclusionShape` dropped their extra
  arguments, `getAnalogOutputSignal` gained the `Direction`, `RenderShape.ENTITYBLOCK_ANIMATED`
  is gone (the block is `INVISIBLE` and the renderer draws it) and
  `InteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION` is `TRY_WITH_EMPTY_HAND`.
- `TVBlock` no longer implements `Equippable`: in 26.1 that is a data component record, not a block
  interface. The television is a plain block item; no `DataComponents.EQUIPPABLE` is registered, so
  it is not a head-slot item.
- `WaveGateBlockEntityRenderer` is the first renderer on the new pipeline: it keeps a
  `BlockEntityRenderState` subclass filled by `extractRenderState` and submits a custom quad with
  `SubmitNodeCollector#submitCustomGeometry` and `VistaRenderTypes.WAVE_PARTICLE`. This is the
  pattern the other three renderers still need.
- `AnimatedStripTexture` extends `ReloadableTexture` and returns `TextureContents` from
  `loadContents`; GIF decoding produces a `GifFrames` record (atlas image, frame size, per frame
  ticks) that both the texture and `GifPathSpriteSource` consume, and `AnimationStripData` stores
  plain `int` frame times because `SpriteContents` no longer exposes its image or `FrameInfo`.
  The debug dump to `temp_image_dump.png` in the working directory was removed.
- `NativeImage#setPixelRGBA` is `setPixelABGR`, `RenderSystem.maxSupportedTextureSize()` is
  `RenderSystem.getDevice().getMaxTextureSize()`, and `AnimationMetadataSection` takes `Optional`
  frame lists and sizes.

Still red, none of it a rename: the remaining three block entity renderers (`TvBlockEntityRenderer`,
`ViewFinderBlockEntityRenderer`, `MirrorBlockEntityRenderer`) plus `TvItemRenderer` need the
`extractRenderState`/`submit` split and a `RenderType` instead of the `MultiBufferSource` their
video sources hand out; the whole `client/ui` package needs `Screen#extractRenderState` and
`GuiGraphicsExtractor`; the debug renderers need `SimpleDebugRenderer#emitGizmos`; `VistaMod`
registrations need `RegHelper`'s `Function<Item.Properties, Item>` factories. Nothing here was
launched: the client has still never been started on 26.1.

### Vista 26.1 — the renderer and GUI block: 182 errors to a green build

`:common:compileJava` and `:fabric:compileJava` are at **zero errors** and
`./gradlew build` produces `fabric/build/libs/vista-6.0.0-fabric.jar` (239
classes). The root `vista-6.0.0.jar` is the empty aggregator jar, the mod jar is
the fabric one. The client has **not** been launched on 26.1.

What the renderers became, and why it is not a rename:

- The video sources no longer hand out a `VertexConsumer` (26.1 gives the
  geometry callback a `VertexConsumer` that only lives for the submit). They
  return a new `VideoFrame`: the `RenderType` to draw with plus a
  `UnaryOperator<VertexConsumer>` that rewrites the UVs of a strip of the
  animated texture. `TvBlockEntityRenderer` owns the quad and draws it inside
  `SubmitNodeCollector#submitCustomGeometry`, so `TvItemRenderer` reuses the same
  static `addQuad` on its own `PoseStack`. `TvScreenVertexConsumers` exposes
  `get*Frame(...)`/`createFrame(...)` and returns `null` where it used to return
  `EMPTY_VC`.
- `TvBlockEntityRenderer`, `ViewFinderBlockEntityRenderer` and
  `MirrorBlockEntityRenderer` are `BlockEntityRenderer<T, State>` with
  `createRenderState`/`extractRenderState`/`submit`; the camera-relative math
  moved into the state, `state.blockPos`/`lightCoords` come from
  `BlockEntityRenderState#extractBase`, and `Direction#step()` now returns a
  `Vector3f`, so the mirror normal is rebuilt from its components.
- `TvItemRenderer` is a `SpecialModelRenderer<Void>`-shaped cookieless renderer
  (Moonlight 26.1 has no `ItemStackRenderer` and no `ItemRendererEvent`), the
  codec is `MapCodec.unit(new Unbaked())`, and it is registered through
  `ClientHelper.addSpecialModelRegistration` as `vista:television_screen`.
  `ItemRendererMixin` and `DebugRendererMixin` are deleted along with their
  entries in `vista-common.mixins.json`: both target classes lost the method they
  injected into (`ItemRenderer` is not an entity renderer any more and
  `DebugRenderer#render` is gone).
- The debug renderers moved to the gizmo API: `ScreenDebugText` uses
  `Gizmos.billboardText` with `TextGizmo.Style.whiteAndCentered()`, the boxes use
  `Gizmos.cuboid` with `GizmoStyle.stroke(ARGB.color(...))`.
- The whole `client/ui` package is on `extractRenderState` and
  `GuiGraphicsExtractor`: `Screen#extractBackground`/`extractContents`,
  `AbstractWidget#extractWidgetRenderState`, `AbstractButton#extractContents`,
  `Matrix3x2fStack` from `pose()`, the five-`int` `fill`, `centeredText`,
  `nextStratum` for tooltips, `ClickEvent.OpenUrl` as a record,
  `MouseButtonEvent`/`KeyEvent#isConfirmation`, `MultiLineLabel#visitLines` with
  an `ActiveTextCollector`. `TvShowcaseWidget` is drawn flat, because 26.1 GUI
  has no 3D pose any more: it fills the TV body and blits the current frame of
  the animated strip.
- `VistaMod` uses `RegHelper`'s `Function<Item.Properties, T>` factories;
  `VistaModClient` lost `ItemProperties`, `Material` and the item colour/render
  registrations and gained the special model registration, and the view finder
  HUD is registered by method reference (`ViewFinderHud` is no longer a
  `HudElement`, `common` does not depend on the Fabric API).
- Fabric 26.1 API moves in the fabric module: `ClientWorldEvents` is
  `ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE`, `WorldRenderEvents` is
  `LevelRenderEvents` (`BEFORE_BLOCK_OUTLINE` now takes a
  `BlockOutlineRenderState`), `Player`'s constructor is `(Level, GameProfile)`.

Same wave, the non-renderer errors: `ValueInput` reads numbers through
`getFloatOr`/`read`, `ItemStack.OPTIONAL_LIST_STREAM_CODEC`,
`ResourceKey#identifier()`, `RegistryAccess#lookupOrThrow`,
`LootContext#getParameter`, `appendHoverText` with `TooltipDisplay` and a
`Consumer<Component>`, `FontDescription.Resource`, `TypedEntityData#copyTagWithoutId`,
`NativeImage#setPixelABGR`, `Minecraft#getMapRenderer`,
`MultiPlayerGameMode#handleContainerInput`, `Input` being an immutable record
(the view finder replaces `player.input.keyPresses` instead of mutating it),
`resource.metadata()` throwing `IOException`, `PinnedSections` on
`new RenderSection(int, long)`/`reset()`, `ViewAreaMixin` on
`getSectionMesh()#hasRenderableLayers()`, `AnvilMenuMixin`'s constructor taking an
`ItemCombinerMenuSlotDefinition`, and `MirrorBlock#onRemove` becoming
`affectNeighborsAfterRemoval`.

### Vista 26.1 — item models

26.1 resolves item models from `assets/<ns>/items/<id>.json`, one small json per
item that names the model tree, and the old `models/item/*.json` `overrides`
block is not read any more. Every Vista item now has its file:

- `items/cassette`, `hollow_cassette`, `picture_tape`, `music_disc_sojourn`,
  `crystalline`, `viewfinder`, `mirror` and `wave_gate` are the plain form,
  `{"type": "minecraft:model", "model": "vista:item/<id>"}`.
- `items/television` is `{"type": "minecraft:special", "base":
  "vista:item/television", "model": {"type": "vista:television_screen"}}`, so
  the special model registered by `VistaModClient` is finally referenced from
  data. `models/item/television.json` was `parent: builtin/entity`, a parent that
  does not exist in 26.1; it is now a display-only base model (the display
  transforms the old entity renderer relied on, plus a `head` entry) because the
  special renderer draws the screen itself.
- `items/wave_gate` is a `minecraft:range_dispatch` on a new `vista:creative`
  property, `WaveGateCreativeProperty`, registered as a
  `RangeSelectItemModelProperty` through
  `ClientHelper.addItemModelPropertyRegistration` / `registerRangeSelect`. It
  reports `CommonConfigs.isWaveGateCraftable()`: the block defaults its
  `creative` blockstate on exactly that condition, so the item now shows the
  texture of the gate it actually places. The `overrides` predicate this
  replaces was never registered, not even on 1.21.11, where the item always
  rendered the creative model; `models/item/wave_gate.json` lost that dead
  block and is just the creative parent again.

The television is a plain block item. `TV_ITEM` keeps the default
`Item.Properties` and no `DataComponents.EQUIPPABLE` component, so it cannot be
worn on the head and the player's head is never replaced by the television
model. The item model still draws the television block in the inventory and in
the hand. An earlier pass added the head-slot component; that was wrong and is
gone.

Checks run: `./gradlew build` is green, the 9 item json files are in
`vista-common.jar`, and all 20 model/item json files parse.

### First launch on 26.1

`./gradlew runClient` now boots, loads resources and joins a fresh world.
Getting that far needed fixes only a launch could expose:

- `fabric.mod.json` depended on a mod id `fabric`, which does not exist, and
  listed `jei_mod_plugin` / `modmenu` entrypoints whose classes went away with
  the integrations. It depends on `fabric-api` now, with the pin expanded from
  `version.txt`, and the dead entrypoints are gone.
- `CompatHandler` had two `@PlatformImpl` methods whose generated
  `CompatHandlerImpl` no longer exists. Both were empty, so both are gone.
- Mixins retargeted for 26.1: `Camera#setup` became `Camera#update`,
  `KeyboardHandler#keyPress(long, int, KeyEvent)` now carries the press itself,
  the HUD hiding hangs off `Gui#extractHotbarAndDecorations`, feed post effects
  off `GameRenderer#checkEntityPostEffect`, `setPersistentAngerTarget` takes an
  `EntityReference`, and the enderman goal moved to `EnderMan#registerGoals`
  because `Mob`'s constructor no longer calls it. `MobMixin`, the already empty
  `ModelManagerMixin`, `GameRendererAccessor` (`bobView`/`bobHurt` are gone) and
  the `runTick` mixin were deleted; the end of the frame is
  `LevelRenderEvents.END_MAIN`.
- `TextureManager#register` no longer loads anything, so custom textures had no
  GPU view and drawing them threw `Texture view does not exist`. The cassette
  strips use `registerAndLoad`, and the view finder body and lens textures are
  registered explicitly.
- **The one that put the TV screen and the view finder model in the wrong place
  at the wrong size**: `submitCustomGeometry` copies `poseStack.last()` when the
  geometry is submitted and runs the lambda at draw time. Every lambda drew with
  the outer `PoseStack`, which is empty by then. All of them use the
  `PoseStack.Pose` they are handed now, and the view finder renders through
  `submitModelPart`.

Fixed in the second pass:

- `vista:entity/view_finder/viewfinder` was never a texture id. 26.1 wants the
  resource id of the **file**, `vista:textures/entity/view_finder/viewfinder.png`,
  because `TextureContents.load` resolves it through `getResourceOrThrow`.
  `VIEW_FINDER_TEXTURE` and the lens textures carry the file id now and are
  registered with `registerAndLoad`; the missing-resource warning is gone from
  the reload.
- The recipes are plain strings again. 26.1's own data writes `"minecraft:glass"`
  and `"#minecraft:planks"`; `fabric:type` exists only for **custom** ingredient
  types, since `Ingredient.CODEC` is a `HolderSet` codec. The six `vista:*`
  recipes were converted, their dead `neoforge:conditions` dropped, and the log
  now says `Loaded 1520 recipes` without a single
  `Couldn't parse data file 'vista:`.
- The CRT and mirror render setups asked for `useLightmap()` but not
  `useOverlay()`, while their pipeline declares `DefaultVertexFormat.ENTITY` and
  the quads write an overlay byte. Vanilla's entity types always pair the two.
- The CRT fragment shader sampled the strip sheet with the opposite V origin to
  the UV space the renderer builds, so the frame origin inferred from the UV
  (`floor(texCoord0 / SpriteDimensions)`) landed on a neighbouring strip row: the
  screen came out upside down and flickered as the frame moved. The flip happens
  once, at the sample (`sampleUV`), and every UV calculation stays top down.

Fixed in the third pass, after a play test:

- The television screen was upside down because of the UV convention, not of the
  shader: 26.1 samples V from the bottom up and its model loader flips sprite
  UVs to match, so a quad built by hand has to flip them itself.
  `TvBlockEntityRenderer#vert` and `MirrorBlockEntityRenderer#vert` do,
  `AnimationStripData#getVForFrame` flips inside the frame (its value replaces
  the one the quad wrote, so the two never add up), and the wave gate flips the
  atlas UVs it writes by hand. The reverse flip tried in `camera_view.fsh` is
  gone; only its `useOverlay()` stays. **Correction:** every flip listed in this
  bullet was wrong and is gone in the fourth pass below.

Fixed in the fourth pass, after a second play test:

- The picture was still upside down, and the television's CRT path drew the wrong
  frame row instead of the screen effects. The third pass added a V flip in three
  places to compensate for a sampler that does not flip. Where two of them met
  (a strip frame goes through `TvBlockEntityRenderer#vert` and then
  `AnimationStripData#getVForFrame`) they cancelled out and the row landed in the
  wrong band, which is what made the screen look like a plain, wrong texture; and
  `camera_view.fsh` rebuilds the frame origin and the frame local pixel position
  from the vertex UV, so a flip there also moves the strip row. All the flips are
  gone: the hand built quads write the texture's own convention, exactly like the
  1.21.11 implementation they came from.
- The player was never drawn inside a view finder or a mirror. 26.1's
  `LevelRenderer#extractVisibleEntities` keeps the local player only when it is
  `camera.entity()`, and a feed camera is parked on a `Display.BlockDisplay`, so
  the player was dropped before it was ever extracted.
  `LevelRendererMixin#vista$showLocalPlayerInFeed` answers that one comparison
  (the fourth `Camera#entity()` call in the method) with the player while a feed
  renders; the other reads keep the dummy, so the camera identity and sleeping
  checks are untouched.
- The view finder killed the client with `Buffer already closed` in
  `PostPass#addToFrame`, reached from `LiveFeedTexture#applyPostChain`. 26.1's
  `ShaderManager` owns the post chains it hands out: keeping them per texture and
  closing them on every reload left a closed chain, with closed buffers, in its
  compilation cache, and the next `process` mapped them. They are resolved from
  the current shader manager on each use now and never closed here.
- The television item showed a screen and no television: `vista:item/television`
  had display transforms and no geometry at all, so the special model's screen
  quad floated on its own. Its parent is `vista:block/television` now.
- Shaders checked for the same convention: `static_noise` samples no texture, so
  there is nothing to flip there, and `mirror_material` and `wave_gate` go
  through the quads above.

Fixed in the fifth pass, after a third play test:

- The live feed was upside down while a cassette, a picture and a web image were
  upright. 26.1 keeps sprite sheet UVs top down (`TextureAtlasSprite#getV` still
  returns `v0 + v * (v1 - v0)`), but a render target is still sampled bottom up.
  A feed therefore needs the V flip and a sprite sheet must not have it: the
  flip moved out of the shared quad into
  `TvScreenVertexConsumers#getRenderTargetFrame`, which wraps the vertex consumer
  the way `AnimatedStripVertexConsumer` wraps it, so the strip row math in
  `camera_view.fsh` (which rebuilds the frame origin from the vertex UV) is
  untouched.
- The television flashed black between updates. A dynamic texture clears its
  target and then calls the drawing function, and the drawing function was the
  one consulting the update scheduler: on a skipped update the target stayed
  cleared until the next one, so at ten updates per second the screen showed the
  feed for a frame and black for the rest. `LiveFeedTexture#tick` asks the
  scheduler first and only then clears and draws, so a skipped update keeps the
  last picture. The scheduler still times the real draw, so the budget throttling
  keeps working, and a paused game no longer clears the feed either.
- The screen quad sat on the exact plane of the block model's front face (the
  television model is a full cube), and 26.1 submits block entity geometry
  separately from block models, so the layering transform alone was not settling
  the depth. The screen has the same small forward offset with and without the
  CRT pipeline now, instead of only without.
- A feed bound to a view finder in another dimension rendered `Minecraft#level`
  at that finder's coordinates, which is literally a mirror of what the viewer
  already sees. The client only ever holds one level, so such a feed reports
  itself disconnected now instead of drawing the wrong world. Cross-dimension
  feeds would need a second client side level and the server streaming chunks for
  it; that is not implemented and was never implemented in 1.21.11 either.
- The extra chunk zone was four chunks, and that zone is the whole of what a
  remote finder can see: `ViewArea` is a square around the player, and the pinned
  sections are the only sections that exist outside it. Twelve is the default
  now, close to a normal view distance, so a feed stops looking truncated.

Fixed in the sixth pass, after the in-game bug report:

- The television item was a bare screen: 26.1's `minecraft:special` uses its
  `base` model only for the display properties and draws no geometry. The item
  definition is a `minecraft:composite` now, the cube from
  `vista:item/television` plus the special screen. The item renderer centres the
  cube by `-0.5`; the screen quad stays in block space at `(0.5, 0.5, -0.005)`,
  on the cube's north face.
- The television, wave gate, view finder and mirror items showed raw translation
  keys (`item.vista.television`). 26.1's `BlockItem` no longer overrides
  `getDescriptionId`, so the items need their own `item.vista.*` entries; they
  have them.
- The sky and the fog were black in every feed. The dummy feed camera never runs
  `Camera#tick`, so its `EnvironmentAttributeProbe` stayed empty and the fog and
  sky extraction used the default colour. `VistaLevelRenderer#setupCamera` ticks
  the probe at the camera position before the level is extracted.
- A view finder that was not the last one submitted kept the last pose: 26.1
  defers `submitModelPart` and stores the `ModelPart` by reference, so every
  render state shared the renderer's single model. The model is baked once per
  block entity and looked up from a weak cache in `extractRenderState`; each
  finder keeps its own head and legs rotation, so adding another finder no
  longer resets the ones already placed.
- The view finder body and lens were submitted from the same `ModelPart`; a
  deferred submit keeps the parts by reference, so the body disappeared as soon
  as the lens overlay was made visible. Each block entity bakes a second model
  for the lens overlay.
- The television item had been registered as a HEAD equippable, so wearing it
  replaced the player's head with the television. It is a plain block item again;
  the composite model from the previous pass still draws the television in the
  inventory and in the hand.
- Sneak-to-eject did nothing with an empty hand. 26.1 sends an empty-hand click
  through `useWithoutItem`, which `TVBlock` did not override, so the click never
  reached `TVBlockEntity`; it delegates to `interactWithPlayerItem` with an empty
  stack now. The eject branch is gated by the same predicate as the pause branch
  (`!pauseClick`), so a click only ejects on the side of the `sneak_to_eject`
  mapping that asks for it. Before, a television with no redstone power skipped
  the pause branch and ejected on any click, sneak included. The
  `sneak_to_eject` option and its lang keys stay.
- Long cassette strips (the 96x20448 and 96x16128 PNGs) repeated a few rows and
  flickered. `AnimatedStripTexture` built the strip data from the original image,
  then reshaped it into a tiled atlas when a dimension was over half the maximum
  texture size, leaving the old single-column layout in the UV math. The strip
  data is rebuilt with the atlas dimensions after the reshape, so every frame
  samples its own tile; the GIF path already did this.

The cross-dimension feed is not part of this pass: the client still holds one
`ClientLevel`, so a feed cannot render another dimension without a second level
and server chunk streaming. That limitation is unchanged from the fifth pass and
from 1.21.11.

Checks: `./gradlew build` is green. The sixth-pass fixes have not been seen in a
running client; the bugs were reported from a play test, not verified fixed.

### Vista 26.1 — the branch, the first session in a world, and the feed crash

- The tree is on branch `26.1` now (a worktree in `wt-26.1` at the repository
root), copied from the staging tree. `./gradlew build` is green with Moonlight and codecui from
`.ignore/maven`, and the jar is `vista-6.0.0+26.1.2.jar`, named as AGENTS.md
section 3 asks. The fabric project sets `archivesName` to `vista` so the version
and loader do not end up twice in the file name.
- `fabric.mod.json` keeps `"minecraft": "=26.1.2"`: the convention plugin expands
`minecraft_version_range` as `[26.1.2,)`, and Fabric Loader refuses it against
26.1.2 itself ("requires [26.1.2,)" but only 26.1.2 is present). `minecraft_dep`
stays in `version.txt` as the declared range, but the JSON cannot use that
placeholder until the plugin produces a range the loader accepts.
- A world was entered on 3 December (creative, a viewfinder connected, about two
minutes). That is the first real session on 26.1, and it ended in
`ConcurrentModificationException` in `TextureManager#tick`.
- `TextureManager` ticks its textures while it iterates them, and
`LiveFeedTexture` drew its feed inside that loop. Drawing the level for the feed
registers dynamic textures for what the feed finds (a mirror, another feed, a
cassette strip), and `TextureManager#register` mutated the map being iterated.
`PerspectiveTexture` now only records itself, and `TextureManagerMixin` draws
every perspective texture at the end of the tick, once the map is stable; mirrors
take the same path.
- Nothing has been drawn with this fix: it compiles and the jar is built, but no
session has been played after it.

Still open:

- Most of what a player sees is still unverified on 26.1: the item models, the
special model of the television, the worn television, the TV screen, the view
finder and the mirror had one short session and no recorded visual check. The
custom shaders compile lazily, when the geometry first renders, so not even their
compilation is confirmed.
- The post effects are converted but no chain has been compiled or run by the
game.

### Still missing

- codecui 26.1.2-1.4.7 resolves from a public maven (the crash report of the
  first session lists it), so no `codecui-26.1` branch is needed.
- No 26.x jar has been published: the branch is local and the release workflow
  still expects a single-module branch with its jar in the root `build/libs`,
  and does not build Moonlight first.

## 26.2 (port)

- `common/build.gradle.kts` pinned `neoformVersion = "26.1.2-1"`, which made the tree
  compile against vanilla 26.1.2 no matter what `version.txt` said; it is now `26.2-1`.
- `vista.accesswidener`: dropped the entries for members that no longer exist, so the AT
  validation stops failing; no source code read them any more.
  The searched signatures were `Minecraft.mainRenderTarget Lcom/mojang/blaze3d/pipeline/RenderTarget;`,
  `LevelRenderer.applyFrustum (Lnet/minecraft/client/renderer/culling/Frustum;)V`,
  `LevelRenderer.prevCamX D`, `prevCamY`, `prevCamZ`, `prevCamRotX`, `prevCamRotY`,
  `lastViewDistance I`, `lastCameraSectionX`, `lastCameraSectionY`, `lastCameraSectionZ`.
  `LevelRenderer.sectionOcclusionGraph()` and `visibleSections()` are public getters now,
  so the mixin call sites use them instead of the removed `getSectionOcclusionGraph()`
  and `getVisibleSections()`.
- Still missing, read from the 26.2 jar: `LevelRenderer.update(Camera)`,
  `LevelRenderer.extractLevel(DeltaTracker, Camera, float)`,
  `LevelRenderer.renderLevel(GraphicsResourceAllocator, DeltaTracker, boolean, CameraRenderState, Matrix4f, GpuBufferSlice, Vector4f, boolean, ChunkSectionsToRender)`
  and `LevelRenderState.chunkSectionsToRender` have no counterpart; 26.2 exposes only
  `render(GraphicsResourceAllocator, DeltaTracker, boolean, CameraRenderState, Matrix4fc, GpuBufferSlice, Vector4f, boolean)`.
  The live feed renderer has to be rebuilt on that single entry point.
- Other signatures that moved and are not fixed yet: `EntityType.BLOCK_DISPLAY` (now
  `EntityTypes.BLOCK_DISPLAY`), `BlockPos.getCenter()` (now `Vec3.atCenterOf`),
  `Minecraft.renderBuffers()` (now `GameRenderer.renderBuffers()`),
  `GpuDevice.isZZeroToOne()` (now `getDeviceInfo().isZZeroToOne()`),
  `GpuDevice.getMaxTextureSize()`, `Minecraft.setScreen` (`setScreenAndShow`),
  `Minecraft.screen` (`gui.screen()`), `Options.hideGui`, `Gui.setOverlayMessage`,
  `DecoratedPotPatterns.getPatternFromItem`, `VertexFormat.Mode`,
  `RenderPipeline.Builder.withSampler`, `RenderSetupBuilder.bufferSize`,
  `SectionRenderDispatcher.RenderSection.setDirty`, `LevelRenderer.allChanged`
  (`resetLevelRenderData`).

### Renderer and API changes

- The feed renderer (`VistaLevelRenderer.doRender`) is rebuilt on the only entry point 26.2
  offers, `LevelRenderer.render(GraphicsResourceAllocator, DeltaTracker, boolean,
  CameraRenderState, Matrix4fc, GpuBufferSlice, Vector4f, boolean)`. The removed
  `LevelRenderer.update(Camera)`, `LevelRenderer.extractLevel(DeltaTracker, Camera, float)`
  and `LevelRenderer.renderLevel(..., ChunkSectionsToRender)` no longer have a counterpart,
  and `LevelRenderState.chunkSectionsToRender` is gone, so the pass builds its own
  `CameraRenderState` from the feed camera and lets the level renderer prepare the chunks.
- `RenderPipeline.Builder.withUniform(String, UniformType)` is gone: uniforms are declared on a
  `BindGroupLayout` (`BindGroupLayout.builder().withUniform(...).build()`) through
  `withBindGroupLayout`. `withSampler(String)` is gone too, so the explicit sampler list of
  each Vista pipeline is dropped; samplers come from the shader reflection.
- `withVertexFormat(VertexFormat, VertexFormat.Mode)` became
  `withVertexBinding(int, VertexFormat)` plus `withPrimitiveTopology(PrimitiveTopology)`; the
  quads pipelines use `PrimitiveTopology.QUADS`. `RenderSetup.RenderSetupBuilder.bufferSize(int)`
  no longer exists and the `TRANSIENT_BUFFER_SIZE` hint is dropped.
- `RenderType.create(String, RenderSetup)` is package private in 26.2 and `RenderSetup` moved to
  `net.minecraft.client.renderer.rendertype`; Vista keeps creating its own render types through
  an access-widener entry (`accessible method .../rendertype/RenderType create (Ljava/lang/String;Lnet/minecraft/client/renderer/rendertype/RenderSetup;)Lnet/minecraft/client/renderer/rendertype/RenderType;`).
- `Font.drawInBatch(...)` no longer exists: the feed caption is submitted with
  `SubmitNodeCollector.submitText(PoseStack, float, float, FormattedCharSequence, boolean,
  Font.DisplayMode, int, int, int, int)`.

### Still missing / degraded

- `Options.hideGui` is gone, so the viewfinder HUD is no longer suppressed by F1. The searched
  signature was `net.minecraft.client.Options.hideGui Z`; no replacement exists on
  `Minecraft`, `Gui` or `Options` in 26.2.
- `Gui.setOverlayMessage(Component, boolean)` is gone, so the viewfinder control hint is not
  shown in the action bar any more; the narrator announcement of the same component is kept.
- `SectionRenderDispatcher.RenderSection.setDirty(boolean)` is gone: pinned sections are
  invalidated with `reset()`, so a pinned section is dropped and rebuilt instead of being
  marked for an async rebuild.
- `DecoratedPotPatterns.getPatternFromItem(Item)` and the class itself are gone: pottery
  patterns are derived from the sherd registry id (the item path without `_pottery_sherd`) and
  the texture is `textures/entity/decorated_pot/<name>_pottery.png`.
- `Minecraft.mainRenderTarget`, `LevelRenderer.applyFrustum(Frustum)`, `prevCamX/Y/Z`,
  `prevCamRotX/Y`, `lastViewDistance` and `lastCameraSectionX/Y/Z` are gone: those access-widener
  entries were dropped and `sectionOcclusionGraph()`/`visibleSections()` are public getters now.
- `LevelRenderer.allChanged()` is `resetLevelRenderData()` in 26.2.
- Not verified in game: the client was never started for this port, the verification is the
  offline build plus the jars.
