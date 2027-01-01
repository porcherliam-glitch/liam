package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class KbDisplacementModule extends Module {
	private final ModeSetting way = mode("way", "Gegner fliegt", "Zu dir her", "Nach links", "Nach rechts", "Abwechselnd", "Eigener Winkel");
	private final NumberSetting angle = number("angle", "Eigener Winkel (Grad)", 45, -180, 180, 5);
	private final NumberSetting chance = number("chance", "Wie oft (%)", 100, 10, 100, 5);
	private final BoolSetting sprinting = bool("sprinting", "Nur bei Treffern aus dem Sprint", false);
	private boolean left;

	public KbDisplacementModule() {
		super("kb_displacement", "KB Displacement", Category.COMBAT, "Deine Treffer stoßen Gegner in eine andere Richtung.");
		angle.showIf(() -> way.index() == 4);
	}

	/** Called right before the attack is sent. */
	public void beforeAttack(Minecraft client, Entity target) {
		if (!isEnabled() || !(target instanceof LivingEntity) || sprinting.on() && !client.player.isSprinting() || ThreadLocalRandom.current().nextInt(100) >= chance.asInt()) {
			return;
		}
		left = !left;
		float turn = switch (way.index()) {
			case 0 -> 180;
			case 1 -> -90;
			case 2 -> 90;
			case 3 -> left ? -90 : 90;
			default -> angle.asFloat();
		};
		Rotations.send(client.player, client.player.getYRot() + turn, client.player.getXRot());
	}
}
