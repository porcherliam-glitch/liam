package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

public final class BoatFlyModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1, 0.2, 4, 0.1);
	private final NumberSetting climb = number("climb", "Steigen und Sinken", 0.4, 0.1, 1.5, 0.1);

	private final BoolSetting sink = bool("sink", "Ohne Taste langsam sinken", false);
	private final BoolSetting side = bool("side", "Mit A und D seitlich fliegen", true);
	private final BoolSetting only = bool("only", "Nur in der Luft, auf Wasser normal fahren", false);

	public BoatFlyModule() {
		super("boat_fly", "Boat Fly", Category.MOVEMENT, "Mit dem Boot fliegen: Leertaste hoch, Strg runter.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (!(client.player.getVehicle() instanceof AbstractBoat boat)) {
			return;
		}
		if (only.on() && (boat.onGround() || boat.isInWater()) && !client.options.keyJump.isDown()) {
			return;
		}
		boolean menu = client.screen != null;
		double up = menu ? 0 : client.options.keyJump.isDown() ? climb.get() : client.options.keySprint.isDown() ? -climb.get() : sink.on() ? -0.04 : 0;
		double yaw = Math.toRadians(client.player.getYRot());
		double forward = menu ? 0 : (client.options.keyUp.isDown() ? 1 : 0) - (client.options.keyDown.isDown() ? 1 : 0);
		double left = menu || !side.on() ? 0 : (client.options.keyLeft.isDown() ? 1 : 0) - (client.options.keyRight.isDown() ? 1 : 0);
		double length = Math.max(1, Math.hypot(forward, left));
		boat.setYRot(client.player.getYRot());
		boat.setDeltaMovement((-Math.sin(yaw) * forward + Math.cos(yaw) * left) / length * speed.get(), up, (Math.cos(yaw) * forward + Math.sin(yaw) * left) / length * speed.get());
	}
}
