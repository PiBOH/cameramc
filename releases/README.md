# Releases

One folder per mod version. Inside each folder, one jar per supported Minecraft
version, named `vista-<mod version>+<minecraft version>.jar`.

```
releases/
  6.0.0/
    vista-6.0.0+1.21.11.jar
    vista-6.0.0+26.2.jar
    vista-6.0.0+26.3.jar
```

The jars come from `.github/workflows/release.yml`, which builds every version
branch (`1.21.*`, `26.*`) and commits them here. This branch holds build output
only: no source, no history rewrites.
