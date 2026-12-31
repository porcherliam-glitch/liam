package de.liamclient.feature;

import de.liamclient.module.Module;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Zooms in while the zoom key is held. The camera mixin reads {@link #factor}. */
public final class ZoomModule extends Module {
	private static final float ZOOMED = 0.25F;
	private static final float SPEED = 0.6F;

	private final KeyMapping key;
	private float previous = 1.0F;
	private float current = 1.0F;

	public ZoomModule(KeyMapping key) {
		super("zoom", "Zoom", true);
		this.key = key;
	}

	public KeyMapping key() {
		return key;
	}

	@Override
	public void tick(Minecraft client) {
		boolean zooming = isEnabled() && client.screen == null && key.isDown();
		previous = current;
		current += ((zooming ? ZOOMED : 1.0F) - current) * SPEED;
		if (Math.abs(current - 1.0F) < 0.001F) {
			current = 1.0F;
		}
	}

	/** Multiplier for the field of view and the mouse speed, 1 when not zooming. */
	public float factor(float partialTick) {
		return previous + (current - previous) * partialTick;
	}
}
