package net.mehvahdjukaar.vista.client.textures;

import com.google.common.base.Suppliers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class CassetteTexturesManager extends SimplePreparableReloadListener<Map<Identifier, Identifier>> {
    public static final CassetteTexturesManager INSTANCE = new CassetteTexturesManager("textures/cassette_tape");

    private final String directory;
    private final Map<Identifier, Supplier<AnimatedStripTexture>> knowAnimations = new HashMap<>();

    protected CassetteTexturesManager(String directory) {
        this.directory = directory;
    }

    @Override
    protected Map<Identifier, Identifier> prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        //close all
        for (var texture : knowAnimations.entrySet()) {
            Minecraft.getInstance().getTextureManager().release(makeManagerKey(texture.getKey()));
        }

        Map<Identifier, Identifier> map = new HashMap<>();
        FileToIdConverter fileToIdConverter = new FileToIdConverter(directory, ".gif");

        for (Map.Entry<Identifier, Resource> entry : fileToIdConverter.listMatchingResources(resourceManager).entrySet()) {
            Identifier resourceLocation = entry.getKey();
            Identifier resourceLocation2 = fileToIdConverter.fileToId(resourceLocation);
            map.put(resourceLocation2, resourceLocation);
        }

        fileToIdConverter = new FileToIdConverter(directory, ".png");
        for (Map.Entry<Identifier, Resource> entry : fileToIdConverter.listMatchingResources(resourceManager).entrySet()) {
            Identifier resourceLocation = entry.getKey();
            Identifier resourceLocation2 = fileToIdConverter.fileToId(resourceLocation);
            map.put(resourceLocation2, resourceLocation);
        }
        return map;
    }

    private @NotNull Identifier makeManagerKey(Identifier id) {
        return id.withPrefix(this.directory + "/");
    }

    @Override
    protected void apply(Map<Identifier, Identifier> object, ResourceManager resourceManager, ProfilerFiller profiler) {
        TextureManager manager = Minecraft.getInstance().getTextureManager();
        for (var entry : object.entrySet()) {
            Identifier id = entry.getKey();
            Identifier resLoc = entry.getValue();
            try {
                knowAnimations.put(
                        id, Suppliers.memoize(() -> {
                            AnimatedStripTexture texture = new AnimatedStripTexture(resLoc);
                            //26.1 needs the alpha channel used by `apply` and not a plain register: register only
                            //stores the texture, registerAndLoad reads and uploads its contents so it gets a view
                            manager.registerAndLoad(makeManagerKey(id), texture);
                            return texture;
                        })
                );

            } catch (Exception e) {
                throw new RuntimeException("Failed to load gif animation: " + resLoc, e);
            }
        }
    }

    @Nullable
    public AnimatedStripTexture getAnimatedTexture(Identifier id) {
        return knowAnimations.getOrDefault(id, () -> null).get();
    }

}

