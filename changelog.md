# Changelog

All notable changes to Vista are recorded here.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). `version.txt` on each branch is the single
source of truth for the version; a new `## [x.y.z]` section is written in the same commit that bumps it.

Developer-facing notes for the same releases live in `changelog.dev.md`.

## [Unreleased]

### Changed

- **The download table reads on a phone.** Below 700 pixels of width every Minecraft version
  becomes its own block, with one line per link, so the table no longer scrolls sideways.
- **Website links have no `.html` at the end.** Pages open as <code>/downloads</code> and
  <code>/docs/television</code> instead of <code>/downloads.html</code>, so the address bar stays clean.
- **No version is written on the website by hand.** The download table and the version range in the
  page header read the folder names of the `releases` branch, so a new Minecraft version, or a new
  mod version inside an existing folder, shows up without an edit.
- **The downloads page is one table.** Each Minecraft version is a row, and the Vista, Fabric API,
  Moonlight and Codec UI versions in it are links. The page fills them in from the published jars and
  from Modrinth, so the table always shows the newest build for that version.
- **The website has a Minecraft-style look and lists the jars that exist.** Blocky panels and
  buttons replace the plain grey layout, the download list matches the files that were actually
  built, and Moonlight is shown as a second jar to install next to Vista.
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
- Cassette swapping works again. With `sneak_to_eject` off, which is the default, sneak pauses and a
  normal click inserts or ejects; with it on, sneak ejects and a normal click pauses.
- Cassette videos with very long strips play every frame once, instead of flickering and repeating a few
  frames.

- Television screens, mirrors and wave gates draw their picture the right way up again, and televisions
  show their screen effects instead of a flat, misplaced texture.
- A television showing a live feed no longer hangs upside down or blinks black between updates.
- A view finder now streams as much of the world as a normal view distance, instead of a small bubble
  around itself.
- Placing another view finder no longer interrupts the picture of the televisions that were already
  showing something.
- A feed pointed at a view finder in another dimension shows that there is no signal, instead of a mirror
  image of the world you are already looking at.
- A live feed that shows a mirror or another screen no longer crashes the game while the picture updates.
- Your own player is visible in a view finder or a mirror again, instead of leaving an empty frame.
- Right-clicking a view finder with a dye installs a colour filter on whatever lens is there, and the
  lens that was in the slot goes back to the player instead of the dye being refused. Another colour
  replaces it, the same dye takes it off again, and so do a sneak-right-click with or without an item
  and a right-click with a brush. Dyeing a lens that already has that colour says so and still opens the view
  finder. The filter uses the matching coloured lens and the existing feed tint, and stays with the view
  finder when it is broken and placed again.
- The view finder screen is no longer squeezed: its panel, lens slot, buttons and the inventory line
  up again, instead of the slots spilling outside a shrunken background.
- The lens slot in the view finder screen takes a dye or another lens over the one that is already
  there, and the old lens goes back to you, so the colour can be set from the screen and not only
  with a click on the block.
- A television seen through another television keeps its full casing instead of appearing as a bare
  screen. The previous attempt asked the level renderer whether the section was drawn, and it answers
  yes for the pinned sections a feed renders, so the casing was never added.
- Feeds draw less of the world by default, so televisions cost less and the game stutters less around them. The picture on screen keeps the same sharpness as before.
- Fixed a crash when entering a world after leaving another one: the feed could keep a projection buffer whose GPU buffer had already been closed.
- Fixed a crash while a television showed a feed with a debug overlay such as the support block highlighter enabled.

### Removed

- The bundled Sable companion, so Create contraption support is not available.
- WaterMedia video playback and the Mod Menu entry point.

### Notes

- The port targets Minecraft 1.21.11 first. The other versions in the plan are not ready yet, and a
  jar is only listed here once it builds.
