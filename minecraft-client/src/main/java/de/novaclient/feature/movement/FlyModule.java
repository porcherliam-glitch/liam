package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;

public final class FlyModule extends Module {
	private static final float NORMAL_SPEED = 0.05F;

	private final NumberSetting speed = number("speed", "Tempo", 1.0, 0.2, 10.0, 0.1);
	private final NumberSetting climb = number("climb", "Steigen und Sinken", 1.0, 0.2, 5.0, 0.1);
	private final BoolSetting stop = bool("stop", "Sofort anhalten beim Loslassen", false);
	private final BoolSetting kick = bool("kick", "Kleine Sinkflüge (sonst werfen dich viele Server raus)", false);

	public FlyModule() {
		super("fly", "Fly", Category.MOVEMENT, "Fliegen wie im Kreativmodus (doppelt Leertaste).");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		if (client.player != null) {
			client.player.getAbilities().mayfly = true;
			client.player.getAbilities().flying = true;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		Abilities abilities = client.player.getAbilities();
		abilities.mayfly = true;
		abilities.setFlyingSpeed(NORMAL_SPEED * speed.asFloat());
		if (!abilities.flying || client.screen != null) {
			return;
		}
		Vec3 movement = client.player.getDeltaMovement();
		double up = (client.options.keyJump.isDown() ? 1 : 0) - (client.options.keyShift.isDown() ? 1 : 0);
		double y = up == 0 ? stop.on() ? 0 : movement.y : up * 0.375 * climb.get();
		if (kick.on() && client.player.tickCount % 40 == 0) {
			y = -0.04;
		}
		boolean still = stop.on() && client.player.input.getMoveVector().lengthSquared() == 0;
		client.player.setDeltaMovement(still ? 0 : movement.x, y, still ? 0 : movement.z);
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (client.player == null) {
			return;
		}
		Abilities abilities = client.player.getAbilities();
		abilities.setFlyingSpeed(NORMAL_SPEED);
		if (!client.player.isCreative() && !client.player.isSpectator()) {
			abilities.mayfly = false;
			abilities.flying = false;
		}
	}
}
