package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ParkourModule extends Module {
	private final NumberSetting reach = number("reach", "So weit vor der Kante (Blöcke)", 0, 0, 0.5, 0.05);
	private final NumberSetting deep = number("deep", "Nur ab dieser Tiefe (Blöcke)", 1, 1, 10, 1);
	private final BoolSetting sprinting = bool("sprinting", "Nur beim Sprinten", false);
	private final BoolSetting sprint = bool("sprint", "Beim Absprung sprinten", true);

	public ParkourModule() {
		super("parkour", "Auto Parkour", Category.MOVEMENT, "Springt an Kanten von selbst ab.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (!player.onGround() || player.isShiftKeyDown() || player.input.getMoveVector().lengthSquared() == 0 || sprinting.on() && !player.isSprinting()) {
			return;
		}
		Vec3 movement = player.getDeltaMovement().multiply(1, 0, 1);
		Vec3 ahead = movement.length() < 1.0E-4 ? movement : movement.add(movement.normalize().scale(reach.get()));
		// Nothing below the next step: this is the edge.
		AABB next = player.getBoundingBox().move(ahead).deflate(0.001);
		if (client.level.noCollision(player, next.expandTowards(0, -(deep.get() - 0.4), 0))) {
			if (sprint.on() && player.input.hasForwardImpulse()) {
				player.setSprinting(true);
			}
			player.jumpFromGround();
		}
	}
}
