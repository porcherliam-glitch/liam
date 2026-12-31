package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class ParkourModule extends Module {
	public ParkourModule() {
		super("parkour", "Auto Parkour", Category.MOVEMENT, "Springt an Kanten von selbst ab.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (!client.player.onGround() || client.player.isShiftKeyDown() || client.player.input.getMoveVector().lengthSquared() == 0) {
			return;
		}
		Vec3 movement = client.player.getDeltaMovement();
		// Nothing below the next step: this is the edge.
		if (client.level.noCollision(client.player, client.player.getBoundingBox().move(movement.x, -0.6, movement.z).deflate(0.001))) {
			client.player.jumpFromGround();
		}
	}
}
