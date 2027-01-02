package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class AirStuckModule extends Module {
	private final ModeSetting type = mode("type", "Art", "Ganz stehen bleiben", "Nur nicht fallen", "Langsam sinken");
	private final NumberSetting fall = number("fall", "Sinken (Blöcke/s)", 1, 0.2, 5, 0.2);
	private Vec3 place;

	public AirStuckModule() {
		super("air_stuck", "AirStuck", Category.MOVEMENT, "Bleibt genau dort in der Luft stehen, wo du bist.");
		fall.showIf(() -> type.index() == 2);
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
		if (type.index() > 0) {
			Vec3 movement = client.player.getDeltaMovement();
			client.player.setDeltaMovement(movement.x, type.index() == 1 ? Math.max(0, movement.y) : Math.max(movement.y, -fall.get() / 20), movement.z);
			return;
		}
		if (place == null || place.distanceToSqr(client.player.position()) > 25) {
			place = client.player.position();
		}
		client.player.setDeltaMovement(Vec3.ZERO);
		client.player.setPos(place);
	}
}
