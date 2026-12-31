package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public final class AimAssistModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 4.5, 3.0, 8.0, 0.5);
	private final NumberSetting speed = number("speed", "Stärke", 4, 1, 15, 1);
	private final NumberSetting angle = number("angle", "Winkel", 45, 10, 180, 5);

	public AimAssistModule() {
		super("aim_assist", "Aim Assist", Category.COMBAT, "Zieht dein Fadenkreuz sanft zum Gegner, während du angreifst.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null || !client.options.keyAttack.isDown()) {
			return;
		}
		LivingEntity target = Targets.nearest(client, range.get(), false, this::isTarget);
		if (target == null) {
			return;
		}
		float[] rotation = Targets.rotationTo(client.player, target);
		float yaw = Mth.wrapDegrees(rotation[0] - client.player.getYRot());
		float pitch = rotation[1] - client.player.getXRot();
		if (Math.abs(yaw) > angle.get()) {
			return;
		}
		float limit = speed.asFloat();
		client.player.setYRot(client.player.getYRot() + Mth.clamp(yaw, -limit, limit));
		client.player.setXRot(client.player.getXRot() + Mth.clamp(pitch, -limit, limit));
	}
}
