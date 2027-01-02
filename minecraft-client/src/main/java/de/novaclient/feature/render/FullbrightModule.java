package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;

public final class FullbrightModule extends Module {
	private final NumberSetting strength = number("strength", "Helligkeit (%)", 100, 5, 100, 5);
	private final NumberSetting speed = number("speed", "Weicher Übergang (%)", 60, 5, 100, 5);
	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur wo es dunkel ist", "Nur in Höhlen");
	private float current;

	public FullbrightModule() {
		super("fullbright", "Fullbright", Category.RENDER, "Macht Nacht und Höhlen hell, auf Wunsch nur dort, wo es dunkel ist.");
	}

	@Override
	public void alwaysTick(Minecraft client) {
		float target = isEnabled() ? wanted(client) : 0;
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

	/** How dark it is around you, from 0 to 1. */
	private float wanted(Minecraft client) {
		if (when.index() == 0 || client.player == null || client.level == null) {
			return 1;
		}
		BlockPos eyes = BlockPos.containing(client.player.getEyePosition());
		int lamp = client.level.getBrightness(LightLayer.BLOCK, eyes);
		int sky = client.level.getBrightness(LightLayer.SKY, eyes);
		if (when.index() == 2) {
			return sky < 4 ? 1 : 0;
		}
		int light = Math.max(lamp, sky - client.level.getSkyDarken());
		return Mth.clamp((11 - light) / 8F, 0, 1);
	}
}
