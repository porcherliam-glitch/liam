package de.liamclient.visual;

import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.setting.NumberSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Zooms in while the zoom key is held. The camera mixin reads {@link #factor}. */
public final class ZoomModule extends Module {
	private static final float SPEED = 0.6F;

	private final NumberSetting strength = number("strength", "Stärke", 4, 2, 10, 1);
	private KeyMapping holdKey;
	private float previous = 1.0F;
	private float current = 1.0F;

	public ZoomModule() {
		super("zoom", "Zoom", Category.VISUAL, "Heranzoomen (Taste C halten).");
	}

	@Override
	public boolean listed() {
		return false;
	}

	public void bind(KeyMapping key) {
		holdKey = key;
	}

	@Override
	public void alwaysTick(Minecraft client) {
		boolean zooming = isEnabled() && client.screen == null && holdKey.isDown();
		previous = current;
		current += ((zooming ? 1.0F / strength.asFloat() : 1.0F) - current) * SPEED;
		if (Math.abs(current - 1.0F) < 0.001F) {
			current = 1.0F;
		}
	}

	/** Multiplier for the field of view and the mouse speed, 1 when not zooming. */
	public float factor(float partialTick) {
		return previous + (current - previous) * partialTick;
	}
}
