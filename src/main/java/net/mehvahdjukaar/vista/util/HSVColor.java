package net.mehvahdjukaar.vista.util;

/** Hue, saturation and brightness, all normalized to 0-1 (hue is turns, not degrees). */
public record HSVColor(float hue, float saturation, float brightness) {

    public RGBColor asRGB() {
        float h = (hue * 6f + 6f) % 6f;
        int sector = (int) Math.floor(h);
        float fraction = h - sector;
        float p = brightness * (1f - saturation);
        float q = brightness * (1f - saturation * fraction);
        float t = brightness * (1f - saturation * (1f - fraction));

        return switch (sector) {
            case 0 -> new RGBColor(brightness, t, p);
            case 1 -> new RGBColor(q, brightness, p);
            case 2 -> new RGBColor(p, brightness, t);
            case 3 -> new RGBColor(p, q, brightness);
            case 4 -> new RGBColor(t, p, brightness);
            default -> new RGBColor(brightness, p, q);
        };
    }

    public HSVColor withHue(float newHue) {
        return new HSVColor(newHue, saturation, brightness);
    }

    public HSVColor withSaturation(float newSaturation) {
        return new HSVColor(hue, newSaturation, brightness);
    }
}
