package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Glide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Glides at a steady speed without losing height. */
public final class ElytraMotionModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1.2, 0.3, 3, 0.1);
	private final NumberSetting climb = number("climb", "Steigen und Sinken", 0.5, 0.1, 1.5, 0.1);

	private final NumberSetting smooth = number("smooth", "Beschleunigung (%)", 40, 5, 100, 5);
	private final NumberSetting sink = number("sink", "Sinken ohne Taste (Blöcke/s)", 0, 0, 3, 0.1);
	private final NumberSetting fast = number("fast", "Mit Strg schneller (x)", 1.5, 1, 3, 0.1);

	private final BoolSetting pilot = bool("pilot", "Autopilot: immer vorwärts", false);
	private final BoolSetting level = bool("level", "Höhe genau halten", true);
	private final BoolSetting walls = bool("walls", "Vor Wänden bremsen und hochziehen", true);
	private double height;

	public ElytraMotionModule() {
		super("elytra_motion", "ElytraMotion", Category.MOVEMENT, "Elytra wie im Kreativmodus: W, Leertaste und Schleichen steuern, mit Autopilot und Höhenhalter.");
	}

	@Override
	protected void onEnable(Minecraft client) {
		height = client.player == null ? 0 : client.player.getY();
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (!player.isFallFlying() || client.screen != null) {
			return;
		}
		double up = client.options.keyJump.isDown() ? climb.get() : client.options.keyShift.isDown() ? -climb.get() : 0;
		double ahead = client.options.keyUp.isDown() || pilot.on() && !client.options.keyDown.isDown() ? speed.get() : client.options.keyDown.isDown() ? -speed.get() : 0;
		if (client.options.keySprint.isDown()) {
			ahead *= fast.get();
		}
		double left = ((client.options.keyLeft.isDown() ? 1 : 0) - (client.options.keyRight.isDown() ? 1 : 0)) * speed.get() * 0.8;
		double yaw = Math.toRadians(player.getYRot());
		if (up != 0 || sink.get() > 0 || !level.on()) {
			height = player.getY();
		}
		// Back to the height where you let go of the keys
		double hold = up == 0 && level.on() && sink.get() == 0 ? Mth.clamp((height - player.getY()) * 0.15, -0.1, 0.1) : 0;
		// A tiny fall keeps the glide alive.
		Vec3 wanted = new Vec3(-Math.sin(yaw) * ahead + Math.cos(yaw) * left, up == 0 ? -0.001 - sink.get() / 20 + hold : up, Math.cos(yaw) * ahead + Math.sin(yaw) * left);
		Vec3 next = player.getDeltaMovement().lerp(wanted, smooth.get() / 100).multiply(1, 0, 1).add(0, wanted.y, 0);
		player.setDeltaMovement(walls.on() ? Glide.safe(client, next, 0.6) : next);
	}
}
