# Developer changelog

Technical history for the Fabric-only port. Player-facing notes live in `changelog.md`.
One entry per release or per porting milestone, newest first.

## [Unreleased] - port to 1.21.11, Fabric only

### Removed

- The Architectury-style three-module build (`common`, `fabric`, `neoforge`), the
  `com.possible-triangle.*` Gradle plugins and the `candlelight` plugin. One Loom project now lives
  in `src/main/java`, `src/main/resources`.
- Moonlight throughout: 88 files imported it. The replacement layer is:

  | Old | New |
  | --- | --- |
  | `RegHelper` | `vista.platform.Registrar` (vanilla registries, Fabric API `ItemGroupEvents`, `LootTableEvents`) |
  | `PlatHelper` | `vista.platform.VistaPlatform` (Fabric Loader env, server lifecycle) |
  | `ConfigBuilder` / `ModConfigHolder` | `vista.platform.config.VistaConfig` (hand-written JSON, `Supplier`-shaped settings) |
  | `NetworkHelper` / `Message` | `vista.network.VistaNetwork` + `vista.network.Message` over `CustomPacketPayload` |
  | `Vec2i`, `Rect2D`, `Direction2D`, `EntityAngles`, `MthUtils`, `ColorUtils`, `RGBColor`, `HSVColor` | `vista.util.*` |
  | `TileOrEntityTarget`, `EventCalled`, `OptionalMixin`, `SimpleMixinPlugin` | `vista.util.TileOrEntityTarget`, `vista.util.EventCalled`, `vista.mixins.OptionalMixin`, `vista.mixins.VistaMixinPlugin` |
  | `FileDownloadUtils`, `ArchiveUtils`, `OsType`, `Utils` | `vista.util.*` (zip and tar.gz only; tar.xz is refused instead of adding a dependency) |

- MixinSquared from the build (it was never used in code). MixinExtras stays, it ships with the loader.
- `modmenu`, `watermedia` and `sable-companion` integrations, and the JEI plugin entrypoint.

### Added

- `version.txt` as the single source of truth for the mod version **and** every dependency pin, read by
  `build.gradle`; the artifact is `vista-<mod_version>+<minecraft_version>.jar`.
- `.github/workflows/build.yml`: builds the target a branch pins.
- `.github/workflows/release.yml`: builds every `1.21.*` / `26.*` branch with `fail-fast: false` and
  commits the jars into `releases/<mod version>/` on the `releases` branch.
- `AGENTS.md`, `changelog.md`, `changelog.dev.md`.

### Known gaps

- Registries that the old library created at runtime are not reimplemented yet: the `cassette_tape`
  datapack registry and the `broadcast_location` runtime registry need their own bootstrap hook
  (a `RegistryDataLoader` / `BuiltInRegistries` mixin). Until then the tape registry does not exist.
- Block entity attachments (`ServerExtraChunkViewData` per player, the enderman "angered from TV"
  flag) and the `BroadcastManager` world saved data still need their Fabric API equivalents wired.
- Every optional integration is **disabled, not ported**: `integration/` now holds only a
  `CompatHandler` whose flags are all false plus no-op stubs (`IrisCompat`, `SableCompat*`,
  `SuppCompat`, `RefurbishedFurnitureCompat*`, `SupernaturalCompat`, `VampirismCompat`,
  `CanvasTapeTextures`). Their mixins under `mixins/compat/` were deleted and the mixin config pruned.
  This is what "Fabric API at most" costs: no Exposure photos, no CC peripherals, no WaterMedia
  playback, no Iris/Sable/Create handling.
- `PostShadersHelper`, `DynamicTextureRenderer`, `ItemDisplayTile`, `IOptionalEntityBlock`,
  `IOneUserInteractable`, `ConfigScreenExtensions`, `TextureImage`/`TextureCollager`, `DummyCamera`,
  `TMethod`/`TField`/`RollingBuffer`/`OrientationRig`/`WeakHashSet` and `ClientHelper` have no
  replacement yet; they are render-framework sized pieces, not shims.
- The two config files are rewritten on `VistaConfig` (dotted JSON keys, `Supplier`-shaped settings,
  ranges enforced on read and write). The in-game settings screen is gone with `ConfigScreenExtensions`.
- 1.21.11 renamed or moved a set of classes the whole tree used. These are mechanical and already
  applied (single `sed` pass, no behaviour change), but they are also the reason no old branch can be
  cherry-picked onto this one:

  | before | 1.21.11 |
  | --- | --- |
  | `net.minecraft.resources.ResourceLocation` | `net.minecraft.resources.Identifier` |
  | `net.minecraft.Util` | `net.minecraft.util.Util` |
  | `net.minecraft.client.renderer.RenderType` | `net.minecraft.client.renderer.rendertype.RenderType` |
  | `net.minecraft.client.player.Input` | `net.minecraft.world.entity.player.Input` |

  `RenderTypes` (the vanilla factory) moved with it, `ItemInteractionResult` no longer exists, and
  `SpriteSourceType` moved out of the sprite-source package.
- The tree does not compile yet: 651 errors across 77 files with the compiler cap raised to 3000
  (`-Xmaxerrs 400` used to hide half of them, and hid that the tree is bigger than it looked).
  A pass over the small files closed about twenty of them and left the rest with a documented
  replacement instead of a rename; `PORTING-1.21.11.md` is the ledger. The remaining errors are
  concentrated in the GPU layer (`ShaderInstance` gone, `GlStateManager` gone, `ShaderStateShard`,
  post-chain targets, `bindWrite`, `getTextureLocation`), i.e. exactly the files below. What is left
  needs judgement, not search and replace:
  - `ShaderInstance` and `ShaderStateShard` are gone; 1.21.11 talks about `com.mojang.blaze3d.pipeline.RenderPipeline`
    (a `RenderType` is now built from one). Every custom render type in `VistaRenderTypes`,
    `TvScreenVertexConsumers` and `FabulousDeferredState` has to be re-expressed this way.
  - `GlStateManager` is no longer the way to touch GL state; the calls that used it have to move to the
    pipeline or the render pass.
  - the post-processing chain (`PostShadersHelper`, `ShaderInstance`-based) became render targets plus
    pipelines, which is the single largest remaining piece.
- Three player-visible things were cut in that pass instead of half-ported, because the API behind
  them is gone: the TV item's hand/head renderer (`BuiltinItemRendererRegistry`), the wave gate item's
  creative model switch (`ItemProperties`) and the config-screen TV preview (`TvShowcaseWidget`,
  deleted with Moonlight's config UI). The same pass found that no `assets/vista/items/` entry exists,
  so no item of the mod has a model definition under 1.21.11's item model format yet.
- The access widener now carries only entries that were checked against 1.21.11: the
  `GameRenderer` camera/post-effect/distance fields and the `LevelRenderer` frustum fields the feed
  renderer swaps to draw a second view. Both classpaths resolve from Loom; an entry that resolves to
  nothing is still the fastest way to lose the whole Minecraft classpath, so entries are added one
  at a time.

### 1.21.11 render engine: what actually changed

Measured against the mapped jar with `javap`, not guessed:

| Before | 1.21.11 |
| --- | --- |
| `RenderType.create(name, format, mode, size, …, CompositeState)` | `RenderType` is built from a `RenderSetup` (pipeline, texture bindings, layering, output target, outline) and a `RenderPipeline` built with `RenderPipeline.builder()` |
| `ShaderInstance`, `ShaderStateShard` | gone; a pipeline names `assets/<ns>/shaders/core/*.json` through `withVertexShader` / `withFragmentShader` and declares samplers and uniforms |
| `GlStateManager` for blend/depth/cull | the pipeline (`withBlend`, `withDepthTestFunction`, `withCull`, `withColorWrite`, `withDepthWrite`) |
| `RenderSystem.setShaderTexture`, `setShader` | texture bindings in the `RenderSetup`; samplers are declared on the pipeline |
| `RenderSystem` shader uniforms, fog and light arrays | `GpuBufferSlice` uniform buffers (`setShaderFog`, `setShaderLights`, `setProjectionMatrix`) |
| `LevelRenderer.translucentTarget`, `weatherTarget`, `itemEntityTarget`, … | one `LevelTargetBundle` of `ResourceHandle<RenderTarget>` (`translucent`, `itemEntity`, `particles`, `weather`, `clouds`, `entityOutline`) |
| `PostChain.process(float)` | `PostChain.addToFrame(FrameGraphBuilder, width, height, TargetBundle)` |
| `net.minecraft.client.renderer.ShaderInstance` | `net.minecraft.client.renderer.ShaderManager` + `ShaderDefines` |

A few renames outside the GPU layer, applied in the same pass and safe to reuse when the older
branches are opened:

| Before | 1.21.11 |
| --- | --- |
| `level.isClientSide` (field) | `level.isClientSide()` |
| `camera.entity` | `camera.entity()` |
| `gameRenderer.mainCamera` | `gameRenderer.getMainCamera()` |
| `minecraft.getTimer()` | `minecraft.getDeltaTracker()` (`DeltaTracker`) |
| `camera.setRotation/setPosition` (protected) | still protected; reached through the access widener or a subclass |
| `InteractionResult.sidedSuccess(client)` | `client ? InteractionResult.SUCCESS : InteractionResult.CONSUME` |
| `InteractionResultHolder<ItemStack>` | `InteractionResult` (the holder class is gone) |
| `CompoundTag.putUUID/getUUID/hasUUID` | `vista.util.NbtUtils` (four-int array form) |
| `Direction.getNormal()` | `Direction.getUnitVec3()` / `getUnitVec3i()` |
| `Minecraft.ON_OSX` | `Util.getPlatform() == Util.OS.OSX` |
| `RenderType.lines()` | `RenderTypes.lines()` |

### Repository and release model

- The repository is public by owner decision. `LICENSE.md` still forbids redistribution published
  elsewhere, so no jar goes to Modrinth, CurseForge or the GitHub releases page.
- `releases` is **one** branch for every version of the mod: `releases/<mod version>/vista-<mod
  version>+<minecraft>.jar`, one jar per Minecraft version in the same folder, written only by
  `.github/workflows/release.yml`.
- `.website/` on `main` is the site; `.github/workflows/pages.yml` mirrors it onto `gh-pages` and
  GitHub Pages serves it.
