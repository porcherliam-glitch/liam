package de.novaclient.util;

import java.util.function.Predicate;

import de.novaclient.Modules;
import de.novaclient.feature.misc.Friends;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Choosing and attacking opponents. */
public final class Targets {
	private Targets() {
	}

	public static boolean matches(Entity entity, boolean players, boolean monsters, boolean animals) {
		Minecraft client = Minecraft.getInstance();
		if (!(entity instanceof LivingEntity living) || !living.isAlive() || entity == client.player || entity instanceof ArmorStand) {
			return false;
		}
		if (entity instanceof Player player) {
			return players && !player.isSpectator() && !player.isCreative() && !isFriend(player) && !Modules.IGNORE_NPCS.ignores(player);
		}
		return entity instanceof Enemy ? monsters : animals;
	}

	/** Your own pets, and animals or villagers that somebody gave a name. */
	public static boolean isSpared(Entity entity) {
		if (entity instanceof OwnableEntity pet && pet.getOwner() == Minecraft.getInstance().player && Minecraft.getInstance().player != null) {
			return true;
		}
		return entity.hasCustomName() && !(entity instanceof Enemy) && !(entity instanceof Player);
	}

	/** Blocks per tick. Other players have no speed of their own on the client, only places one after the other. */
	public static Vec3 movement(Entity entity) {
		return new Vec3(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo);
	}

	/** Where somebody will stand in some ticks if nothing changes. */
	public static Vec3 later(Entity entity, double ticks) {
		Vec3 way = movement(entity).scale(ticks);
		return entity.position().add(way.x, entity.onGround() ? 0 : way.y * 0.5, way.z);
	}

	public static boolean isFriend(Player player) {
		return Modules.FRIENDS.isEnabled() && Friends.contains(player.getGameProfile().name());
	}

	/** Distance from the eyes to the closest point of the hitbox. */
	public static double reachDistance(Player from, Entity to) {
		Vec3 eyes = from.getEyePosition();
		AABB box = to.getBoundingBox();
		double x = Math.max(box.minX, Math.min(eyes.x, box.maxX));
		double y = Math.max(box.minY, Math.min(eyes.y, box.maxY));
		double z = Math.max(box.minZ, Math.min(eyes.z, box.maxZ));
		return eyes.distanceTo(new Vec3(x, y, z));
	}

	/**
	 * Distance to where the creature is on the server right now. What you see lags behind by about three ticks,
	 * because the game moves others softly from place to place.
	 */
	public static double trueReach(Player from, Entity to) {
		InterpolationHandler way = to.getInterpolation();
		Vec3 real = way != null && way.hasActiveInterpolation() ? way.position() : to.position();
		Vec3 eyes = from.getEyePosition();
		AABB box = to.getBoundingBox().move(real.subtract(to.position()));
		double x = Math.max(box.minX, Math.min(eyes.x, box.maxX));
		double y = Math.max(box.minY, Math.min(eyes.y, box.maxY));
		double z = Math.max(box.minZ, Math.min(eyes.z, box.maxZ));
		return eyes.distanceTo(new Vec3(x, y, z));
	}

	public static LivingEntity nearest(Minecraft client, double range, boolean throughWalls, Predicate<Entity> filter) {
		LivingEntity best = null;
		double bestDistance = range;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !filter.test(entity)) {
				continue;
			}
			double distance = reachDistance(client.player, entity);
			if (distance <= bestDistance && (throughWalls || client.player.hasLineOfSight(entity))) {
				best = living;
				bestDistance = distance;
			}
		}
		return best;
	}

	/** True when a hit now does full damage. */
	public static boolean ready(Minecraft client) {
		return client.player.getAttackStrengthScale(0.5F) >= 1.0F;
	}

	public static void attack(Minecraft client, Entity target) {
		Modules.TARGET_HUD.setTarget(target);
		client.gameMode.attack(client.player, target);
		client.player.swing(InteractionHand.MAIN_HAND);
	}

	/** Yaw and pitch in degrees that look from the eyes to the middle of the target. */
	public static float[] rotationTo(Player from, Entity to) {
		Vec3 eyes = from.getEyePosition();
		Vec3 target = to.getBoundingBox().getCenter();
		double dx = target.x - eyes.x;
		double dy = target.y - eyes.y;
		double dz = target.z - eyes.z;
		float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		return new float[] {yaw, pitch};
	}
}
