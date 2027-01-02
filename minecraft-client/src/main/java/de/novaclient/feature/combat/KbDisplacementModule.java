package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class KbDisplacementModule extends Module {
	private final ModeSetting way = mode("way", "Gegner fliegt", "Zu dir her", "Nach links", "Nach rechts", "Abwechselnd", "Eigener Winkel", "In den nächsten Abgrund", "Dorthin, wo du hinläufst");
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
		if (way.index() == 5) {
			Float edge = edge(client, target);
			if (edge != null) {
				Rotations.send(client.player, edge, client.player.getXRot());
			}
			return;
		}
		if (way.index() == 6) {
			Vec3 movement = client.player.getDeltaMovement();
			if (movement.horizontalDistance() > 0.03) {
				Rotations.send(client.player, (float) Math.toDegrees(Math.atan2(movement.z, movement.x)) - 90, client.player.getXRot());
			}
			return;
		}
		float turn = switch (way.index()) {
			case 0 -> 180;
			case 1 -> -90;
			case 2 -> 90;
			case 3 -> left ? -90 : 90;
			default -> angle.asFloat();
		};
		Rotations.send(client.player, client.player.getYRot() + turn, client.player.getXRot());
	}

	/** Direction of the nearest deep hole beside the opponent, or null. */
	private static Float edge(Minecraft client, Entity target) {
		for (int far = 1; far <= 5; far++) {
			for (int i = 0; i < 16; i++) {
				double angle = i * Math.PI / 8;
				BlockPos pos = BlockPos.containing(target.getX() + Math.cos(angle) * far, target.getY(), target.getZ() + Math.sin(angle) * far);
				boolean open = true;
				for (int down = -1; down <= 4 && open; down++) {
					open = client.level.getBlockState(pos.below(down)).getCollisionShape(client.level, pos.below(down)).isEmpty();
				}
				if (open) {
					return (float) Math.toDegrees(angle) - 90;
				}
			}
		}
		return null;
	}
}
