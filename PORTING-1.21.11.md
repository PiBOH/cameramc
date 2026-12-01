# Porting to 1.21.11 — state and ledger

This file records what the port has actually established, so the next session does
not rediscover it. Nothing here has been verified in a running client: no one has
launched the game on this branch.

## Where the tree stands

- Build: `scripts/build.sh compileJava` **fails**, with **600 errors across 71 files**
  (the per-file table below is one run older, from 651 errors).
  The compiler cap is raised to `-Xmaxerrs 3000` in `build.gradle`: at 400 the run
  reported 401 errors in 55 files, which hid half the tree and made progress look
  better than it was.
- Clean and committed: `Registrar` (mostly, 9 left), `CustomRegistries`, `IAttachmentType`,
  `HolderRef`, `VistaMod` (8 left), `FabulousDeferredState`, `RenderSystemState`,
  `LevelRendererFrustumState`.

### Closed in this pass

These files now compile, or are down to the last one or two errors that need a
redesign rather than a rename: `ParrotMixin`, `WaveGateBlock`, `TVBlock`, `ViewFinderHud`
(LayeredDraw removed), `AnimatedStripVertexConsumer`, `IWebTexture`, `MediaError`,
`FFmpegMediaDecoder`, `WebTexturesManager`, `Utils`, `NbtUtils`, `ColorUtils`,
`EntityAngles` (gained `clamped`), `OrientationRig`, `ReferenceFrame`,
`PictureTapeContent`, `PictureTapeItem`, `AngeredFromTvCondition`,
`SherdTapeEntryRenderer`, `ModWarningScreen` (7 left), `AnvilMenuMixin`,
`AbstractClientPlayerMixin`, `ModNetwork`, `VistaFabricClient` (1 left),
`IBroadcastSource`, `IVideoSource`, `SpriteSourcesAccessor`, `ItemDisplayTile`,
`MirrorBlockEntity`, `NbtUtils` UUID on `ValueOutput`, `TVBlockEntity` (2 left),
`ViewFinderBlockEntity` save/load, `Vec2i`.

NBT is the other wholesale change: `saveAdditional(ValueOutput)` /
`loadAdditional(ValueInput)` replaced `(CompoundTag, HolderLookup.Provider)`, tag getters
return `Optional` and have `…Or(key, default)` twins, and
`ContainerHelper.saveAllItems/loadAllItems` take those interfaces.

`TvShowcaseWidget` was **deleted**: it existed only to be plugged into Moonlight's
config screen, and `ConfigScreenExtensions` left with Moonlight.

## Errors per file

| file | errors |
|---|---|
| `VistaLevelRenderer.java` | 75 |
| `VistaRenderTypes.java` | 44 |
| `LiveFeedTexture.java` | 42 |
| `ImageRescaler.java` | 23 |
| `ViewFinderBlock.java` | 23 |
| `ViewFinderHud.java` | 20 |
| `TVBlockEntity.java` | 19 |
| `ViewFinderController.java` | 19 |
| `PictureTapeReelWidget.java` | 16 |
| `VistaModClient.java` | 15 |
| `ViewFinderBlockEntity.java` | 15 |
| `MirrorBlockEntityRenderer.java` | 15 |
| `GifPathSpriteSource.java` | 14 |
| `VistaDynamicResources.java` | 14 |
| `AnimatedStripTexture.java` | 13 |
| `AnimationStripData.java` | 12 |
| `RectFinder.java` | 12 |
| `MirrorReflectionTexture.java` | 11 |
| `TVBlock.java` | 11 |
| `ViewFinderBlockEntityRenderer.java` | 10 |
| `PaintingTapeEntryRenderer.java` | 10 |
| `Registrar.java` | 9 |
| `WaveGateBlockEntityRenderer.java` | 9 |
| `FeedConnectionDebugRenderer.java` | 8 |
| `MirrorTextureManager.java` | 8 |
| `TvBlockEntityRenderer.java` | 8 |
| `VistaMod.java` | 8 |
| `CoreShaderContainer.java` | 7 |
| `FFmpegManager.java` | 7 |
| `MapTapeEntryRenderer.java` | 7 |
| `MirrorBlock.java` | 7 |
| `ModWarningScreen.java` | 7 |
| `CassetteItem.java` | 6 |
| `FFmpegWebTexture.java` | 6 |
| `GridAccessor.java` | 6 |
| `ItemDisplayTile.java` | 6 |
| `MirrorBlockEntity.java` | 6 |
| `ServerCameraChunkManager.java` | 6 |
| `WaveGateBlock.java` | 6 |
| `WaveGateBlockEntity.java` | 6 |
| `BroadcastManager.java` | 5 |
| `ModLootOverrides.java` | 5 |
| `TvScreenVertexConsumers.java` | 5 |
| `VistaChunksDebugRenderer.java` | 5 |
| `VistaContainerScreen.java` | 5 |
| `LiveFeedTexturesManager.java` | 4 |
| `PictureTapeItem.java` | 4 |
| `ScrollBarWidget.java` | 4 |
| `ViewFinderScreen.java` | 4 |
| `ClientConfigs.java` | 3 |
| `HollowCassetteItem.java` | 3 |
| `IConnectedBlock.java` | 3 |
| `PerspectiveTexture.java` | 3 |
| `PinnedSections.java` | 3 |
| `TvItemRenderer.java` | 3 |
| `WorldSavedDataType.java` | 3 |
| `ItemRendererMixin.java` | 2 |
| `PictureTapeScreen.java` | 2 |
| `TVItem.java` | 2 |
| `ViewAreaMixin.java` | 2 |
| `VistaWelcomeScreen.java` | 2 |
| `WaterBlock.java` | 2 |
| `WaveGateScreen.java` | 2 |
| `AbstractGridAccess.java` | 1 |
| `ConnectionType.java` | 1 |
| `CustomRegistries.java` | 1 |
| `LiveFeedVideoSource.java` | 1 |
| `SectionOcclusionGraphMixin.java` | 1 |
| `SyncViewFinderPacket.java` | 1 |
| `TapeEntryRenderer.java` | 1 |
| `ViewFinderMenu.java` | 1 |
| `VistaFabricClient.java` | 1 |

## API facts verified against the 1.21.11 jar

Mojang mappings jar:
`.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged/1.21.11-loom.mappings.*`
(extracted under `.ignore/jp`, symbol index in `.ignore/mc-classes.txt`).

| old | new |
|---|---|
| `renderer.RenderTarget` per-pass state | `GpuTextureView` + `CommandEncoder.createRenderPass` |
| `RenderSystem` matrices/floats | `GpuBufferSlice` handles (`getProjectionMatrixBuffer`, `getShaderFog`, `getShaderLights`) |
| `RenderSystem.recordRenderCall` | `RenderSystem.queueFencedTask` |
| `RenderSystem.savedProjectionMatrix` | private `savedProjectionMatrixBuffer` / `savedProjectionType`, via the access widener |
| `LevelRenderer` deferred targets | `LevelTargetBundle` + `entityOutlineTarget` |
| `LevelRenderer.notifyNearbyEntities` | private on `LevelEventHandler`; no public route left, iterate `LivingEntity#setRecordPlayingNearby` |
| `Camera.getPosition()` | `Camera.position()` |
| `MinecraftServer.tell(TickTask)` | `MinecraftServer.submit(Runnable)` (`execute` runs inline) |
| `ResourceKey.location()` | `ResourceKey.identifier()` |
| `Registry.get(Identifier)` | `Optional<Holder.Reference<T>>`; `getValue(...)` returns `T` directly, `getOptional(...)` an `Optional<T>` |
| `Registry.register(registry, id, value)` on wildcard registries | public shape is `Registry<? super T>`; `vista.platform.Registrar.registerTyped` does the cast |
| `ItemStack.LIST_STREAM_CODEC` | `ItemStack.OPTIONAL_LIST_STREAM_CODEC` |
| `LootContext.getParam` | `LootContext.getParameter` |
| `new ClickEvent(Action.OPEN_URL, url)` | `ClickEvent` is an interface of records: `new ClickEvent.OpenUrl(URI)` |
| `world.item.Equipable` (interface on the block) | `world.item.equipment.Equippable` is a **record**, and wearing is the `DataComponents.EQUIPPABLE` component on the item |
| `world.entity.animal.Parrot` | `world.entity.animal.parrot.Parrot` |
| `world.entity.decoration.PaintingVariant` | `world.entity.decoration.painting.PaintingVariant` |
| `CompositeTag.getIntArray` | returns `Optional<int[]>` |
| `DirectionProperty` | `EnumProperty<Direction>` (`BlockStateProperties.HORIZONTAL_FACING` is one) |
| `LayeredDraw.Layer` | gone; `HudRenderCallback` calls the renderer directly |
| `BuiltinItemRendererRegistry` | **removed** in fabric-rendering-v1 16.2.10; item models go through vanilla's model renderer |
| `ItemProperties.register` | item model overrides are data driven (`assets/<ns>/items/*.json`, `RangeSelectItemModel`) |
| `registryAccess().registryOrThrow` | `lookupOrThrow`-shaped accessor; check the provider before touching the painting code |
| `SpriteSources.TYPES` (`SpriteSourceType`) | `SpriteSources.ID_MAPPER`, a `LateBoundIdMapper<Identifier, MapCodec<? extends SpriteSource>>` |
| Fabric `...rendering.v1.WorldRenderEvents` | `...rendering.v1.world.WorldRenderEvents` |
| `VertexConsumer` | `setLineWidth(float)` and `setColor(int)` are abstract; implement both when wrapping |
| `GlStateManager`, `ShaderInstance`, `ShaderStateShard`, `RenderStateShard` | gone |
| `LootContext`, `SavedData.Factory` | `SavedData.Factory` → `SavedDataType` |

Not found anywhere in the 1.21.11 jar: `LayeredDraw`, `Equipable`, `DirectionProperty`,
`SpriteSourceType`, `BakedModel`, `ItemProperties`, `EntityAngles`, `ShaderInstance`.

Also gone or moved, found while closing files: `GuiGraphics.pose()` now returns a
`Matrix3x2fStack` (not `PoseStack`), `GuiGraphics.bufferSource()`/`flush()` are gone,
`DynamicTexture` takes `(Supplier<String>, NativeImage)`, `NativeImage.pixels` is private
(`getPointer()` is public), `SectionOcclusionGraph.Node` is package private,
`SectionRenderDispatcher.CompiledSection` moved, `Screen.keyPressed` takes a `KeyEvent`,
`BlockBehaviour.updateShape` takes a `ScheduledTickAccess`,
`Item.appendHoverText` takes a `TooltipDisplay` and a `Consumer<Component>`,
`ItemGroupEntries` lost `getParameters()`/`getTab()` and `addAfter` takes an `ItemLike`,
`ResourceLocation.getGlobalPosition`-style block-entity helpers moved to `Vec3` arguments,
`Message.makeType` takes `Function<FriendlyByteBuf, T>` so packet constructors must accept
a plain `FriendlyByteBuf`.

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

## Features that the removed APIs take with them

These are not renames: the code that produced them has nowhere to go without a
redesign, so it was cut instead of left half-ported.

- The TV item rendered in hand and on the head by `BuiltinItemRendererRegistry`
  (`TvItemRenderer`). Needs an item model plus a special renderer in
  `assets/vista/items/television.json`.
- The wave gate item's creative/survival model switch (`ItemProperties`). Needs the
  same item definition file with a `range_select` model over a custom property.
- The config-screen TV preview (`TvShowcaseWidget`), deleted with Moonlight's config UI.
- There is no `assets/vista/items/` directory yet, so *no* item of the mod has a
  model definition; vanilla 1.21.11 does not read `models/item/*.json` overrides any
  more.

## Route to a playable build

The 26.x targets are a different mapping set from 1.21.11 (Loom has separate
`minecraft-merged-deobf` jars for 26.1, 26.1.2, 26.2 and 26.3), so nothing learned
here transfers for free. Order that keeps the work honest:

1. Make 1.21.11 compile, then launch the client once and fix what throws.
2. Only then create the version branches and let the release workflow fill
   `releases/<mod version>/`.

No version branch exists yet: they would contain code that does not compile.
