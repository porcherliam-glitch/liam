package de.novaclient.feature.rage;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** Others see you looking somewhere else, so that they cannot tell where you aim. */
public final class AntiAimModule extends Module {
	private final ModeSetting way = mode("way", "Drehung", "Im Kreis", "Zittern", "Rückwärts", "Seitlich", "Zufällig", "Hin und her");
	private final NumberSetting speed = number("speed", "Grad pro Tick", 35, 5, 120, 5);
	private final ModeSetting pitch = mode("pitch", "Kopf", "Geradeaus", "Nach unten", "Nach oben", "Nicken", "Zufällig");
	private final NumberSetting jitter = number("jitter", "Zusätzliches Zittern (Grad)", 0, 0, 90, 5);
	private final BoolSetting still = bool("still", "Nur im Stehen", false);
	private final BoolSetting fight = bool("fight", "Nur im Kampf", false);
	private final BoolSetting body = bool("body", "An der eigenen Figur zeigen (F5)", true);
	private float yaw;

	public AntiAimModule() {
		super("spin_bot", "Anti-Aim", Category.RAGE, "Andere sehen dich wild gedreht (Spin Bot, Jitter, Rückwärts). Deine Kamera bleibt normal.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (still.on() && player.input.getMoveVector().lengthSquared() > 0 || fight.on() && Combat.target() == null) {
			return;
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		boolean even = player.tickCount % 2 == 0;
		yaw = Mth.wrapDegrees(switch (way.index()) {
			case 1 -> player.getYRot() + 180 + (even ? 1 : -1) * speed.asFloat();
			case 2 -> player.getYRot() + 180;
			case 3 -> player.getYRot() + (player.tickCount / 20 % 2 == 0 ? 90 : -90);
			case 4 -> random.nextFloat() * 360;
			case 5 -> player.getYRot() + Mth.sin(player.tickCount * speed.asFloat() / 90) * 120;
			default -> yaw + speed.asFloat();
		});
		float shown = yaw + (jitter.get() > 0 ? (float) random.nextDouble(-jitter.get(), jitter.get() + 0.01) : 0);
		float head = switch (pitch.index()) {
			case 1 -> 90;
			case 2 -> -90;
			case 3 -> Mth.sin(player.tickCount * 0.8F) * 80;
			case 4 -> random.nextFloat() * 180 - 90;
			default -> 0;
		};
		// Hits, eating and throwing need the real direction.
		if (!Rotations.isActive() && !client.options.keyUse.isDown() && !client.options.keyAttack.isDown()) {
			Rotations.look(shown, head);
		}
		if (body.on()) {
			player.yHeadRot = shown;
			player.yBodyRot = shown;
		}
	}
}
