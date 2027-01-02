package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.util.Aim;
import de.novaclient.util.Rotations;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class CustomRotationsModule extends Module {
	private final ModeSetting view = mode("view", "Drehen", "Nur für den Server", "Sichtbar und weich");
	private final RangeSetting speed = range("speed", "Höchstens (Grad pro Tick)", 45, 70, 5, 180, 5);
	private final NumberSetting soft = number("soft", "Am Ende langsamer werden (%)", 30, 0, 90, 5);
	private final NumberSetting shake = number("shake", "Zittern (Grad)", 0.5, 0, 3, 0.1);
	private final BoolSetting body = bool("body", "An der eigenen Figur zeigen (F5)", true);
	private float lastYaw;
	private float lastPitch;
	private int lastTick;

	public CustomRotationsModule() {
		super("custom_rotations", "Custom Rotations", Category.COMBAT, "Bestimmt, wie Aura und andere Module sich zu Zielen drehen.");
	}

	/** Turns to a target for the server, at once if this module is off. Returns true when looking at it. */
	public boolean turn(LocalPlayer player, float yaw, float pitch) {
		if (!isEnabled()) {
			Rotations.look(yaw, pitch);
			return true;
		}
		if (view.index() == 1) {
			Aim.at(Aim.FIGHT, player.getEyePosition().add(Vec3.directionFromRotation(pitch, yaw).scale(6)), (float) Math.min(99, speed.high() * 0.9));
			return Aim.angleTo(player, player.getEyePosition().add(Vec3.directionFromRotation(pitch, yaw).scale(6))) < 14;
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		// After a pause the turn starts again at the real view.
		if (player.tickCount - lastTick > 2 || player.tickCount < lastTick) {
			lastYaw = player.getYRot();
			lastPitch = player.getXRot();
		}
		lastTick = player.tickCount;
		float max = (float) speed.random();
		float share = 1 - soft.asFloat() / 100;
		float turn = Mth.wrapDegrees(yaw - lastYaw);
		float nod = pitch - lastPitch;
		lastYaw += Mth.clamp(Math.abs(turn) < 4 ? turn : turn * share, -max, max) + (float) random.nextGaussian() * shake.asFloat();
		lastPitch = Mth.clamp(lastPitch + Mth.clamp(Math.abs(nod) < 4 ? nod : nod * share, -max, max) + (float) random.nextGaussian() * shake.asFloat(), -90, 90);
		Rotations.look(lastYaw, lastPitch);
		if (body.on()) {
			player.yHeadRot = lastYaw;
			player.yBodyRot = lastYaw;
		}
		return Math.abs(Mth.wrapDegrees(yaw - lastYaw)) < 12 && Math.abs(pitch - lastPitch) < 12;
	}
}
