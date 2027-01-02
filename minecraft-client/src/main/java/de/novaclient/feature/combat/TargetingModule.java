package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** A combat module that lets you choose who counts as an opponent and who comes first. */
public abstract class TargetingModule extends Module {
	private final BoolSetting players;
	private final BoolSetting monsters;
	private final BoolSetting animals;
	private final BoolSetting invisible;
	private final BoolSetting team;
	private final BoolSetting spare;
	private final ModeSetting priority;
	private final NumberSetting view;
	private LivingEntity chosen;
	/** Ticks until somebody else may be better. */
	private int stay;

	protected TargetingModule(String id, String name, Category category, String description) {
		super(id, name, category, description);
		heading("Gegner");
		players = bool("players", "Spieler", true);
		monsters = bool("monsters", "Monster", true);
		animals = bool("animals", "Tiere", false);
		invisible = bool("invisible", "Unsichtbare", true);
		team = bool("team", "Eigenes Team verschonen", true);
		spare = bool("spare", "Haustiere und Tiere mit Namen verschonen", true);
		priority = mode("priority", "Wer zuerst", "Nächster", "Wenig Leben", "Am Fadenkreuz", "Wenig Rüstung", "Wer dich angreift");
		view = number("view", "Sichtfeld (Grad)", 360, 20, 360, 10);
		heading("Verhalten");
	}

	protected final boolean isTarget(Entity entity) {
		if (!Targets.matches(entity, players.on(), monsters.on(), animals.on()) || !invisible.on() && entity.isInvisible()) {
			return false;
		}
		return !(team.on() && entity.isAlliedTo(Minecraft.getInstance().player)) && !(spare.on() && Targets.isSpared(entity));
	}

	/**
	 * The best opponent in range. Stays with the same one as long as possible, so that the view does not jump
	 * between two of them.
	 */
	protected final LivingEntity pick(Minecraft client, double range, boolean throughWalls) {
		boolean kept = chosen != null && isPossible(client, chosen, range + 0.5, throughWalls);
		if (kept && --stay > 0) {
			return chosen;
		}
		stay = 12;
		chosen = best(client, range, throughWalls, null, kept ? chosen : null);
		return chosen;
	}

	/** The best opponent who is somebody else, or the same one if there is nobody else. */
	protected final LivingEntity pickOther(Minecraft client, double range, boolean throughWalls, LivingEntity except) {
		LivingEntity other = best(client, range, throughWalls, except, null);
		return other != null ? other : pick(client, range, throughWalls);
	}

	private LivingEntity best(Minecraft client, double range, boolean throughWalls, LivingEntity except, LivingEntity current) {
		DamageSource hurt = client.player.getLastDamageSource();
		LivingEntity found = current;
		double best = Double.MAX_VALUE;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || entity == except || entity != current && !isPossible(client, living, range, throughWalls)) {
				continue;
			}
			double value = switch (priority.index()) {
				case 1 -> living.getHealth() + living.getAbsorptionAmount();
				case 2 -> Aim.angleTo(client.player, living.getBoundingBox().getCenter());
				case 3 -> living.getArmorValue() * 10 + Targets.reachDistance(client.player, living) * 0.1;
				case 4 -> Targets.reachDistance(client.player, living) + (hurt != null && hurt.getEntity() == living ? 0 : 100);
				default -> Targets.reachDistance(client.player, living);
			};
			// Changing all the time would be worse than the second best.
			value *= living == current ? 0.75 : 1;
			if (value < best) {
				best = value;
				found = living;
			}
		}
		return found;
	}

	private boolean isPossible(Minecraft client, LivingEntity entity, double range, boolean throughWalls) {
		if (entity.isRemoved() || !isTarget(entity) || Targets.reachDistance(client.player, entity) > range) {
			return false;
		}
		if (view.get() < 360 && Math.abs(Mth.wrapDegrees(Aim.angles(client.player.getEyePosition(), entity.getBoundingBox().getCenter())[0] - client.player.getYRot())) > view.get() / 2) {
			return false;
		}
		return throughWalls || client.player.hasLineOfSight(entity);
	}

	/** Chooses anew next time. */
	protected final void forget() {
		chosen = null;
	}

	@Override
	protected void onDisable(Minecraft client) {
		chosen = null;
	}
}
