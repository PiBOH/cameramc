# Releases

One folder per Minecraft version, and inside it one folder per mod version.
Each mod version folder is a complete install: the Vista jar plus the
dependencies that version needs at runtime (Moonlight and codecui).

```
26.1/
  6.0.0/
    vista-6.0.0+26.1.2.jar
    moonlight-26.1.2-4.4.2-fabric.jar
    codecui-fabric-26.1.2-1.4.7.jar
26.2/
  6.0.0/
    vista-6.0.0+26.2.jar
    moonlight-26.2-4.4.2-fabric.jar
    codecui-fabric-26.2-1.4.12.jar
```

Copy `26.2/6.0.0/` into `mods/` and that Minecraft version is ready.

The jars come from `.github/workflows/release.yml`, which builds every version
branch (`1.21.*`, `26.*`), first the dependencies, then Vista, and commits them
here. A run fails instead of publishing a folder that is missing one of the
three jars. This branch holds build output only: no source, no history rewrites.
