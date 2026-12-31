package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class ElytraBoostModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1.5, 0.5, 3.0, 0.1);

	public ElytraBoostModule() {
		super("elytra_boost", "ElytraFly", Category.MOVEMENT, "Mit Elytra ohne Raketen fliegen (W halten).");
	}

	@Override
	public void onTick(Minecraft client) {
		if (!client.player.isFallFlying() || !client.options.keyUp.isDown()) {
			return;
		}
		Vec3 wanted = client.player.getLookAngle().scale(speed.get());
		Vec3 movement = client.player.getDeltaMovement();
		client.player.setDeltaMovement(movement.add(wanted.subtract(movement).scale(0.2)));
	}
}
