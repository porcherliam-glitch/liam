package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/** Water and lava carry you. The mixin of living things asks this module. */
public final class JesusModule extends Module {
	private final BoolSetting lava = bool("lava", "Auch auf Lava", false);

	public JesusModule() {
		super("jesus", "Jesus", Category.MOVEMENT, "Auf Wasser laufen (Schleichen zum Tauchen).");
	}

	public boolean carries(LocalPlayer player, FluidState fluid) {
		return isEnabled() && !player.isShiftKeyDown() && player.fallDistance < 3 && (fluid.is(FluidTags.WATER) || lava.on() && fluid.is(FluidTags.LAVA));
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (!player.isShiftKeyDown() && (player.isInWater() || lava.on() && player.isInLava())) {
			Vec3 movement = player.getDeltaMovement();
			player.setDeltaMovement(movement.x, 0.11, movement.z);
		}
	}
}
