package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Glides at a steady speed without losing height. */
public final class ElytraMotionModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1.2, 0.3, 3, 0.1);
	private final NumberSetting climb = number("climb", "Steigen und Sinken", 0.5, 0.1, 1.5, 0.1);

	public ElytraMotionModule() {
		super("elytra_motion", "ElytraMotion", Category.MOVEMENT, "Elytra wie im Kreativmodus: W, Leertaste und Schleichen steuern.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (!player.isFallFlying() || client.screen != null) {
			return;
		}
		double up = client.options.keyJump.isDown() ? climb.get() : client.options.keyShift.isDown() ? -climb.get() : 0;
		double ahead = client.options.keyUp.isDown() ? speed.get() : client.options.keyDown.isDown() ? -speed.get() : 0;
		double yaw = Math.toRadians(player.getYRot());
		// A tiny fall keeps the glide alive.
		player.setDeltaMovement(-Math.sin(yaw) * ahead, up == 0 ? -0.001 : up, Math.cos(yaw) * ahead);
	}
}
