package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class AimAssistModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 4.5, 3.0, 12.0, 0.5);
	private final NumberSetting speed = number("speed", "Stärke", 20, 1, 80, 1);
	private final NumberSetting angle = number("angle", "Winkel um das Fadenkreuz", 45, 5, 180, 5);
	private final ModeSetting when = mode("when", "Wann", "Beim Angreifen", "Immer", "Mit Waffe in der Hand");
	private final ModeSetting point = mode("point", "Zielen auf", "Nächster Punkt", "Körper", "Kopf", "Beine");
	private final BoolSetting stop = bool("stop", "Aus, sobald das Fadenkreuz trifft", true);
	private final BoolSetting flat = bool("flat", "Nur seitlich ziehen, Höhe machst du selbst", false);
	private final BoolSetting yield = bool("yield", "Nachgeben, wenn du selbst die Maus bewegst", true);
	private final NumberSetting predict = number("predict", "Bewegung vorausberechnen (Ticks)", 0, 0, 5, 0.5);
	private final BoolSetting digging = bool("digging", "Nicht beim Abbauen von Blöcken", true);
	private final BoolSetting using = bool("using", "Nicht beim Essen und Blocken", true);

	public AimAssistModule() {
		super("aim_assist", "Aim Assist", Category.COMBAT, "Zieht dein Fadenkreuz sanft und ruckelfrei zum Gegner.");
	}

	@Override
	public void onTick(Minecraft client) {
		boolean wanted = switch (when.index()) {
			case 0 -> client.options.keyAttack.isDown();
			case 2 -> client.player.getMainHandItem().has(DataComponents.WEAPON);
			default -> true;
		};
		if (client.screen != null || !wanted || digging.on() && client.gameMode.isDestroying() || using.on() && client.player.isUsingItem()) {
			return;
		}
		LivingEntity target = pick(client, range.get(), false);
		if (target == null || stop.on() && client.hitResult instanceof EntityHitResult hit && hit.getEntity() == target) {
			return;
		}
		Aim.Point place = AimPoint.of(target, new int[] {2, 0, 1, 3}[point.index()], predict.get());
		if (Aim.angleTo(client.player, place.at(1)) > angle.get()) {
			return;
		}
		// Whoever turns away on purpose must not have to fight against the help.
		float strength = speed.asFloat() * (yield.on() ? Mth.clamp(1.15F - Aim.hand() / 420, 0.1F, 1) : 1);
		Aim.at(Aim.FIGHT, flat.on() ? sideways(client.player, place) : place, strength);
	}

	/** The same direction, but as high as you look already. */
	private static Aim.Point sideways(LocalPlayer player, Aim.Point place) {
		return partialTick -> {
			Vec3 eyes = player.getEyePosition(partialTick);
			Vec3 at = place.at(partialTick);
			double far = Math.hypot(at.x - eyes.x, at.z - eyes.z);
			return new Vec3(at.x, eyes.y - Math.tan(Math.toRadians(player.getXRot())) * far, at.z);
		};
	}
}
