package net.mehvahdjukaar.vista.mixins;

import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.platform.VistaPlatform;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Applies a mixin only when its {@link OptionalMixin} guard is satisfied, so
 * compatibility mixins for absent mods are skipped instead of crashing.
 */
public class VistaMixinPlugin implements IMixinConfigPlugin {

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        try {
            Class<?> mixinClass = Class.forName(mixinClassName, false,
                    VistaMixinPlugin.class.getClassLoader());
            OptionalMixin guard = mixinClass.getAnnotation(OptionalMixin.class);
            if (guard == null) return true;

            for (String mod : guard.mods()) {
                if (!VistaPlatform.isModLoaded(mod)) {
                    VistaMod.LOGGER.debug("Skipping mixin {}: mod {} is not loaded", mixinClassName, mod);
                    return false;
                }
            }
            for (String className : guard.value()) {
                try {
                    Class.forName(className, false, VistaMixinPlugin.class.getClassLoader());
                } catch (ClassNotFoundException | LinkageError e) {
                    VistaMod.LOGGER.debug("Skipping mixin {}: target {} is missing", mixinClassName, className);
                    return false;
                }
            }
            return true;
        } catch (ClassNotFoundException e) {
            VistaMod.LOGGER.warn("Could not inspect mixin {}, applying it anyway", mixinClassName);
            return true;
        }
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
