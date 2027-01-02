package de.novaclient.fx;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import de.novaclient.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Notices hits and kills of the player and tells the effects about them. */
public final class Combat {
	/** A creature that dies this long after your last hit counts as your kill. */
	private static final int REMEMBER_TICKS = 100;

	private static final Map<LivingEntity, Integer> HIT = new HashMap<>();
	private static LivingEntity opponent;

	private Combat() {
	}

	public static void onAttack(Minecraft client, Entity target) {
		if (!(target instanceof LivingEntity living) || !living.isAlive()) {
			return;
		}
		Modules.FAKE_PLAYER.onHit(living);
		HIT.put(living, REMEMBER_TICKS);
		opponent = living;
		boolean critical = client.player.fallDistance > 0 && !client.player.onGround() && !client.player.isInWater()
				&& client.player.getAttackStrengthScale(0.5F) > 0.9F;
		Modules.HIT_PARTICLES.onHit(living, critical);
		Modules.HIT_SOUNDS.onHit(critical);
		Modules.SLASH_FX.onHit(living, critical);
		Modules.SWORD_ORBIT.onHit(living, critical);
		Modules.POWER_AURA.onHit();
		Modules.PET.onHit(false);
		Modules.HIT_IMPACT.onHit(critical);
		Modules.CROSSHAIR.onHit(critical);
		Modules.DAMAGE_NUMBERS.onHit(critical);
	}

	/** A module fights against this creature, even if it has not hit it yet. */
	public static void fight(LivingEntity target) {
		if (opponent != target) {
			opponent = target;
		}
		HIT.putIfAbsent(target, 20);
		HIT.computeIfPresent(target, (key, ticks) -> Math.max(ticks, 20));
	}

	/** The creature you hit last, as long as the fight goes on. */
	public static LivingEntity target() {
		return opponent;
	}

	static void tick(Minecraft client) {
		Iterator<Map.Entry<LivingEntity, Integer>> iterator = HIT.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<LivingEntity, Integer> entry = iterator.next();
			LivingEntity target = entry.getKey();
			if (target.isDeadOrDying()) {
				iterator.remove();
				Modules.KILL_EFFECT.onKill(target);
				Modules.AUTO_GG.onKill(target);
				Modules.PET.onHit(true);
				Modules.CAPE.onKill();
				Modules.SWORDS.onKill();
				Modules.HIT_SOUNDS.onKill();
				Modules.HIT_IMPACT.onKill();
			} else if (entry.getValue() <= 1 || target.isRemoved() || target.level() != client.level) {
				iterator.remove();
			} else {
				entry.setValue(entry.getValue() - 1);
			}
		}
		if (opponent != null && !HIT.containsKey(opponent)) {
			opponent = null;
		}
	}

	static void clear() {
		HIT.clear();
		opponent = null;
	}
}
