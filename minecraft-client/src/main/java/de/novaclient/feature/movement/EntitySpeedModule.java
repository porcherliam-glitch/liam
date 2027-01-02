package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;

public final class EntitySpeedModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1, 0.3, 3, 0.1);

	private final BoolSetting jump = bool("jump", "Leertaste lässt es sofort springen", true);
	private final NumberSetting high = number("high", "Sprunghöhe", 0.5, 0.2, 1.5, 0.05);
	private final BoolSetting ground = bool("ground", "Nur am Boden schneller", false);

	public EntitySpeedModule() {
		super("entity_speed", "EntitySpeed", Category.MOVEMENT, "Pferde, Schweine und andere Reittiere laufen schneller.");
	}

	@Override
	public void onTick(Minecraft client) {
		Entity vehicle = client.player.getVehicle();
		Vec2 input = client.player.input.getMoveVector();
		if (!(vehicle instanceof LivingEntity) || client.screen != null || input.lengthSquared() == 0) {
			return;
		}
		if (ground.on() && !vehicle.onGround()) {
			return;
		}
		double up = jump.on() && vehicle.onGround() && client.options.keyJump.isDown() ? high.get() : vehicle.getDeltaMovement().y;
		double yaw = Math.toRadians(client.player.getYRot()) - Math.atan2(input.x, input.y);
		vehicle.setDeltaMovement(-Math.sin(yaw) * speed.get(), up, Math.cos(yaw) * speed.get());
	}
}
