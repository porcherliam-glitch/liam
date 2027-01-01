package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;

public final class EntitySpeedModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1, 0.3, 3, 0.1);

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
		double yaw = Math.toRadians(client.player.getYRot()) - Math.atan2(input.x, input.y);
		vehicle.setDeltaMovement(-Math.sin(yaw) * speed.get(), vehicle.getDeltaMovement().y, Math.cos(yaw) * speed.get());
	}
}
