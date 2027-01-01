package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** A click near an opponent hits as if you had aimed exactly. */
public final class SilentAimModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 3, 2, 4.5, 0.1);
	private final NumberSetting angle = number("angle", "Winkel um das Fadenkreuz", 25, 5, 90, 5);

	public SilentAimModule() {
		super("silent_aim", "Silent Aim", Category.COMBAT, "Klicks neben dem Gegner treffen trotzdem, deine Kamera bleibt ruhig.");
	}

	/** Called for every left click. Returns true if it was used up. */
	public boolean onClick(Minecraft client) {
		if (!isEnabled() || client.hitResult instanceof EntityHitResult) {
			return false;
		}
		LivingEntity target = Targets.nearest(client, range.get(), false, entity -> isTarget(entity) && offset(client, entity) <= angle.get());
		if (target == null) {
			return false;
		}
		float[] rotation = Targets.rotationTo(client.player, target);
		Rotations.send(client.player, rotation[0], rotation[1]);
		Targets.attack(client, target);
		return true;
	}

	private static double offset(Minecraft client, Entity entity) {
		Vec3 way = entity.getBoundingBox().getCenter().subtract(client.player.getEyePosition()).normalize();
		return Math.toDegrees(Math.acos(Mth.clamp(way.dot(client.player.getLookAngle()), -1, 1)));
	}
}
