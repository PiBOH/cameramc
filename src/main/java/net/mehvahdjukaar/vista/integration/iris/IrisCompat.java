package net.mehvahdjukaar.vista.integration.iris;

/**
 * Iris compatibility hook.
 *
 * <p>Iris is not a dependency of this tree, so every query answers "not Iris"
 * and every hook does nothing. The call sites stay, which is what makes this
 * re-addable as a single class once the integration is ported.
 */
public final class IrisCompat {

    private IrisCompat() {
    }

    public static boolean isIrisRenderingLevel() {
        return false;
    }

    public static void setIrisRenderingLevel(boolean value) {
    }

    public static boolean isRenderingShadowPass() {
        return false;
    }

    public static boolean feedHasShaderPack() {
        return false;
    }

    public static void onFeedCanvasBound(Object canvas) {
    }
}
