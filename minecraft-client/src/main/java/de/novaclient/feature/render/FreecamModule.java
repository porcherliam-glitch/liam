package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** Flies the camera around while your character stays where it is. */
public final class FreecamModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 0.6, 0.2, 3.0, 0.2);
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
		if (client.screen != null) {
			return;
		}
		double yaw = Math.toRadians(client.player.getYRot());
		Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 left = new Vec3(forward.z, 0, -forward.x);
		Vec3 movement = Vec3.ZERO;
		if (client.options.keyUp.isDown()) {
			movement = movement.add(forward);
		}
		if (client.options.keyDown.isDown()) {
			movement = movement.subtract(forward);
		}
		if (client.options.keyLeft.isDown()) {
			movement = movement.add(left);
		}
		if (client.options.keyRight.isDown()) {
			movement = movement.subtract(left);
		}
		if (client.options.keyJump.isDown()) {
			movement = movement.add(0, 1, 0);
		}
		if (client.options.keyShift.isDown()) {
			movement = movement.add(0, -1, 0);
		}
		position = position.add(movement.scale(client.options.keySprint.isDown() ? speed.get() * 2 : speed.get()));
	}

	public Vec3 cameraPosition(float partialTick) {
		return previous.lerp(position, partialTick);
	}
}
