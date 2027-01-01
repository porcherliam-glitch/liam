package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Water and lava carry you. The mixin of living things asks this module. */
public final class JesusModule extends Module {
	private final BoolSetting lava = bool("lava", "Auch auf Lava", false);

	private final BoolSetting powder = bool("speed", "Auf dem Wasser schneller laufen", false);
	private final NumberSetting factor = number("factor", "Tempo auf dem Wasser", 0.3, 0.1, 1, 0.05);

	public JesusModule() {
		super("jesus", "Jesus", Category.MOVEMENT, "Auf Wasser laufen (Schleichen zum Tauchen).");
		factor.showIf(powder::on);
	}

	public boolean carries(LocalPlayer player, FluidState fluid) {
		return isEnabled() && !player.isShiftKeyDown() && player.fallDistance < 3 && (fluid.is(FluidTags.WATER) || lava.on() && fluid.is(FluidTags.LAVA));
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		Vec2 input = player.input.getMoveVector();
		if (powder.on() && player.onGround() && input.lengthSquared() > 0 && carries(player, client.level.getFluidState(player.blockPosition().below()))) {
			double yaw = Math.toRadians(player.getYRot()) - Math.atan2(input.x, input.y);
			player.setDeltaMovement(-Math.sin(yaw) * factor.get(), player.getDeltaMovement().y, Math.cos(yaw) * factor.get());
		}
		if (!player.isShiftKeyDown() && (player.isInWater() || lava.on() && player.isInLava())) {
			Vec3 movement = player.getDeltaMovement();
			player.setDeltaMovement(movement.x, 0.11, movement.z);
		}
	}
}
