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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** A combat module that lets you choose who counts as an opponent and who comes first. */
public abstract class TargetingModule extends Module {
	private final BoolSetting players;
	private final BoolSetting monsters;
	private final BoolSetting animals;
	private final BoolSetting invisible;
	private final ModeSetting priority;
	private final NumberSetting view;
	private LivingEntity chosen;

	protected TargetingModule(String id, String name, Category category, String description) {
		super(id, name, category, description);
		heading("Gegner");
		players = bool("players", "Spieler", true);
		monsters = bool("monsters", "Monster", true);
		animals = bool("animals", "Tiere", false);
		invisible = bool("invisible", "Unsichtbare", true);
		priority = mode("priority", "Wer zuerst", "Nächster", "Wenig Leben", "Am Fadenkreuz", "Wenig Rüstung");
		view = number("view", "Sichtfeld (Grad)", 360, 20, 360, 10);
		heading("Verhalten");
	}

	protected final boolean isTarget(Entity entity) {
		return Targets.matches(entity, players.on(), monsters.on(), animals.on()) && (invisible.on() || !entity.isInvisible());
	}

	/**
	 * The best opponent in range. Stays with the same one as long as possible, so that the view does not jump
	 * between two of them.
	 */
	protected final LivingEntity pick(Minecraft client, double range, boolean throughWalls) {
		if (chosen != null && isPossible(client, chosen, range + 0.5, throughWalls)) {
			return chosen;
		}
		chosen = null;
		double best = Double.MAX_VALUE;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !isPossible(client, living, range, throughWalls)) {
				continue;
			}
			double value = switch (priority.index()) {
				case 1 -> living.getHealth() + living.getAbsorptionAmount();
				case 2 -> Aim.angleTo(client.player, living.getBoundingBox().getCenter());
				case 3 -> living.getArmorValue() * 10 + Targets.reachDistance(client.player, living) * 0.1;
				default -> Targets.reachDistance(client.player, living);
			};
			if (value < best) {
				best = value;
				chosen = living;
			}
		}
		return chosen;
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
