package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class SpeedBoostModule extends Module {
	/** Blocks per tick while sprinting without any boost. */
	private static final double SPRINT_SPEED = 0.2806;

	private final NumberSetting factor = number("factor", "Faktor", 1.3, 1.1, 2.5, 0.1);

	public SpeedBoostModule() {
		super("speed", "Speed", Category.MOVEMENT, "Lässt dich am Boden schneller laufen.");
	}

	@Override
	public void onTick(Minecraft client) {
		Vec2 input = client.player.input.getMoveVector();
		if (!client.player.onGround() || client.player.isShiftKeyDown() || client.player.isInWater() || input.lengthSquared() == 0) {
			return;
		}
		double yaw = Math.toRadians(client.player.getYRot()) - Math.atan2(input.x, input.y);
		double speed = SPRINT_SPEED * factor.get();
		Vec3 movement = client.player.getDeltaMovement();
		client.player.setDeltaMovement(-Math.sin(yaw) * speed, movement.y, Math.cos(yaw) * speed);
	}
}
