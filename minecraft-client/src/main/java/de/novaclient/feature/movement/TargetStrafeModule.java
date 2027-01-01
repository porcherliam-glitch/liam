package de.novaclient.feature.movement;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Circles around whoever you are fighting. */
public final class TargetStrafeModule extends Module {
	private final NumberSetting distance = number("distance", "Abstand", 2.5, 1, 5, 0.1);
	private final NumberSetting speed = number("speed", "Tempo", 0.28, 0.1, 0.6, 0.02);
	private final BoolSetting jump = bool("jump", "Dabei springen", false);
	private int direction = 1;

	public TargetStrafeModule() {
		super("target_strafe", "Target Strafe", Category.MOVEMENT, "Läuft im Kreis um deinen Gegner, solange du W hältst.");
	}

	@Override
	public void onTick(Minecraft client) {
		LivingEntity target = Combat.target();
		LocalPlayer player = client.player;
		if (target == null || client.screen != null || !client.options.keyUp.isDown() || player.distanceTo(target) > 8) {
			return;
		}
		if (player.horizontalCollision) {
			direction = -direction;
		}
		double dx = player.getX() - target.getX();
		double dz = player.getZ() - target.getZ();
		double away = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
		// Sideways, plus a correction towards the wanted distance
		double inwards = Mth.clamp((away - distance.get()) * 0.8, -1, 1);
		double x = -dz / away * direction - dx / away * inwards;
		double z = dx / away * direction - dz / away * inwards;
		double length = Math.max(1, Math.sqrt(x * x + z * z));
		double up = jump.on() && player.onGround() ? 0.42 : player.getDeltaMovement().y;
		player.setDeltaMovement(x / length * speed.get(), up, z / length * speed.get());
	}
}
