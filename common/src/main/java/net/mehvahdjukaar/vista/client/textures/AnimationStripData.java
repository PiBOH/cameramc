package net.mehvahdjukaar.vista.client.textures;

import java.util.Arrays;

public record AnimationStripData(
        int frameWidth,
        int frameHeight,
        int frameCount,
        int atlasWidth,
        int atlasHeight,
        int atlasColumns,
        int atlasRows,
        float frameRelativeH,
        float frameRelativeW,
        int[] frameTimes,
        int totalDuration
) {

    /**
     * Builds the strip data for an already laid out atlas image. 26.1 stopped exposing the raw
     * image and the animation frames on SpriteContents, so callers hand us the layout and the
     * per frame durations instead.
     */
    public static AnimationStripData create(int frameW, int frameH, int atlasW, int atlasH,
                                            int frameCount, int[] frameTimes) {
        float invFullH = 1f / atlasH;
        float invFullW = 1f / atlasW;
        int totalDuration = Arrays.stream(frameTimes).sum();
        return new AnimationStripData(
                frameW,
                frameH,
                frameCount,
                atlasW,
                atlasH,
                atlasW / frameW,
                atlasH / frameH,
                frameH * invFullH,
                frameW * invFullW,
                frameTimes,
                Math.max(1, totalDuration)
        );
    }

    public static final AnimationStripData EMPTY =
            new AnimationStripData(16, 16, 1, 16, 16,
                    1, 1, 1f, 1f, new int[]{}, 1);

    public float getU(float u, int time) {
        int frameIndex = getFrameIndexFromTime(time);
        return getUForFrame(u, frameIndex);
    }

    public float getUForFrame(float u, int frameIndex) {
        int col = frameIndex / atlasRows;
        return u * frameRelativeW + col * frameRelativeW;
    }

    public float getV(float v, int time) {
        int frameIndex = getFrameIndexFromTime(time);
        return getVForFrame(v, frameIndex);
    }

    public float getVForFrame(float v, int frameIndex) {
        int row = frameIndex % atlasRows;
        //the quad hands us the frame local v in the texture's own convention, so this only places
        //the frame's row inside the strip; flipping here too mirrored the frame and shifted the row
        return v * frameRelativeH + row * frameRelativeH;
    }

    // time in ticks to actual textureMatrix frame index
    public int getFrameIndexFromTime(int time) {
        if (frameTimes.length == 0) return 0;
        if (frameTimes.length == 1) return 0;

        int localTime = time % totalDuration;
        int acc = 0;

        for (int i = 0; i < frameTimes.length; i++) {
            acc += frameTimes[i];
            if (localTime < acc) {
                return i;
            }
        }

        return 0; // fallback
    }
}
