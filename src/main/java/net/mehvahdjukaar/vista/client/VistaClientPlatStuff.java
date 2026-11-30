package net.mehvahdjukaar.vista.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mehvahdjukaar.vista.client.platform.VistaClientPlatStuffImpl;
import net.mehvahdjukaar.vista.client.web.audio.FFmpegAudioTrack;
import net.mehvahdjukaar.vista.client.web.audio.TvSpeakerSoundInstance;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Platform hooks, client side. See {@link VistaPlatStuff} for why this is a
 * thin delegate now that there is a single module.
 */
public class VistaClientPlatStuff {

    public static void dispatchRenderStageAfterLevel(Minecraft mc, PoseStack poseStack, Camera camera,
                                                     Matrix4f modelViewMatrix, Matrix4f projMatrix) {
        VistaClientPlatStuffImpl.dispatchRenderStageAfterLevel(mc, poseStack, camera, modelViewMatrix, projMatrix);
    }

    public static TvSpeakerSoundInstance createTvSpeakerSound(FFmpegAudioTrack track, Vec3 pos, double startSeconds) {
        return VistaClientPlatStuffImpl.createTvSpeakerSound(track, pos, startSeconds);
    }
}
