package net.mehvahdjukaar.vista.client.renderer;

import net.minecraft.client.Camera;

/**
 * A camera that is not the player's: the level renderer draws a television or
 * mirror view through it. This is a plain object with no world state, so it can
 * be pooled and reused every frame.
 */
public class DummyCamera extends Camera {
}
