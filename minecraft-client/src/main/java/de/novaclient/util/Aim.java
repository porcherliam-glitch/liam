package de.novaclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Turns the view smoothly. Modules say once per tick where to look; the camera moves in every picture, so it looks
 * the same with 30 and with 300 pictures per second. The mouse keeps working all the time.
 */
public final class Aim {
	/** A place that may move between two ticks. */
	@FunctionalInterface
	public interface Point {
		Vec3 at(float partialTick);
	}

	/** Who wins if several modules want to look somewhere: higher numbers. */
	public static final int WALK = 0;
	public static final int WORK = 1;
	public static final int FIGHT = 2;

	private static Point point;
	private static int priority = -1;
	private static float speed;
	private static int keep;
	private static float error = 180;
	/** Where the place was in the picture before, to move along with it. */
	private static float lastYaw = Float.NaN;
	private static float lastPitch;
	/** The view after the last picture; what changed since then was the hand. */
	private static float leftYaw = Float.NaN;
	private static float leftPitch;
	private static float hand;

	private Aim() {
	}

	/**
	 * Looks at a place until the next tick.
	 *
	 * @param turnSpeed from 1 (very slow) to 100 (at once)
	 */
	public static void at(int newPriority, Point place, float turnSpeed) {
		if (keep > 0 && newPriority < priority) {
			return;
		}
		point = place;
		priority = newPriority;
		speed = turnSpeed;
		keep = 2;
	}

	public static void at(int newPriority, Vec3 place, float turnSpeed) {
		at(newPriority, partialTick -> place, turnSpeed);
	}

	/** Called at the start of every tick, before the modules. */
	public static void tick() {
		if (keep > 0 && --keep == 0) {
			stop();
		}
	}

	public static void stop() {
		lastYaw = Float.NaN;
		point = null;
		priority = -1;
		keep = 0;
		error = 180;
	}

	public static boolean isActive() {
		return point != null;
	}

	/** Degrees between the view and the wanted place. */
	public static float error() {
		return error;
	}

	/** Degrees per second by which you move the mouse yourself. */
	public static float hand() {
		return hand;
	}

	/** Called for every picture before the camera is placed. */
	public static void frame(Minecraft client, float partialTick, float seconds) {
		LocalPlayer player = client.player;
		if (player != null) {
			if (!Float.isNaN(leftYaw) && seconds > 0) {
				float moved = Math.abs(Mth.wrapDegrees(player.getYRot() - leftYaw)) + Math.abs(player.getXRot() - leftPitch);
				hand += (moved / seconds - hand) * Math.min(1, seconds * 12);
			}
			turnTo(client, player, partialTick, seconds);
			leftYaw = player.getYRot();
			leftPitch = player.getXRot();
		} else {
			leftYaw = Float.NaN;
			hand = 0;
		}
	}

	private static void turnTo(Minecraft client, LocalPlayer player, float partialTick, float seconds) {
		if (point == null || client.screen != null || client.isPaused()) {
			return;
		}
		float[] wanted = angles(player.getEyePosition(partialTick), point.at(partialTick));
		if (priority == FIGHT && !Float.isNaN(lastYaw)) {
			// Somebody who runs around you is followed at his own speed; only what is left is turned softly.
			float side = Mth.wrapDegrees(wanted[0] - lastYaw);
			float height = wanted[1] - lastPitch;
			if (Math.abs(side) < 25 && Math.abs(height) < 25) {
				float follow = Math.min(1, 0.35F + speed * 0.011F);
				turn(player, side * follow, height * follow);
			}
		}
		lastYaw = wanted[0];
		lastPitch = wanted[1];
		float yaw = Mth.wrapDegrees(wanted[0] - player.getYRot());
		float pitch = wanted[1] - player.getXRot();
		error = (float) Math.sqrt(yaw * yaw + pitch * pitch);
		if (speed >= 100) {
			turn(player, yaw, pitch);
			error = 0;
			return;
		}
		// Most of the way quickly and the rest softly, but never faster than the limit.
		float share = 1 - (float) Math.exp(-seconds * (2 + speed * 0.28F));
		float limit = (60 + speed * 14) * seconds;
		float step = Math.min(error * share, limit);
		if (error > 1.0E-3F) {
			turn(player, yaw * step / error, pitch * step / error);
			error -= step;
		}
	}

	/** Like the mouse: moves also the old angles, so that nothing swings back. */
	private static void turn(LocalPlayer player, float yaw, float pitch) {
		player.setYRot(player.getYRot() + yaw);
		player.setXRot(Mth.clamp(player.getXRot() + pitch, -90, 90));
		player.yRotO += yaw;
		player.xRotO = Mth.clamp(player.xRotO + pitch, -90, 90);
	}

	/** Yaw and pitch from one place to another. */
	public static float[] angles(Vec3 from, Vec3 to) {
		double dx = to.x - from.x;
		double dy = to.y - from.y;
		double dz = to.z - from.z;
		return new float[] {(float) Math.toDegrees(Math.atan2(dz, dx)) - 90, (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))};
	}

	/** Degrees between the view and a place right now. */
	public static float angleTo(LocalPlayer player, Vec3 place) {
		float[] wanted = angles(player.getEyePosition(), place);
		float yaw = Mth.wrapDegrees(wanted[0] - player.getYRot());
		float pitch = wanted[1] - player.getXRot();
		return (float) Math.sqrt(yaw * yaw + pitch * pitch);
	}
}
