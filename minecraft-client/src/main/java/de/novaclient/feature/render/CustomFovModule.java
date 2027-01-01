package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;

public final class CustomFovModule extends Module {
	private final NumberSetting fov = number("fov", "Sichtfeld der Welt", 100, 30, 150, 1);
	private final NumberSetting hand = number("hand", "Sichtfeld der Hand", 70, 30, 150, 1);
	private final BoolSetting steady = bool("steady", "Beim Sprinten nicht ändern", true);

	public CustomFovModule() {
		super("custom_fov", "Custom FOV", Category.RENDER, "Eigenes Sichtfeld für Welt und Hand, auch über 110.");
	}

	/** @param current what the game wants, including sprinting and effects */
	public float world(float current, int option) {
		if (!isEnabled()) {
			return current;
		}
		return steady.on() ? fov.asFloat() : Math.min(170, current * fov.asFloat() / option);
	}

	public float hand(float current) {
		return isEnabled() ? hand.asFloat() : current;
	}
}
