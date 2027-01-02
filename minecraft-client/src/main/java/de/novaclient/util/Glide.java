package de.novaclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Keeps a flight from ending in a wall. */
public final class Glide {
	private Glide() {
	}

	/**
	 * Slows down and pulls up if something solid is close ahead.
	 *
	 * @param seconds how far to look ahead
	 */
	public static Vec3 safe(Minecraft client, Vec3 movement, double seconds) {
		double way = movement.length() * 20 * seconds;
		if (movement.horizontalDistance() < 0.2) {
			return movement;
		}
		Vec3 from = client.player.position().add(0, 0.3, 0);
		HitResult hit = client.level.clip(new ClipContext(from, from.add(movement.normalize().scale(way)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, client.player));
		if (hit.getType() == HitResult.Type.MISS) {
			return movement;
		}
		double free = hit.getLocation().distanceTo(from) / way;
		double slow = 0.25 + 0.75 * free;
		return new Vec3(movement.x * slow, Math.max(movement.y, 0.45 * (1 - free)), movement.z * slow);
	}
}
