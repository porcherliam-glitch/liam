package de.novaclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * Moves the player for modules, in any direction and independent of where the camera looks. Read by the mixin of
 * the keyboard.
 */
public final class Walker {
	private record Order(Vec3 direction, boolean jump, boolean sneak, boolean sprint) {
	}

	private static Order order;

	private Walker() {
	}

	/** @param direction in the world; its length is the speed from 0 to 1 */
	public static void move(Vec3 direction, boolean jump, boolean sneak, boolean sprint) {
		order = new Order(direction, jump, sneak, sprint);
	}

	/** Straight to a place. Returns true if it is closer than wanted. */
	public static boolean towards(Minecraft client, Vec3 place, double close, boolean sprint) {
		LocalPlayer player = client.player;
		Vec3 way = new Vec3(place.x - player.getX(), 0, place.z - player.getZ());
		if (way.length() < close) {
			return true;
		}
		move(way.normalize(), player.onGround() && player.horizontalCollision || player.isInWater(), false, sprint);
		return false;
	}

	/** Forward, as with the key. */
	public static void forward(LocalPlayer player, boolean jump, boolean sprint) {
		double yaw = Math.toRadians(player.getYRot());
		move(new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), jump, false, sprint);
	}

	public static boolean isMoving() {
		return order != null;
	}

	/** Keys of this tick, or null. */
	public static Input keys(LocalPlayer player) {
		if (order == null) {
			return null;
		}
		Vec2 vector = vector(player);
		return new Input(vector.y > 0.3F, vector.y < -0.3F, vector.x > 0.3F, vector.x < -0.3F, order.jump, order.sneak, order.sprint);
	}

	/** Left and forward share of the movement, seen from the view of the player. */
	public static Vec2 vector(LocalPlayer player) {
		double yaw = Math.toRadians(player.getYRot());
		double ahead = -Math.sin(yaw) * order.direction.x + Math.cos(yaw) * order.direction.z;
		double left = Math.cos(yaw) * order.direction.x + Math.sin(yaw) * order.direction.z;
		return new Vec2((float) left, (float) ahead);
	}

	public static void done() {
		order = null;
	}
}
