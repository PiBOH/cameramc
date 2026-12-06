package net.mehvahdjukaar.vista.client.ui;

import net.mehvahdjukaar.moonlight.api.client.gui.ConfigScreenExtensions;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.client.textures.AnimationStripData;
import net.mehvahdjukaar.vista.client.textures.AnimatedStripTexture;
import net.mehvahdjukaar.vista.client.textures.CassetteTexturesManager;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 26.1 screens only submit 2D draws, so the old tilted block model is a flat television preview:
 * a body rectangle with the current channel frame playing inside its screen.
 */
public class TvShowcaseWidget extends AbstractWidget {

    public static final ConfigScreenExtensions.Showcase INSTANCE = new ConfigScreenExtensions.Showcase() {
        @Override
        public AbstractWidget create(String modId, int x, int y, int width, int maxHeight) {
            return new TvShowcaseWidget(x, y, width, maxHeight);
        }

        @Override
        public boolean replacesCarousel() {
            return false;
        }
    };

    private static final List<Identifier> CHANNELS = List.of(
            VistaMod.res("block_wave"),
            VistaModClient.BARS_SCREEN,
            VistaMod.res("bounce"),
            VistaModClient.SMILE_SCREEN);

    private static final int MIN_CHANNEL_TICKS = 9 * 20;
    private static final int MAX_CHANNEL_TICKS = 18 * 20;
    private static final int MIN_STATIC_TICKS = 12;
    private static final int MAX_STATIC_TICKS = 22;

    private static final float BLOCK_FILL = 0.72f;
    private static final float SECONDS_PER_TICK = 0.05f;
    private static final float STATIC_VOLUME = 50f;

    private static final int TV_BODY_COLOR = 0xFF3B322C;
    private static final int TV_SCREEN_COLOR = 0xFF101010;
    private static final int TV_SCREEN_OFF_COLOR = 0xFF1A1A1A;

    private final RandomSource random = RandomSource.create();

    private int channel;
    private int channelTicksLeft;
    private int staticTicksLeft;
    private int animationTicks;
    private int clockTicks;
    private float tickTimer;
    private long lastMs = -1;
    @Nullable
    private SoundInstance staticSound;

    public TvShowcaseWidget(int x, int y, int width, int height) {
        super(x, y, width, height, Component.translatable("block.vista.television"));
        this.channel = this.random.nextInt(CHANNELS.size());
        this.channelTicksLeft = this.rollChannelTicks();
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.advance();

        int size = Math.round(Math.min(this.width, this.height) * BLOCK_FILL);
        int bx = this.getX() + (this.width - size) / 2;
        int by = this.getY() + (this.height - size) / 2;

        // tv body with the screen inset in it
        graphics.fill(bx, by, bx + size, by + size, TV_BODY_COLOR);
        int inset = Math.max(2, size / 10);
        int sx = bx + inset;
        int sy = by + inset;
        int sx1 = bx + size - inset;
        int sy1 = by + size - inset;
        graphics.fill(sx, sy, sx1, sy1, this.staticTicksLeft > 0 ? TV_SCREEN_OFF_COLOR : TV_SCREEN_COLOR);

        int sw = sx1 - sx;
        int sh = sy1 - sy;
        if (sw <= 0 || sh <= 0) return;

        Identifier frameTexture = this.staticTicksLeft > 0 ? null : CHANNELS.get(this.channel);
        AnimatedStripTexture strip = frameTexture == null
                ? null : CassetteTexturesManager.INSTANCE.getAnimatedTexture(frameTexture);
        if (strip == null) return;

        AnimationStripData data = strip.getStripData();
        int frameCount = Math.max(1, data.frameCount());
        int frame = this.staticTicksLeft > 0 ? 0 : (this.animationTicks / 2) % frameCount;

        float u0 = data.getU(0f, frame);
        float v0 = data.getV(0f, frame);
        float u1 = data.getU(1f, frame);
        float v1 = data.getV(1f, frame);
        graphics.blit(strip.getTextureLocation(), sx, sy, sw, sh, u0, v0, u1, v1);
    }

    private void advance() {
        long now = Util.getMillis();
        float dt = this.lastMs < 0 ? 0 : Math.min((now - this.lastMs) / 1000f, 0.1f); // clamp screen-reopen gaps
        this.lastMs = now;
        this.tickTimer += dt;
        while (this.tickTimer >= SECONDS_PER_TICK) {
            this.tickTimer -= SECONDS_PER_TICK;
            this.tick();
        }
    }

    private void tick() {
        this.clockTicks++;
        this.animationTicks++;
        if (this.staticTicksLeft > 0) {
            if (--this.staticTicksLeft == 0) {
                this.channel = (this.channel + 1 + this.random.nextInt(CHANNELS.size() - 1)) % CHANNELS.size();
                this.animationTicks = 0;
                this.channelTicksLeft = this.rollChannelTicks();
                this.stopStatic();
            }
        } else if (--this.channelTicksLeft <= 0) {
            this.startStatic();
        }
    }

    private void startStatic() {
        this.staticTicksLeft = Mth.nextInt(this.random, MIN_STATIC_TICKS, MAX_STATIC_TICKS);
        this.staticSound = SimpleSoundInstance.forUI(VistaMod.TV_STATIC_SOUND.get(), 1, STATIC_VOLUME);
        Minecraft.getInstance().getSoundManager().play(this.staticSound);
    }

    private void stopStatic() {
        if (this.staticSound != null) {
            Minecraft.getInstance().getSoundManager().stop(this.staticSound);
            this.staticSound = null;
        }
    }

    private int rollChannelTicks() {
        return Mth.nextInt(this.random, MIN_CHANNEL_TICKS, MAX_CHANNEL_TICKS);
    }

    @Override
    public void onClick(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if (this.staticTicksLeft == 0) {
            this.startStatic();
        }
    }

    @Override
    public void playDownSound(SoundManager handler) {
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, this.getMessage());
    }
}
