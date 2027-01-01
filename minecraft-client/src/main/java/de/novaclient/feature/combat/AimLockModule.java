package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Keeps the crosshair on one opponent until the fight is over. */
public final class AimLockModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 6, 3, 12, 0.5);
	private final NumberSetting angle = number("angle", "Winkel beim Auswählen", 60, 10, 180, 5);
	private final NumberSetting smooth = number("smooth", "Weichheit", 3, 1, 10, 1);
	private LivingEntity locked;

	public AimLockModule() {
		super("aim_lock", "Aim Lock", Category.COMBAT, "Hält dein Fadenkreuz fest auf einem Gegner.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		locked = null;
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		if (locked != null && (!locked.isAlive() || locked.isRemoved() || Targets.reachDistance(client.player, locked) > range.get() + 2)) {
			locked = null;
		}
		if (locked == null) {
			LivingEntity nearest = Targets.nearest(client, range.get(), false, this::isTarget);
			if (nearest == null || Math.abs(Mth.wrapDegrees(Targets.rotationTo(client.player, nearest)[0] - client.player.getYRot())) > angle.get()) {
				return;
			}
			locked = nearest;
		}
		float[] rotation = Targets.rotationTo(client.player, locked);
		float step = 1 / smooth.asFloat();
		client.player.setYRot(client.player.getYRot() + Mth.wrapDegrees(rotation[0] - client.player.getYRot()) * step);
		client.player.setXRot(client.player.getXRot() + (rotation[1] - client.player.getXRot()) * step);
	}
}
