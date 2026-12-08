package net.mehvahdjukaar.moonlight.api.client.texture_renderer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.GpuFormat;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.function.Supplier;

/** DynamicTexture with real mip levels, generated on the cpu at each upload. Read it with a mipmapping sampler. */
public class MipmappedDynamicTexture extends DynamicTexture {

    private static final int USAGE = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING;
    private static final Identifier DUMMY_NAME = Identifier.withDefaultNamespace("dynamic");

    private final int mipLevels;

    public MipmappedDynamicTexture(Supplier<String> label, int width, int height, boolean clear, int maxMipLevel) {
        super(label, width, height, clear);
        // 26.2's CommandEncoder.writeToTexture no longer takes a mip level, so dynamic textures stay single level
        this.mipLevels = 1;

        GpuDevice device = RenderSystem.getDevice();
        this.texture.close();
        this.textureView.close();
        this.texture = device.createTexture(label, USAGE, GpuFormat.RGBA8_UNORM, width, height, 1, this.mipLevels);
        this.sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT,
                FilterMode.NEAREST, FilterMode.NEAREST, true);
        this.textureView = device.createTextureView(this.texture);
    }

    @Override
    public void upload() {
        NativeImage pixels = this.getPixels();
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture, pixels);
    }
}
