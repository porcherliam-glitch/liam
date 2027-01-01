package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class SpinBotModule extends Module {
	private final NumberSetting speed = number("speed", "Grad pro Tick", 35, 5, 90, 5);
	private final ModeSetting pitch = mode("pitch", "Kopf", "Geradeaus", "Nach unten", "Nicken");
	private final ModeSetting way = mode("way", "Richtung", "Im Kreis", "Hin und her", "Zufällig", "Rückwärts");
	private final BoolSetting still = bool("still", "Nur im Stehen", false);
	private float yaw;

	public SpinBotModule() {
		super("spin_bot", "Spin Bot", Category.COMBAT, "Deine Figur dreht sich für andere ständig im Kreis.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (still.on() && client.player.input.getMoveVector().lengthSquared() > 0) {
			return;
		}
		yaw = Mth.wrapDegrees(switch (way.index()) {
			case 1 -> client.player.getYRot() + Mth.sin(client.player.tickCount * speed.asFloat() / 90) * 120;
			case 2 -> client.player.getRandom().nextFloat() * 360;
			case 3 -> client.player.getYRot() + 180;
			default -> yaw + speed.asFloat();
		});
		if (!Rotations.isActive() && !client.options.keyUse.isDown()) {
			Rotations.look(yaw, switch (pitch.index()) {
				case 0 -> 0;
				case 1 -> 90;
				default -> Mth.sin(client.player.tickCount * 0.8F) * 80;
			});
		}
		client.player.yHeadRot = yaw;
		client.player.yBodyRot = yaw;
	}
}
