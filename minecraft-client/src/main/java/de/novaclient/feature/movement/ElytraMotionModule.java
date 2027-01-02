package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Glides at a steady speed without losing height. */
public final class ElytraMotionModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1.2, 0.3, 3, 0.1);
	private final NumberSetting climb = number("climb", "Steigen und Sinken", 0.5, 0.1, 1.5, 0.1);

	private final NumberSetting smooth = number("smooth", "Beschleunigung (%)", 40, 5, 100, 5);
	private final NumberSetting sink = number("sink", "Sinken ohne Taste (Blöcke/s)", 0, 0, 3, 0.1);
	private final NumberSetting fast = number("fast", "Mit Strg schneller (x)", 1.5, 1, 3, 0.1);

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
		if (client.options.keySprint.isDown()) {
			ahead *= fast.get();
		}
		double left = ((client.options.keyLeft.isDown() ? 1 : 0) - (client.options.keyRight.isDown() ? 1 : 0)) * speed.get() * 0.8;
		double yaw = Math.toRadians(player.getYRot());
		// A tiny fall keeps the glide alive.
		Vec3 wanted = new Vec3(-Math.sin(yaw) * ahead + Math.cos(yaw) * left, up == 0 ? -0.001 - sink.get() / 20 : up, Math.cos(yaw) * ahead + Math.sin(yaw) * left);
		player.setDeltaMovement(player.getDeltaMovement().lerp(wanted, smooth.get() / 100).multiply(1, 0, 1).add(0, wanted.y, 0));
	}
}
