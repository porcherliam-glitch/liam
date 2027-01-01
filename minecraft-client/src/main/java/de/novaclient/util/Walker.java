package de.novaclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

/** Presses the movement keys for modules that walk by themselves. Read by the mixin of the keyboard. */
public final class Walker {
	private static Input wanted;

	private Walker() {
	}

	public static void press(boolean forward, boolean backward, boolean left, boolean right, boolean jump, boolean sneak, boolean sprint) {
		wanted = new Input(forward, backward, left, right, jump, sneak, sprint);
	}

	/** The keys for this tick, or null. Forgets them. */
	public static Input take() {
		Input now = wanted;
		wanted = null;
		return now;
	}

	/** Walks towards a place, jumps over steps and swims up. Returns true when it is reached. */
	public static boolean towards(Minecraft client, Vec3 place, double close, boolean sprint) {
		LocalPlayer player = client.player;
		double dx = place.x - player.getX();
		double dz = place.z - player.getZ();
		if (dx * dx + dz * dz < close * close) {
			return true;
		}
		float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
		player.setYRot(player.getYRot() + Mth.wrapDegrees(yaw - player.getYRot()) * 0.5F);
		boolean turned = Math.abs(Mth.wrapDegrees(yaw - player.getYRot())) < 35;
		boolean jump = player.onGround() && player.horizontalCollision || player.isInWater();
		press(turned, false, false, false, jump, false, sprint);
		return false;
	}
}
