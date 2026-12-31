package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Abilities;

public final class FlyModule extends Module {
	private static final float NORMAL_SPEED = 0.05F;

	private final NumberSetting speed = number("speed", "Tempo", 1.0, 0.5, 5.0, 0.5);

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
