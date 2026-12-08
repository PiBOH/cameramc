hotfixes
## [26.2-4.4.2] - 2026-12-08

### Changed
- Ported to Minecraft 26.2 (Fabric).
- Dynamic textures are no longer mipmapped: Minecraft 26.2 only accepts a single-level texture upload, so painted and generated textures can shimmer when seen from a distance.
- The client "shade fix" no longer changes item lighting, because Minecraft 26.2 no longer exposes the light directions it used to override.
