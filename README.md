<p align="center">
 <img src="src/main/resources/icon.png" alt="Vista logo" width="160">
</p>

<h1 align="center">Vista</h1>

<p align="center">
 <b>Cassettes, televisions, viewfinders, mirrors and wave gates for Minecraft.</b><br>
 <sub>Play a tape on a wall of TVs, look through a camera, or walk into a mirror that is not there.</sub>
</p>

<p align="center">
 <a href="https://github.com/PiBOH/cameramc/tree/releases">
  <img src="https://img.shields.io/badge/download-releases%20branch-4CAF50?style=for-the-badge" alt="Download from the releases branch">
 </a>
 <a href="https://piboh.github.io/cameramc/">
  <img src="https://img.shields.io/badge/website-piboh.github.io-2f6f9f?style=for-the-badge" alt="Project website">
 </a>
 <a href="LICENSE.md">
  <img src="https://img.shields.io/badge/license-Supplementaries%20v1.6-lightgrey?style=for-the-badge" alt="License">
 </a>
 <a href="https://github.com/PiBOH/cameramc/commits/main">
  <img src="https://img.shields.io/github/last-commit/PiBOH/cameramc?style=for-the-badge" alt="Last commit">
 </a>
</p>

<p align="center">
 <img src="https://img.shields.io/badge/Minecraft-1.21.2%20–%2026.3-62B47A?style=flat-square" alt="Minecraft versions">
 <img src="https://img.shields.io/badge/Loader-Fabric-DBB69B?style=flat-square" alt="Fabric">
 <img src="https://img.shields.io/badge/Dependencies-Fabric%20API%2C%20Moonlight-9c8fd6?style=flat-square" alt="Fabric API and Moonlight">
 <img src="https://img.shields.io/badge/Java-21%20%2F%2025-ED8B00?style=flat-square" alt="Java">
</p>

---

## 📺 About Vista

**Vista** adds working screens to Minecraft. A television is a real display, not a
decorative block: feed it a cassette and it plays, chain several TVs into one big
screen, and it keeps playing while you walk away. A viewfinder lets you look
through a camera from anywhere. A mirror reflects the room in front of it, and a
wave gate hides the world behind a wall of moving noise.

This repository is a **Fabric-only port** of the original mod to modern Minecraft
versions: no Architectury, no NeoForge, no Cloth Config, no bundled companion. It
needs the **Fabric API** and **Moonlight**, whose source lives on its own branch of
this repository, and the mod is compiled from source for every target it supports.

> **Unofficial fork.** Vista was created by **MehVahdJukaar**. This repository is a
> personal port and is not affiliated with, endorsed by, or supported by the
> original author. The code remains under the terms of `LICENSE.md`.

---

## Features

<table align="center" width="100%">
<tr valign="top">
<td width="50%">

### 📺 Television
- Multi-block TVs: place blocks side by side and they merge into one screen.
- Cassettes start, pause and eject with a right click.
- Square or stretched aspect ratio, configurable per instance.
- Keeps rendering when the chunk is out of sight, so a big screen stays alive.

</td>
<td width="50%">

### 📼 Cassettes
- Built-in tapes, each with its own animation and tooltip.
- **Hollow cassettes** record a location and link to it.
- **Picture tapes** hold filled maps and play them back as frames.

</td>
</tr>
<tr valign="top">
<td width="50%">

### 🎥 Viewfinder
- Mount a camera, look through it from another place.
- Lock and unlock the view, dismount with a keypress.
- Optional zoom, with a picture-in-picture style HUD.

</td>
<td width="50%">

### 🪞 Mirrors and wave gates
- Connected mirror walls reflect what is in front of them.
- Silvering fades in instead of popping.
- Wave gates ripple and hide whatever stands behind them.

</td>
</tr>
<tr valign="top">
<td width="50%">

### ⚙️ Configuration
- Plain JSON files: `config/vista-common.json` and `config/vista-client.json`.
- Every screen feature can be switched off individually.
- Electricity hook for Create-style powered furniture, when present.

</td>
<td width="50%">

### 🎬 Optional FFmpeg
- Video playback uses an **external FFmpeg binary**, downloaded once at runtime.
- The mod ships no binaries and no media.
- Refusing the download only disables video feeds.

</td>
</tr>
</table>

---

## 📥 Install

Every release is published on the **`releases` branch**, not on the GitHub
releases page. There is one folder per version of the mod, and inside it one jar
per Minecraft version:

```
releases/
  6.0.0/
    vista-6.0.0+1.21.2.jar
    vista-6.0.0+1.21.11.jar
    vista-6.0.0+26.3.jar
```

1. Open the [`releases` branch](https://github.com/PiBOH/cameramc/tree/releases).
2. Enter the folder of the mod version you want.
3. Download the jar whose `+<minecraft>` suffix matches your game.
4. Drop it in `mods/` together with the **Fabric API** and **Moonlight**.

> The jar only runs on the Minecraft version in its file name. A folder is listed
> only after the build for that target actually passed.

---

## 🛠️ Build from source

**One branch = one Minecraft version.** `main` is the development branch; every
supported target has its own branch (`1.21.2`, `1.21.11`, `26.2`, `26.3`, …) and
its own `version.txt`.

```shell
git clone https://github.com/PiBOH/cameramc.git
cd cameramc
git checkout 1.21.11      # the branch for the Minecraft version you want
./gradlew build           # jar lands in build/libs
```

Nothing is installed outside the repository when you use the wrapper script:
Gradle's home, the wrapper distribution, the Loom cache and the dev run directory
all go to `.ignore/`.

```shell
scripts/build.sh compileJava
scripts/build.sh build
scripts/build.sh runClient
```

Loom needs a newer JVM than the target: **JDK 25** to run Gradle and Loom, and a
pinned toolchain (**21** for 1.21.x, **25** for 26.x) for the code itself.

---

## 🧾 Versioning

- `version.txt` on each branch is the **single source of truth**: mod version,
  Minecraft target, mappings, loader, Fabric API and Java version.
- `build.gradle` reads it, `fabric.mod.json` is expanded from it, CI builds
  whatever it pins.
- The jar is always named `vista-<mod version>+<minecraft version>.jar`.
- `.github/workflows/build.yml` builds a branch on every push;
  `.github/workflows/release.yml` builds every version branch and writes the jars
  to `releases/<mod version>/`.

Player-facing changes are in [`changelog.md`](changelog.md); the porting work,
moved APIs and remaining gaps are in [`changelog.dev.md`](changelog.dev.md).

---

## 📄 License and credits

- **Vista** and its code: `LICENSE.md`, Supplementaries Team License v1.6.
  It is not an open-source license: redistribution published elsewhere and
  commercial use are not allowed, and the original authors must be credited.
- **Original author:** MehVahdJukaar, with assets and tapes from the Vista team
  and contributors.
- **This port:** PiBOH. Fabric-only rewrite; see `changelog.dev.md` for what was
  replaced.
- Minecraft, Fabric and the Fabric API are property of Mojang Studios and their
  respective authors. No Mojang assets are redistributed here.
