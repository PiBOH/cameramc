package net.mehvahdjukaar.vista.util;

import com.mojang.serialization.Codec;

/** Packed ARGB color helpers. */
public final class ColorUtils {

    /** Integer ARGB codec used by the cassette tape format. */
    public static final Codec<Integer> CODEC = Codec.INT;

    private ColorUtils() {
    }

    /** Swaps the red and blue channels, between ARGB and ABGR layouts. */
    public static int swapFormat(int argb) {
        int a = (argb >> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    public static float packToFloat(int r, int g, int b, int a) {
        return packToFloat((r & 0xFF) / 255f, (g & 0xFF) / 255f, (b & 0xFF) / 255f, (a & 0xFF) / 255f);
    }

    public static float packToFloat(float r, float g, float b, float a) {
        return (((int) (a * 255f)) << 24) | (((int) (r * 255f)) << 16) | (((int) (g * 255f)) << 8) | ((int) (b * 255f));
    }

    public static int pack(int r, int g, int b, int a) {
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int red(int argb) {
        return (argb >> 16) & 0xFF;
    }

    public static int green(int argb) {
        return (argb >> 8) & 0xFF;
    }

    public static int blue(int argb) {
        return argb & 0xFF;
    }

    public static int alpha(int argb) {
        return (argb >> 24) & 0xFF;
    }
}
