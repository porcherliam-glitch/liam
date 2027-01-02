package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

public final class ZoomModule extends Module {
	private final NumberSetting strength = number("strength", "Stärke", 4, 1.5, 30, 0.5);
	private final NumberSetting speed = number("speed", "Tempo beim Heranzoomen", 12, 2, 40, 1);
	private final BoolSetting wheel = bool("wheel", "Mausrad ändert die Stärke", true);
	private final BoolSetting mouse = bool("mouse", "Maus wird langsamer", true);
	private final BoolSetting film = bool("film", "Weiche Kamera wie im Film", false);
	private final BoolSetting toggle = bool("toggle", "Taste nur antippen statt halten", false);
	private float wheelFactor = 1;
	private float current = 1;
	private boolean zooming;
	private boolean wasHeld;
	private boolean smoothBefore;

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
		boolean held = isKeyHeld(client);
		boolean now = toggle.on() ? held && !wasHeld ? !zooming : zooming && isEnabled() : held;
		wasHeld = held;
		if (now != zooming) {
			zooming = now;
			wheelFactor = 1;
			if (film.on() || !now) {
				if (now) {
					smoothBefore = client.options.smoothCamera;
				}
				client.options.smoothCamera = now || smoothBefore && film.on();
			}
		}
	}

	public boolean isZooming() {
		return zooming;
	}

	/** Called by the mouse mixin. Returns true if the wheel was used. */
	public boolean onScroll(double amount) {
		if (!zooming || !wheel.on() || amount == 0) {
			return false;
		}
		wheelFactor = Mth.clamp(wheelFactor * (amount > 0 ? 1.18F : 1 / 1.18F), 1.2F / strength.asFloat(), 60 / strength.asFloat());
		return true;
	}

	/** Called for every picture. */
	public void frame(float seconds) {
		float target = zooming ? 1 / Math.max(1.1F, strength.asFloat() * wheelFactor) : 1;
		current += (target - current) * (1 - (float) Math.exp(-seconds * speed.asFloat()));
		if (Math.abs(current - target) < 0.0005F) {
			current = target;
		}
	}

	/** Multiplier for the field of view, 1 when not zooming. */
	public float factor() {
		return current;
	}

	/** Multiplier for the speed of the mouse. */
	public float mouseFactor() {
		return mouse.on() ? current : 1;
	}
}
