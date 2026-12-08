package net.mehvahdjukaar.vista.client.textures;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.VistaMod;
import net.minecraft.client.renderer.texture.Dumpable;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;

import static net.mehvahdjukaar.vista.client.textures.GifPathSpriteSource.computeAtlasLayout;

public class AnimatedStripTexture extends ReloadableTexture implements Dumpable {

    private final Identifier fileLocation;
    private final Identifier textureLocation;
    private AnimationStripData stripData = AnimationStripData.EMPTY;

    public AnimatedStripTexture(Identifier location) {
        this.fileLocation = location;
        //remove extension
        this.textureLocation = location.withPath(p ->
                p.substring(0, p.lastIndexOf('.')));
        // ReloadableTexture needs the id its contents are registered under
        super(location.withPath(p -> p.substring(0, p.lastIndexOf('.'))));
    }

    @NotNull
    public AnimationStripData getStripData() {
        return stripData;
    }

    public Identifier getTextureLocation() {
        return textureLocation;
    }

    @Override
    public TextureContents loadContents(ResourceManager resourceManager) throws IOException {
        Resource resource = resourceManager.getResourceOrThrow(this.fileLocation);
        if (fileLocation.getPath().endsWith(".gif")) {
            GifPathSpriteSource.GifFrames frames = GifPathSpriteSource.loadGifFrames(fileLocation, resource);
            if (frames == null) return TextureContents.createMissing();
            this.stripData = AnimationStripData.create(
                    frames.frameWidth(), frames.frameHeight(),
                    frames.image().getWidth(), frames.image().getHeight(),
                    frames.ticks().size(),
                    frames.ticks().stream().mapToInt(Integer::intValue).toArray());
            return new TextureContents(frames.image(), defaultMetadata());
        }
        return loadPngReshaping(resourceManager, resource);
    }

    private static AnimationMetadataSection defaultAnimationMetadata() {
        return new AnimationMetadataSection(
                java.util.Optional.empty(), java.util.Optional.empty(),
                java.util.Optional.empty(), 1, false);
    }

    private TextureContents loadPngReshaping(ResourceManager resourceManager, Resource resource) {
        TextureContents contents;
        try {
            contents = TextureContents.load(resourceManager, this.fileLocation);
        } catch (IOException e) {
            VistaMod.LOGGER.error("Using missing texture, unable to load {}", this.fileLocation, e);
            return TextureContents.createMissing();
        }

        NativeImage nativeImage = contents.image();
        AnimationMetadataSection metadata;
        try {
            metadata = resource.metadata()
                    .getSection(AnimationMetadataSection.TYPE)
                    .orElseGet(AnimatedStripTexture::defaultAnimationMetadata);
        } catch (IOException e) {
            VistaMod.LOGGER.error("Unable to read the animation metadata of {}", this.fileLocation, e);
            metadata = defaultAnimationMetadata();
        }

        FrameSize frameSize = metadata.calculateFrameSize(nativeImage.getWidth(), nativeImage.getHeight());
        int frameW = frameSize.width();
        int frameH = frameSize.height();

        if (!Mth.isMultipleOf(nativeImage.getWidth(), frameW) ||
                !Mth.isMultipleOf(nativeImage.getHeight(), frameH)) {
            VistaMod.LOGGER.error("Image {} size {},{} is not multiple of frame size {},{},{}",
                    this.fileLocation, nativeImage.getWidth(), nativeImage.getHeight(), frameW, frameH);
            contents.close();
            return TextureContents.createMissing();
        }

        int framesX = nativeImage.getWidth() / frameW;
        int framesY = nativeImage.getHeight() / frameH;
        int frameCount = framesX * framesY;

        int[] times = new int[frameCount];
        List<?> frames = metadata.frames().orElse(List.of());
        for (int i = 0; i < frameCount; i++) {
            times[i] = Math.max(1, metadata.defaultFrameTime());
        }
        this.stripData = AnimationStripData.create(frameW, frameH,
                nativeImage.getWidth(), nativeImage.getHeight(), frameCount, times);

        int maxDim = RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSize() / 2;

        if (nativeImage.getWidth() <= maxDim && nativeImage.getHeight() <= maxDim) {
            return contents;
        }

        NativeImage atlas = buildTileAtlasFromStrip(
                nativeImage, frameW, frameH, frameCount, maxDim
        );
        // the strip data was built from the original image: the reshape changed the atlas layout,
        // so the frame rows/columns and relative sizes have to follow it or every uv samples the
        // wrong part of the atlas (multiple frames on screen, flickering)
        this.stripData = AnimationStripData.create(frameW, frameH,
                atlas.getWidth(), atlas.getHeight(), frameCount, times);

        contents.close();
        return new TextureContents(atlas, defaultMetadata());
    }

    private static TextureMetadataSection defaultMetadata() {
        return new TextureMetadataSection(TextureMetadataSection.DEFAULT_BLUR,
                TextureMetadataSection.DEFAULT_CLAMP,
                net.minecraft.client.renderer.texture.MipmapStrategy.AUTO,
                TextureMetadataSection.DEFAULT_ALPHA_CUTOFF_BIAS);
    }

    private static NativeImage buildTileAtlasFromStrip(
            NativeImage originalImage,
            int frameW,
            int frameH,
            int frameCount,
            int maxTextureSize
    ) {
        Vec2i layout = computeAtlasLayout(frameCount, frameW, frameH, maxTextureSize, maxTextureSize);
        int rows = layout.x(); // number of rows per column
        int cols = layout.y(); // number of columns

        int atlasW = cols * frameW;
        int atlasH = rows * frameH;

        NativeImage out = new NativeImage(NativeImage.Format.RGBA, atlasW, atlasH, true);

        for (int i = 0; i < frameCount; i++) {
            int row = i % rows;
            int col = i / rows;

            int xOff = col * frameW;
            int yOff = row * frameH;

            originalImage.copyRect(out, 0, i * frameH, xOff, yOff, frameW, frameH, false, false);
        }

        return out;
    }

    @Override
    public void dumpContents(Identifier resourceLocation, Path path) throws IOException {
        Resource resource = net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResourceOrThrow(this.fileLocation);
        NativeImage image;
        if (fileLocation.getPath().endsWith(".gif")) {
            GifPathSpriteSource.GifFrames frames = GifPathSpriteSource.loadGifFrames(fileLocation, resource);
            if (frames == null) return;
            image = frames.image();
        } else {
            try (InputStream inputStream = resource.open()) {
                image = NativeImage.read(inputStream);
            }
        }
        String string = resourceLocation.toDebugFileName() + ".png";
        Path path2 = path.resolve(string);
        image.writeToFile(path2);
    }
}
