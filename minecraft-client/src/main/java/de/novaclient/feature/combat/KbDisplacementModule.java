package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Turns for the moment of the hit, because the knockback follows the direction you look in. */
public final class KbDisplacementModule extends Module {
	private final ModeSetting way = mode("way", "Gegner fliegt", "Zu dir her", "Nach links", "Nach rechts");

	public KbDisplacementModule() {
		super("kb_displacement", "KB Displacement", Category.COMBAT, "Deine Treffer stoßen Gegner in eine andere Richtung.");
	}

	/** Called right before the attack is sent. */
	public void beforeAttack(Minecraft client, Entity target) {
		if (isEnabled() && target instanceof LivingEntity) {
			float turn = switch (way.index()) {
				case 0 -> 180;
				case 1 -> -90;
				default -> 90;
			};
			Rotations.send(client.player, client.player.getYRot() + turn, client.player.getXRot());
		}
	}
}
