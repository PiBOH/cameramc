package net.mehvahdjukaar.vista.client.textures.perspective;

import net.mehvahdjukaar.moonlight.api.client.texture_renderer.RenderableDynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

public abstract class PerspectiveTexture extends RenderableDynamicTexture {

    private static final Consumer<RenderableDynamicTexture> REFRESH_DISPATCH =
            t -> ((PerspectiveTexture) t).refresh();

    /**
     * Textures whose tick TextureManager deferred, so the second view can register what it finds.
     * Weak, because a dynamic texture can leave Moonlight's cache without being closed.
     */
    private static final Set<PerspectiveTexture> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());

    private final UUID associatedUUID;

    protected PerspectiveTexture(Identifier res, int width, int height, UUID id) {
        super(res, width, height, REFRESH_DISPATCH);
        this.associatedUUID = id;
        ACTIVE.add(this);
    }

    protected abstract void refresh();

    /**
     * TextureManager ticks its textures while it iterates them. Drawing a second view of the level
     * can register another dynamic texture for what that view finds (a mirror, another feed, a
     * cassette strip), and registering inside the iteration throws
     * ConcurrentModificationException. The draw happens at the end of the tick instead, when the
     * manager's map is stable, through {@link #tickAll()}.
     */
    @Override
    public final void tick() {
    }

    public static void tickAll() {
        if (ACTIVE.isEmpty()) return;
        for (PerspectiveTexture texture : List.copyOf(ACTIVE)) {
            if (texture.isClosed()) {
                ACTIVE.remove(texture);
            } else {
                texture.drawNow();
            }
        }
    }

    protected void drawNow() {
        super.tick();
    }

    @Override
    public void close() {
        ACTIVE.remove(this);
        super.close();
    }

    public void applyPostChain() {
    }

    public UUID getAssociatedUUID() {
        return associatedUUID;
    }
}
