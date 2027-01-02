package de.novaclient.util;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Looks somewhere for the server only, while your own view stays where it is. */
public final class Rotations {
	private static boolean active;
	private static float yaw;
	private static float pitch;

	private Rotations() {
	}

	/** Used for the position that is sent in this tick. */
	public static void look(float newYaw, float newPitch) {
		active = true;
		yaw = newYaw;
		pitch = Mth.clamp(newPitch, -90, 90);
	}

	/** Tells the server at once, for an attack that follows directly. */
	public static void send(LocalPlayer player, float newYaw, float newPitch) {
		look(newYaw, newPitch);
		player.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, player.onGround(), player.horizontalCollision));
	}

	// For the mixin of the player

	public static boolean isActive() {
		return active;
	}

	public static float yaw() {
		return yaw;
	}

	public static float pitch() {
		return pitch;
	}

	public static void sent() {
		active = false;
	}

	/** Yaw and pitch from the eyes to a place. */
	public static float[] to(LocalPlayer player, Vec3 place) {
		Vec3 eyes = player.getEyePosition();
		double dx = place.x - eyes.x;
		double dy = place.y - eyes.y;
		double dz = place.z - eyes.z;
		return new float[] {(float) Math.toDegrees(Math.atan2(dz, dx)) - 90, (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))};
	}

	/** The angle to throw something so that it lands at a place, or null if it is too far away. */
	public static float[] toThrow(LocalPlayer player, Vec3 place, double speed, double gravity) {
		float[] direct = to(player, place);
		float best = Float.NaN;
		double bestMiss = 1.2;
		for (float test = direct[1] + 2; test > -60; test -= 0.5F) {
			double miss = miss(player.getEyePosition().subtract(0, 0.1, 0), direct[0], test, speed, gravity, place);
			if (miss < bestMiss) {
				bestMiss = miss;
				best = test;
			} else if (!Float.isNaN(best) && miss > bestMiss + 1) {
				break;
			}
		}
		return Float.isNaN(best) ? null : new float[] {direct[0], best};
	}

	private static double miss(Vec3 from, float yaw, float pitch, double speed, double gravity, Vec3 place) {
		Vec3 position = from;
		Vec3 velocity = Vec3.directionFromRotation(pitch, yaw).scale(speed);
		double best = Double.MAX_VALUE;
		for (int i = 0; i < 100; i++) {
			position = position.add(velocity);
			velocity = velocity.scale(0.99).subtract(0, gravity, 0);
			best = Math.min(best, position.distanceTo(place));
			if (position.y < place.y - 5 && velocity.y < 0) {
				break;
			}
		}
		return best;
	}
}
