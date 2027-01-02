package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

public final class AimAssistModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 4.5, 3.0, 12.0, 0.5);
	private final NumberSetting speed = number("speed", "Stärke", 20, 1, 80, 1);
	private final NumberSetting angle = number("angle", "Winkel um das Fadenkreuz", 45, 5, 180, 5);
	private final ModeSetting when = mode("when", "Wann", "Beim Angreifen", "Immer", "Mit Waffe in der Hand");
	private final ModeSetting point = mode("point", "Zielen auf", "Nächster Punkt", "Körper", "Kopf", "Beine");
	private final BoolSetting stop = bool("stop", "Aus, sobald das Fadenkreuz trifft", true);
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
		if (Aim.angleTo(client.player, place.at(1)) <= angle.get()) {
			Aim.at(Aim.FIGHT, place, speed.asFloat());
		}
	}
}
