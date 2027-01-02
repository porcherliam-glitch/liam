package de.novaclient.feature.rage;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Climbs walls. */
public final class SpiderModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 0.25, 0.1, 1, 0.05);
	private final BoolSetting stick = bool("stick", "An der Wand haften mit Schleichen", true);
	private final BoolSetting over = bool("over", "Oben von selbst auf die Kante", true);
	private boolean climbed;

	public SpiderModule() {
		super("spider", "Spider", Category.RAGE, "Läuft Wände hoch wie eine Spinne.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player.isPassenger() || player.getAbilities().flying || player.isFallFlying()) {
			return;
		}
		Vec3 movement = player.getDeltaMovement();
		if (player.horizontalCollision && player.input.getMoveVector().lengthSquared() > 0) {
			player.setDeltaMovement(movement.x, speed.get(), movement.z);
			climbed = true;
		} else if (stick.on() && climbed && player.isShiftKeyDown() && !player.onGround()) {
			player.setDeltaMovement(movement.x, Math.max(0, movement.y), movement.z);
		} else if (climbed) {
			if (over.on() && !player.onGround()) {
				player.setDeltaMovement(movement.x, Math.max(movement.y, 0.18), movement.z);
			}
			climbed = false;
		}
	}
}
