# Porting to 1.21.11 — state and ledger

This file records what the port has actually established, so the next session does
not rediscover it. Nothing here has been verified in a running client: no one has
launched the game on this branch.

## Where the tree stands

- Build: `scripts/build.sh compileJava` **fails**. The compiler stops at its
  400-error cap after reporting 401 errors across 55 files, so the real total
  is higher.
- Clean and committed: `Registrar`, `CustomRegistries`, `IAttachmentType`,
  `HolderRef`, `VistaMod`, `FabulousDeferredState`, `RenderSystemState`,
  `LevelRendererFrustumState`.

## Errors per file

| file | errors (capped run) |
|---|---|
| `VistaLevelRenderer.java` | 75 |
| `LiveFeedTexture.java` | 42 |
| `ImageRescaler.java` | 23 |
| `TVBlockEntity.java` | 19 |
| `MirrorBlockEntityRenderer.java` | 15 |
| `ViewFinderBlockEntity.java` | 15 |
| `GifPathSpriteSource.java` | 14 |
| `AnimatedStripTexture.java` | 13 |
| `AnimationStripData.java` | 12 |
| `MirrorReflectionTexture.java` | 11 |
| `ViewFinderBlockEntityRenderer.java` | 10 |
| `WaveGateBlockEntityRenderer.java` | 9 |
| `VistaRenderTypes.java` | 9 |
| `FeedConnectionDebugRenderer.java` | 8 |
| `TvBlockEntityRenderer.java` | 8 |
| `MirrorTextureManager.java` | 8 |
| `VistaDynamicResources.java` | 8 |
| `ModWarningScreen.java` | 8 |
| `CoreShaderContainer.java` | 7 |
| `MirrorBlockEntity.java` | 6 |
| `ItemDisplayTile.java` | 6 |
| `WaveGateBlockEntity.java` | 6 |
| `FFmpegWebTexture.java` | 6 |
| `TvScreenVertexConsumers.java` | 5 |
| `VistaChunksDebugRenderer.java` | 5 |
| `LiveFeedTexturesManager.java` | 4 |
| `PerspectiveTexture.java` | 3 |
| `TvItemRenderer.java` | 3 |
| `PaintingTapeEntryRenderer.java` | 3 |
| `WorldSavedDataType.java` | 3 |
| `PinnedSections.java` | 3 |
| `TvShowcaseWidget.java` | 2 |
| `ViewFinderHud.java` | 2 |
| `ViewFinderController.java` | 2 |
| `TVBlock.java` | 2 |
| `WaveGateBlock.java` | 2 |
| `SpriteSourcesAccessor.java` | 2 |
| `ItemRendererMixin.java` | 2 |
| `ParrotMixin.java` | 2 |
| `VistaModClient.java` | 2 |
| `FFmpegMediaSession.java` | 2 |
| `PictureTapeItem.java` | 1 |
| `ModNetwork.java` | 1 |
| `VistaFabricClient.java` | 1 |
| `IVideoSource.java` | 1 |
| `IBroadcastSource.java` | 1 |
| `OrientationRig.java` | 1 |
| `ReferenceFrame.java` | 1 |
| `YawPitchRestraint.java` | 1 |
| `LiveFeedVideoSource.java` | 1 |
| `AnimatedStripVertexConsumer.java` | 1 |
| `IWebTexture.java` | 1 |
| `MediaError.java` | 1 |
| `FFmpegMediaDecoder.java` | 1 |
| `WebTexturesManager.java` | 1 |

## API facts verified against the 1.21.11 jar

Mojang mappings jar:
`.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged/1.21.11-loom.mappings.*`.

| old | new |
|---|---|
| `renderer.RenderTarget` per-pass state | `GpuTextureView` + `CommandEncoder.createRenderPass` |
| `RenderSystem` matrices/floats | `GpuBufferSlice` handles (`getProjectionMatrixBuffer`, `getShaderFog`, `getShaderLights`) |
| `RenderSystem.savedProjectionMatrix` | private `savedProjectionMatrixBuffer` / `savedProjectionType`, reachable through the access widener |
| `LevelRenderer` deferred targets | `LevelTargetBundle` + `entityOutlineTarget` |
| `BlockEntityType.Builder` | `FabricBlockEntityTypeBuilder` |
| `world.entity.animal.Parrot` | `world.entity.animal.parrot.Parrot` |
| `world.entity.decoration.PaintingVariant` | `world.entity.decoration.painting.PaintingVariant` |
| `SavedData.Factory` | `SavedDataType` |
| `MinecraftServer.tell` + `TickTask` | `TickTask` still exists at `server.TickTask`, the `tell` entry point is gone |
| Fabric `...rendering.v1.WorldRenderEvents` | `...rendering.v1.world.WorldRenderEvents` |
| Fabric `BuiltinItemRenderer` | **removed** in fabric-rendering-v1 16.2.10; item models go through vanilla's model renderer |
| `GlStateManager` | gone |
| `ShaderInstance`, `ShaderStateShard`, `RenderStateShard` | gone |

Not found anywhere in the 1.21.11 jar: `LayeredDraw`, `Equipable`, `DirectionProperty`,
`SpriteSourceType`, `BakedModel`, `ItemProperties`, `EntityAngles`. Each needs its
replacement located before the file that uses it can be touched.

## Why the CRT and mirror shaders need an explicit render pass

`RenderSetup` (the object behind a `RenderType`) holds a pipeline, textures,
`useLightmap`, `useOverlay`, `layeringTransform`, `outputTarget`, `bufferSize` and
nothing else: there is no field for uniforms. `RenderType.draw(MeshData)` builds its
own pass and binds only `DynamicUniforms.writeTransform(...)` plus
`RenderSystem.bindDefaultUniforms(pass)`.

Consequence: the per-draw values Vista passes today (`SpriteDimensions`,
`TriadsPerPixel`, `OverlayIndex`, `NoiseIntensity`, `FadeAnimation`,
`VignetteIntensity`, `Smear`, `EnableEnergyNormalize`, and `Tiles`, `Fade`,
`Distortion` for the mirror) cannot travel through a `RenderType`. The draw has to
be an explicit `RenderPass`:

1. Pipeline from `RenderPipeline.builder()` with
   `withUniform("VistaParams", UniformType.UNIFORM_BUFFER)` and the samplers it uses.
   `RenderPipeline` has no `toBuilder()` and vanilla's snippets
   (`MATRICES_PROJECTION_SNIPPET`, `FOG_SNIPPET`, `GLOBALS_SNIPPET`) are private, so
   the practical way to inherit the default uniform names is a subclass calling the
   `protected RenderPipeline(...)` constructor with the values read from a public
   vanilla pipeline such as `RenderPipelines.ENTITY_CUTOUT_NO_CULL`.
2. Parameters written with `Std140Builder` (`com.mojang.blaze3d.buffers`) into a
   `GpuBuffer` created with `RenderSystem.getDevice().createBuffer(label,
   GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, size)` and uploaded with
   `createCommandEncoder().writeToBuffer(buffer.slice(), byteBuffer)`.
3. Shaders declare `layout(std140) uniform VistaParams { ... }`; only `vec4` fields
   so the std140 layout stays trivial.
4. `RenderPass.setPipeline`, `bindTexture`, `setUniform("VistaParams", slice)`,
   `drawIndexed`.

## Route to a playable build

The 26.x targets are a different mapping set from 1.21.11 (Loom has separate
`minecraft-merged-deobf` jars for 26.1, 26.1.2, 26.2 and 26.3), so nothing learned
here transfers for free. Order that keeps the work honest:

1. Make 1.21.11 compile, then launch the client once and fix what throws.
2. Only then create the version branches and let the release workflow fill
   `releases/<mod version>/`.

No version branch exists yet: they would contain code that does not compile.
