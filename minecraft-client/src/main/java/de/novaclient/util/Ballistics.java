package de.novaclient.util;

import net.minecraft.world.phys.Vec3;

/** How things fly that are thrown or shot. */
public final class Ballistics {
	private static final double DRAG = 0.99;

	private Ballistics() {
	}

	/** Ticks until something has flown so far. */
	public static double ticks(double distance, double speed) {
		double left = 1 - distance * (1 - DRAG) / Math.max(0.1, speed);
		return left <= 0.02 ? 200 : Math.log(left) / Math.log(DRAG);
	}

	/** How deep it falls in that time. */
	public static double drop(double ticks, double gravity) {
		double lost = 1 - DRAG;
		return gravity / lost * (ticks - (1 - Math.pow(DRAG, ticks)) / lost);
	}

	/** The place to aim at so that a shot hits somebody who keeps running. */
	public static Vec3 lead(Vec3 from, Vec3 target, Vec3 movement, double speed, double gravity) {
		Vec3 at = target;
		double time = 0;
		for (int i = 0; i < 3; i++) {
			time = ticks(from.distanceTo(at), speed);
			at = target.add(movement.x * time, 0, movement.z * time);
		}
		return at.add(0, drop(time, gravity), 0);
	}
}
