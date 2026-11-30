package net.mehvahdjukaar.vista.util;

/**
 * Axis aligned rectangle with a top-left origin, in whatever units the caller
 * uses (virtual texture pixels in practice).
 */
public record Rect2D(double x, double y, double width, double height) {

    public static Rect2D of(Vec2i size) {
        return new Rect2D(0, 0, size.x(), size.y());
    }

    public double right() {
        return x + width;
    }

    public double bottom() {
        return y + height;
    }

    public double centerX() {
        return x + width / 2.0;
    }

    public double centerY() {
        return y + height / 2.0;
    }

    public double area() {
        return width * height;
    }

    public boolean contains(double px, double py) {
        return px >= x && px <= right() && py >= y && py <= bottom();
    }

    public Rect2D offset(double dx, double dy) {
        return new Rect2D(x + dx, y + dy, width, height);
    }

    public Rect2D shrink(double amount) {
        return new Rect2D(x + amount, y + amount, width - 2 * amount, height - 2 * amount);
    }

    public Rect2D fitInside(Rect2D bounds) {
        double scale = Math.min(bounds.width / width, bounds.height / height);
        double w = width * scale;
        double h = height * scale;
        return new Rect2D(bounds.centerX() - w / 2, bounds.centerY() - h / 2, w, h);
    }
}
