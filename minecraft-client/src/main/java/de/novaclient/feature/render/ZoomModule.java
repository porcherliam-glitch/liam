package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Zooms in while the zoom key is held. The camera mixin reads {@link #factor}. */
public final class ZoomModule extends Module {
	private static final float SPEED = 0.6F;

	private final NumberSetting strength = number("strength", "Stärke", 4, 2, 10, 1);
	private float previous = 1.0F;
	private float current = 1.0F;

	public ZoomModule() {
		super("zoom", "Zoom", Category.RENDER, "Taste halten, um heranzuzoomen.");
		defaults(true, GLFW.GLFW_KEY_C);
	}

	@Override
	public boolean worksWhileHeld() {
		return true;
	}

	@Override
	public void alwaysTick(Minecraft client) {
		boolean zooming = isKeyHeld(client);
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
