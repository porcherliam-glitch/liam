package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Glide;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class ElytraBoostModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1.5, 0.5, 4.0, 0.1);
	private final NumberSetting smooth = number("smooth", "Beschleunigung (%)", 20, 2, 100, 2);
	private final ModeSetting keys = mode("keys", "Steuern", "W halten", "Immer vorwärts");
	private final BoolSetting hold = bool("hold", "Höhe halten, wenn du geradeaus schaust", true);
	private final NumberSetting most = number("most", "Höchsttempo (Blöcke pro Sek., 0 = keins)", 0, 0, 120, 5);
	private final BoolSetting walls = bool("walls", "Vor Wänden bremsen und hochziehen", true);
	private final BoolSetting brake = bool("brake", "Mit S bremsen", true);

	public ElytraBoostModule() {
		super("elytra_boost", "ElytraFly", Category.MOVEMENT, "Mit Elytra ohne Raketen fliegen (W halten), mit Schutz vor Wänden und Höchsttempo.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (!client.player.isFallFlying()) {
			return;
		}
		Vec3 movement = client.player.getDeltaMovement();
		if (brake.on() && client.options.keyDown.isDown()) {
			client.player.setDeltaMovement(movement.scale(0.85));
			return;
		}
		if (keys.index() == 0 && !client.options.keyUp.isDown()) {
			return;
		}
		Vec3 look = client.player.getLookAngle();
		if (hold.on() && Math.abs(client.player.getXRot()) < 12) {
			look = new Vec3(look.x, 0.012, look.z).normalize();
		}
		Vec3 next = movement.add(look.scale(speed.get()).subtract(movement).scale(smooth.get() / 100));
		if (most.get() > 0 && next.length() * 20 > most.get()) {
			next = next.normalize().scale(most.get() / 20);
		}
		client.player.setDeltaMovement(walls.on() ? Glide.safe(client, next, 0.8) : next);
	}
}
