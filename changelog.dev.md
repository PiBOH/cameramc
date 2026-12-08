# Moonlight development changelog

## 26.2

Compiles against Minecraft 26.2 (Fabric, Java 25). Port notes, per API that moved.

### Rewritten

- `RegHelper`/`TabAdderHelper`: `WeatheringCopperBlocks`/`WeatheringCopperItems` are gone,
  replaced by `WeatheringCopperCollection` (`new ByState<>(four values)` plus `asList()`).
  The copper block/item helpers now return `WeatheringCopperCollection` and
  `TabAdderHelper.afterCopper` takes `WeatheringCopperCollection`. The block variant is
  `afterCopperBlocks`, because the two generic overloads would have the same erasure.
- GUI picture-in-picture: `PictureInPictureRenderer` takes no constructor argument and its
  `renderToTexture` takes `(State, PoseStack, SubmitNodeCollector)`. The dispatcher is no
  longer touched inside a renderer, its collector is handed in by the framework.
  `ClientHelper.PictureInPictureEvent` factories are now `Supplier<PictureInPictureRenderer>`
  for the same reason: there is no `MultiBufferSource.BufferSource` to hand out.
- `DynamicTextureRenderer` renders through a local `SubmitNodeStorage` passed to
  `gameRenderer.featureRenderDispatcher().renderAllFeatures(storage)`.
- Advancement predicates/triggers moved (`advancements.criterion` split into
  `advancements.triggers` and `advancements.predicates`), `SourceFactor`/`DestFactor`
  became `BlendFactor`, `Lighting` moved to `com.mojang.blaze3d.platform`,
  `isSingleplayer()` became `isLocalServer()`, `setScreen` became `setScreenAndShow`.
- `RenderUtil` submits blocks with `Sheets.cutoutBlockItemSheet()`/`translucentBlockItemSheet()`
  (`cutoutBlockSheet`/`translucentBlockSheet` no longer exist) and passes the new light
  argument to `submitMovingBlock`.
- `RenderableDynamicTexture` reads back through `GpuBuffer.map`, `GpuFormat` (`RGBA8_UNORM`)
  and `CommandEncoder.clearColorAndDepthTextures` with a `Vector4f`.
- Screen access moves to `minecraft.gui.screen()` and `gui.toastManager()`; toasts use
  `SystemToast.addOrUpdate`. `BlockPos.getCenter()` became `Vec3.atCenterOf`.
- `StructureProcessorType` is no longer generic: the registry holds the `MapCodec`, so
  `registerStructureProcessor` returns `RegSupplier<MapCodec<T>>`.
- `Quilt`-style registry wrappers: `RegSupplier` no longer extends `Holder`, which is
  sealed in 26.2 and cannot be implemented outside vanilla.

### Still missing / degraded

- Shade fix (`ClientConfigs.ShadeFix`) does nothing now. 26.2 made `Lighting`'s
  `DIFFUSE_LIGHT_0/1` and `NETHER_DIFFUSE_LIGHT_0/1` private final fields and `updateBuffer`
  private, and the directions are baked into the lighting uniform buffer. There is no
  supported way to override them, so the option is kept for config compatibility only.
- `MipmappedDynamicTexture` no longer generates mip levels. `CommandEncoder.writeToTexture`
  takes a single `NativeImage` and no mip level, and the remaining overloads take a
  `ByteBuffer` without a level either, so dynamic textures are single level and can shimmer
  when minified.
- `RegistryMixin` was removed together with its `moonlight.mixins.json` entry. It rewrote
  `Registry.safeCastToReference` for `RegistryQueue.RegEntryHolder`, which can no longer be
  a `Holder`; `RegEntryHolder.getDelegate()` returns the registered `Holder` or
  `Holder.direct(value)` instead.
- `MLRenderTypes.TEXT_ALPHA_COLOR` is built without pipeline snippets and without explicit
  sampler declarations: 26.2 exposes only `POST_PROCESSING_SNIPPET` and
  `ANIMATE_SPRITE_SNIPPET` in `RenderPipelines`, and `RenderPipeline.Builder.withSampler` is
  gone, so the samplers come from the shader.
- `MimicBlock` can no longer decide emissive rendering from the mimicked block: the block
  properties predicate only receives the `BlockState`, so a mimicked emissive block is not
  marked emissive through the properties any more.
- Removed the dev-only `maven.modrinth:nekomas-fixed:0.5.2-26.1.2` runtime dependency: it is
  a 26.1.2 build and there is no 26.2 one.
- `Lighting` wide `setupFor` calls now go through `gameRenderer.lighting()`; `getLighting`,
  `getFeatureRenderDispatcher`, `getMainCamera` and `getMainRenderTarget` lost their `get`.
