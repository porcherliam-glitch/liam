package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Throws an ender pearl so that it lands at your opponent. */
public final class AggroPearlModule extends OneShotModule {
	private final NumberSetting range = number("range", "Höchste Entfernung", 45, 10, 70, 5);

	private final ModeSetting place = mode("place", "Landen", "Genau beim Gegner", "Kurz davor", "Hinter ihm");
	private final NumberSetting lead = number("lead", "Vorhalten (Ticks)", 10, 0, 40, 1);
	private final BoolSetting walls = bool("walls", "Auch hinter Wänden", true);

	public AggroPearlModule() {
		super("aggro_pearl", "Auto Aggro Pearl", Category.COMBAT, "Eigene Taste: wirft eine Enderperle genau zum nächsten Spieler.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		int slot = Hotbar.find(client, stack -> stack.is(Items.ENDER_PEARL));
		if (slot < 0) {
			return fail("Keine Enderperle in der Hotbar");
		}
		LivingEntity target = Targets.nearest(client, range.get(), walls.on(), entity -> Targets.matches(entity, true, true, false));
		if (target == null) {
			return fail("Kein Gegner in Reichweite");
		}
		Vec3 goal = target.position().add(target.getDeltaMovement().multiply(lead.get(), 0, lead.get()));
		Vec3 way = goal.subtract(client.player.position()).multiply(1, 0, 1);
		if (place.index() > 0 && way.length() > 4) {
			goal = goal.add(way.normalize().scale(place.index() == 1 ? -2.5 : 2.5));
		}
		float[] rotation = Rotations.toThrow(client.player, goal, 1.5, 0.03);
		if (rotation == null) {
			return fail("Zu weit weg");
		}
		Hotbar.useLooking(client, slot, rotation[0], rotation[1]);
		return false;
	}
}
