package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** Flies the camera around while your character stays where it is. */
public final class FreecamModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 0.6, 0.2, 3.0, 0.2);
	private final NumberSetting climb = number("climb", "Steigen und Sinken (%)", 100, 20, 200, 10);
	private final NumberSetting glide = number("glide", "Weiches Gleiten (%)", 60, 0, 95, 5);
	private final NumberSetting fast = number("fast", "Mit Sprint schneller (x)", 2, 1, 6, 0.5);
	private final BoolSetting hurt = bool("hurt", "Aus, wenn du Schaden bekommst", true);
	private Vec3 momentum = Vec3.ZERO;
	private Vec3 previous = Vec3.ZERO;
	private Vec3 position = Vec3.ZERO;
	private ClientLevel level;

	public FreecamModule() {
		super("freecam", "Freecam", Category.RENDER, "Kamera frei bewegen, deine Figur bleibt stehen.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		if (client.player != null) {
			level = client.level;
			position = client.player.getEyePosition();
			previous = position;
			momentum = Vec3.ZERO;
		}
	}

	@Override
	public void alwaysTick(Minecraft client) {
		// Never stay in free camera after a world change or death.
		if (isEnabled() && (client.player == null || client.level != level || client.player.isDeadOrDying())) {
			setEnabled(false);
		}
	}

	@Override
	public void onTick(Minecraft client) {
		previous = position;
		if (hurt.on() && client.player.hurtTime > 0) {
			setEnabled(false);
			return;
		}
		double yaw = Math.toRadians(client.player.getYRot());
		Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 left = new Vec3(forward.z, 0, -forward.x);
		Vec3 movement = Vec3.ZERO;
		boolean play = client.screen == null;
		if (play && client.options.keyUp.isDown()) {
			movement = movement.add(forward);
		}
		if (play && client.options.keyDown.isDown()) {
			movement = movement.subtract(forward);
		}
		if (play && client.options.keyLeft.isDown()) {
			movement = movement.add(left);
		}
		if (play && client.options.keyRight.isDown()) {
			movement = movement.subtract(left);
		}
		if (play && client.options.keyJump.isDown()) {
			movement = movement.add(0, climb.get() / 100, 0);
		}
		if (play && client.options.keyShift.isDown()) {
			movement = movement.add(0, -climb.get() / 100, 0);
		}
		Vec3 wanted = movement.scale(client.options.keySprint.isDown() ? speed.get() * fast.get() : speed.get());
		momentum = wanted.lerp(momentum, glide.get() / 100);
		position = position.add(momentum);
	}

	public Vec3 cameraPosition(float partialTick) {
		return previous.lerp(position, partialTick);
	}
}
