package de.novaclient.util;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Goes somewhere for a moment, only for the server, and comes back in the same tick. Keeps to what a server without
 * extra protection allows: about ten blocks for the first packet of a tick and a little more for the next ones.
 */
public final class Warp {
	/** Furthest place in a straight line, and over an obstacle. */
	public static final double STRAIGHT = 18;
	public static final double OVER = 13;

	private Warp() {
	}

	/** Places on the way, or null if the body does not fit through. */
	public static List<Vec3> way(Minecraft client, Vec3 from, Vec3 to) {
		double away = from.distanceTo(to);
		if (away <= STRAIGHT && isFree(client, from, to)) {
			return List.of(to);
		}
		if (away > OVER) {
			return null;
		}
		for (double up : new double[] {1.2, 2.5, 4, 6, 8.5}) {
			double top = Math.max(from.y, to.y) + up;
			if (top - from.y > 9) {
				break;
			}
			Vec3 first = new Vec3(from.x, top, from.z);
			Vec3 second = new Vec3(to.x, top, to.z);
			if (first.distanceTo(from) <= 9.5 && second.distanceTo(from) <= 14 && isFree(client, from, first) && isFree(client, first, second) && isFree(client, second, to)) {
				return List.of(first, second, to);
			}
		}
		return null;
	}

	/** The server pushes the body along one axis after the other: up and down first, then the longer side. */
	public static boolean isFree(Minecraft client, Vec3 from, Vec3 to) {
		LocalPlayer player = client.player;
		AABB box = player.getDimensions(player.getPose()).makeBoundingBox(from).deflate(1.0E-5);
		Vec3 way = to.subtract(from);
		if (!client.level.noCollision(player, box.expandTowards(0, way.y, 0))) {
			return false;
		}
		box = box.move(0, way.y, 0);
		boolean zFirst = Math.abs(way.x) < Math.abs(way.z);
		Vec3 one = zFirst ? new Vec3(0, 0, way.z) : new Vec3(way.x, 0, 0);
		Vec3 two = zFirst ? new Vec3(way.x, 0, 0) : new Vec3(0, 0, way.z);
		return client.level.noCollision(player, box.expandTowards(one)) && client.level.noCollision(player, box.move(one).expandTowards(two));
	}

	/** Goes along the way, does something there and returns. */
	public static void strike(Minecraft client, List<Vec3> way, Runnable action) {
		LocalPlayer player = client.player;
		Vec3 home = player.position();
		idle(player, way);
		for (Vec3 place : way) {
			send(player, place);
		}
		action.run();
		for (int i = way.size() - 2; i >= 0; i--) {
			send(player, way.get(i));
		}
		send(player, home);
		landSoftly(player, home);
	}

	/** Every further packet of a tick is allowed a longer way, up to the fifth one. */
	public static void idle(LocalPlayer player, List<Vec3> way) {
		if (way.size() == 1) {
			for (int i = 1; i < needed(player.position().distanceTo(way.getFirst())); i++) {
				player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(player.onGround(), player.horizontalCollision));
			}
		}
	}

	private static int needed(double distance) {
		return Math.max(1, (int) Math.ceil(distance * distance / 96));
	}

	/** True if two more packets may be sent at the far end, which a critical hit needs. */
	public static boolean hasRoom(Vec3 from, List<Vec3> way) {
		return way.size() == 1 && needed(from.distanceTo(way.getFirst())) <= 2;
	}

	/** A tiny step up makes the server forget how deep you fell. */
	public static void landSoftly(LocalPlayer player, Vec3 home) {
		send(player, home.add(0, 1.0E-4, 0));
	}

	public static void send(LocalPlayer player, Vec3 place) {
		player.connection.send(new ServerboundMovePlayerPacket.Pos(place, false, player.horizontalCollision));
	}
}
