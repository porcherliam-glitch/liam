package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

public final class BoatFlyModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1, 0.2, 4, 0.1);
	private final NumberSetting climb = number("climb", "Steigen und Sinken", 0.4, 0.1, 1.5, 0.1);

	public BoatFlyModule() {
		super("boat_fly", "Boat Fly", Category.MOVEMENT, "Mit dem Boot fliegen: Leertaste hoch, Strg runter.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (!(client.player.getVehicle() instanceof AbstractBoat boat)) {
			return;
		}
		boolean menu = client.screen != null;
		double up = menu ? 0 : client.options.keyJump.isDown() ? climb.get() : client.options.keySprint.isDown() ? -climb.get() : 0;
		double yaw = Math.toRadians(client.player.getYRot());
		double forward = menu ? 0 : (client.options.keyUp.isDown() ? 1 : 0) - (client.options.keyDown.isDown() ? 1 : 0);
		boat.setYRot(client.player.getYRot());
		boat.setDeltaMovement(-Math.sin(yaw) * speed.get() * forward, up, Math.cos(yaw) * speed.get() * forward);
	}
}
