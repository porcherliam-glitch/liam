package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Rotations;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** How other modules turn towards their targets. */
public final class CustomRotationsModule extends Module {
	private final ModeSetting view = mode("view", "Drehen", "Nur für den Server", "Sichtbar");
	private final NumberSetting speed = number("speed", "Höchstens (Grad pro Tick)", 60, 5, 180, 5);
	private final NumberSetting shake = number("shake", "Zittern (Grad)", 0.5, 0, 3, 0.1);

	private float lastYaw;
	private float lastPitch;

	public CustomRotationsModule() {
		super("custom_rotations", "Custom Rotations", Category.COMBAT, "Bestimmt, wie Aura und andere Module sich zu Zielen drehen.");
	}

	/** Turns to a target, all at once if this module is off. */
	public void turn(LocalPlayer player, float yaw, float pitch) {
		if (!isEnabled()) {
			player.setYRot(yaw);
			player.setXRot(pitch);
			return;
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		float max = speed.asFloat();
		float fromYaw = view.index() == 0 ? lastYaw : player.getYRot();
		float fromPitch = view.index() == 0 ? lastPitch : player.getXRot();
		lastYaw = fromYaw + Mth.clamp(Mth.wrapDegrees(yaw - fromYaw), -max, max) + (float) random.nextGaussian() * shake.asFloat();
		lastPitch = Mth.clamp(fromPitch + Mth.clamp(pitch - fromPitch, -max, max) + (float) random.nextGaussian() * shake.asFloat(), -90, 90);
		if (view.index() == 0) {
			Rotations.look(lastYaw, lastPitch);
		} else {
			player.setYRot(lastYaw);
			player.setXRot(lastPitch);
		}
	}
}
