package net.mehvahdjukaar.vista.util;

/** A color stored as three 0-1 channel values. */
public record RGBColor(float red, float green, float blue) {

    public RGBColor(int argb) {
        this(ColorUtils.red(argb) / 255f, ColorUtils.green(argb) / 255f, ColorUtils.blue(argb) / 255f);
    }

    public int toARGB(int alpha) {
        return ColorUtils.pack((int) (red * 255), (int) (green * 255), (int) (blue * 255), alpha);
    }

    public int toARGB() {
        return toARGB(255);
    }

    /** Relative luminance, the Y component of CIE XYZ. */
    public float asXYZ() {
        return 0.2126f * red + 0.7152f * green + 0.0722f * blue;
    }

    public HSVColor asHSV() {
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float delta = max - min;

        float hue;
        if (delta < 1.0E-6f) {
            hue = 0;
        } else if (max == red) {
            hue = ((green - blue) / delta) % 6f;
        } else if (max == green) {
            hue = (blue - red) / delta + 2f;
        } else {
            hue = (red - green) / delta + 4f;
        }
        hue = (hue / 6f + 1f) % 1f;

        float saturation = max < 1.0E-6f ? 0 : delta / max;
        return new HSVColor(hue, saturation, max);
    }

    public RGBColor multiply(float factor) {
        return new RGBColor(red * factor, green * factor, blue * factor);
    }
}
