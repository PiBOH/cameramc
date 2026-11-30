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
- `PostShadersHelper`, `DynamicTextureRenderer`, `ItemDisplayTile`, `IOptionalEntityBlock`,
  `ConfigScreenExtensions`, `TextureImage`/`TextureCollager` and `DummyCamera` have no replacement yet;
  they are render-framework sized pieces, not shims.
- The tree does not compile yet: `./gradlew compileJava` reports the outstanding API drift against
  1.21.11 (item model definitions, GPU render pipeline, `NativeImage` changes) on top of the missing
  framework pieces above.
