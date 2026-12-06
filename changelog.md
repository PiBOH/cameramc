# Changelog

All notable changes to Vista are recorded here.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). `version.txt` on each branch is the single
source of truth for the version; a new `## [x.y.z]` section is written in the same commit that bumps it.

Developer-facing notes for the same releases live in `changelog.dev.md`.

## [Unreleased]

### Changed

- **The mod is Fabric only.** The NeoForge build is gone, so there is one jar to install and one
  code path to test.
- **Moonlight is required again.** Install Moonlight next to the Fabric API; the mod does not ship it.
- **Minecraft 26.1 support.** The mod is built for Minecraft 26.1.2.
- **The mod's own settings live in plain JSON files** under `config/vista-common.json` and
  `config/vista-client.json`. The in-game settings screen is gone with the library that drew it; edit
  the files and restart.

### Fixed

- The television is a normal block item again: it shows as the television block in the inventory and
  in the hand, and it no longer replaces your head when worn.
- A view finder with a lens keeps its body visible.
- Adding another view finder no longer resets the aim of the ones already placed.
- The television item shows the television block in the inventory and hotbar again, screen included, and
  is called **Television** instead of showing a raw translation key.
- Feeds show the sky and the fog at any time of day.
- A view finder's head follows your aim again when several of them are placed.
- Sneak-right-clicking a television with an empty hand ejects the cassette again; the `sneak_to_eject`
  option still has to be on for sneak to eject instead of pausing.
- Cassette videos with very long strips play every frame once, instead of flickering and repeating a few
  frames.

- Television screens, mirrors and wave gates draw their picture the right way up again, and televisions
  show their screen effects instead of a flat, misplaced texture.
- A television showing a live feed no longer hangs upside down or blinks black between updates.
- A view finder now streams as much of the world as a normal view distance, instead of a small bubble
  around itself.
- A feed pointed at a view finder in another dimension shows that there is no signal, instead of a mirror
  image of the world you are already looking at.
- A live feed that shows a mirror or another screen no longer crashes the game while the picture updates.
- Your own player is visible in a view finder or a mirror again, instead of leaving an empty frame.

### Removed

- The bundled Sable companion, so Create contraption support is not available.
- WaterMedia video playback and the Mod Menu entry point.

### Notes

- The port targets Minecraft 1.21.11 first. The other versions in the plan are not ready yet, and a
  jar is only listed here once it builds.
