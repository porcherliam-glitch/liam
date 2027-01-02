package de.novaclient.feature.rage;

import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;

/** Arrows one after the other, aimed for you, while your camera stays free. */
public final class BowRageModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 45, 8, 100, 1);
	private final NumberSetting ticks = number("ticks", "Mindestens spannen (Ticks)", 4, 3, 20, 1);
	private final NumberSetting strength = number("strength", "Kraft für die Entfernung (%)", 170, 100, 400, 10);
	private final ModeSetting when = mode("when", "Wann", "Rechtsklick halten", "Immer mit Bogen in der Hand");
	private final NumberSetting chance = number("lead", "Vorhalten (%)", 100, 0, 200, 10);
	private final BoolSetting walls = bool("walls", "Auch auf Gegner hinter Wänden", false);
	private boolean holding;

	public BowRageModule() {
		super("bow_rage", "Bow Rage", Category.RAGE, "Schießt Pfeile in Serie und trifft von selbst (Fast Bow mit Silent Aim).");
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		if (holding && client.options != null) {
			client.options.keyUse.setDown(false);
		}
		holding = false;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		boolean bow = player.getMainHandItem().getItem() instanceof BowItem;
		if (client.screen != null || !bow || when.index() == 0 && !client.options.keyUse.isDown()) {
			if (holding) {
				client.options.keyUse.setDown(false);
				holding = false;
			}
			return;
		}
		LivingEntity target = pick(client, range.get(), walls.on());
		if (target == null) {
			return;
		}
		Combat.fight(target);
		if (when.index() == 1) {
			client.options.keyUse.setDown(true);
			holding = true;
		}
		if (!player.isUsingItem()) {
			client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
			return;
		}
		double power = 3.0 * BowItem.getPowerForTime(player.getTicksUsingItem());
		// Just as much power as the distance needs: near ones get many arrows, far ones get strong ones.
		double needed = Math.min(2.95, Math.sqrt(0.05 * player.distanceTo(target)) * strength.get() / 100);
		if (player.getTicksUsingItem() < ticks.asInt() || power < needed) {
			return;
		}
		double flight = player.getEyePosition().distanceTo(target.getBoundingBox().getCenter()) / Math.max(0.6, power * 0.95) * chance.get() / 100;
		Vec3 spot = target.getBoundingBox().getCenter().add(target.getDeltaMovement().multiply(flight, 0, flight));
		float[] rotation = Rotations.toThrow(player, spot, power, 0.05);
		if (rotation == null) {
			return;
		}
		Rotations.send(player, rotation[0], rotation[1]);
		client.gameMode.releaseUsingItem(player);
		client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
	}
}
