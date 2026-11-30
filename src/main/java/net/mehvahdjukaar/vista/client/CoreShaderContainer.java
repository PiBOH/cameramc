package net.mehvahdjukaar.vista.client;

import net.minecraft.client.renderer.ShaderInstance;

import java.util.function.Supplier;

/**
 * Holds the shader a render type must use.
 *
 * <p>Vanilla core shaders are reached through a {@code GameRenderer} getter, so
 * the common case costs nothing: the supplier is called on demand. A custom
 * shader can be installed with {@link #assign}. In 1.21.11 a custom shader is a
 * {@code RenderPipeline}; until that port lands, loading a custom shader is not
 * attempted and the vanilla one stays in place.
 */
public class CoreShaderContainer {

    private final Supplier<ShaderInstance> vanilla;
    private ShaderInstance override;

    public CoreShaderContainer(Supplier<ShaderInstance> vanilla) {
        this.vanilla = vanilla;
    }

    /** Called when a custom shader finishes loading. */
    public void assign(ShaderInstance shader) {
        this.override = shader;
    }

    public ShaderInstance get() {
        return override != null ? override : vanilla.get();
    }

    public boolean isOverridden() {
        return override != null;
    }
}
