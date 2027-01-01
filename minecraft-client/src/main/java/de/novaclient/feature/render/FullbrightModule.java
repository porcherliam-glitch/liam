package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class FullbrightModule extends Module {
	private final NumberSetting strength = number("strength", "Helligkeit (%)", 100, 5, 100, 5);
	private final NumberSetting speed = number("speed", "Weicher Übergang (%)", 60, 5, 100, 5);
	private float current;

	public FullbrightModule() {
		super("fullbright", "Fullbright", Category.RENDER, "Macht Nacht und Höhlen hell.");
	}

	@Override
	public void alwaysTick(Minecraft client) {
		float target = isEnabled() ? 1 : 0;
		current += (target - current) * speed.asFloat() / 100;
		if (Math.abs(target - current) < 0.01F) {
			current = target;
		}
	}

	/** Gamma of the world. */
	public float gamma(float normal) {
		if (current <= 0) {
			return normal;
		}
		float share = strength.asFloat() / 100;
		return Mth.lerp(current, normal, normal + (16 - normal) * share * share);
	}
}
