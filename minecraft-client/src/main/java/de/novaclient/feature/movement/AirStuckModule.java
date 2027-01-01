package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class AirStuckModule extends Module {
	private Vec3 place;

	public AirStuckModule() {
		super("air_stuck", "AirStuck", Category.MOVEMENT, "Bleibt genau dort in der Luft stehen, wo du bist.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		place = client.player == null ? null : client.player.position();
	}

	@Override
	public void onTick(Minecraft client) {
		if (place == null || place.distanceToSqr(client.player.position()) > 25) {
			place = client.player.position();
		}
		client.player.setDeltaMovement(Vec3.ZERO);
		client.player.setPos(place);
	}
}
