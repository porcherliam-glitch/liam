package de.novaclient.feature.rage;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** One huge jump. */
public final class LongJumpModule extends Module {
	private final ModeSetting mode = mode("mode", "Sprung", "Weit", "Hoch", "Zum Gegner");
	private final NumberSetting speed = number("speed", "Weite (Blöcke pro Tick)", 1.0, 0.4, 3, 0.1);
	private final NumberSetting height = number("height", "Höhe", 0.5, 0.2, 2, 0.05);
	private final BoolSetting hold = bool("hold", "Schwung bis zur Landung halten", true);
	private final BoolSetting soft = bool("soft", "Ohne Fallschaden landen", true);
	private boolean flying;
	private Vec3 way = Vec3.ZERO;

	public LongJumpModule() {
		super("long_jump", "Long Jump", Category.RAGE, "Eigene Taste: springt extrem weit, hoch oder direkt zum Gegner.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		flying = false;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (!flying) {
			if (!player.onGround()) {
				return;
			}
			double yaw = Math.toRadians(player.getYRot());
			way = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
			double tempo = speed.get();
			if (mode.index() == 2) {
				LivingEntity target = Targets.nearest(client, 40, true, entity -> Targets.matches(entity, true, true, false));
				if (target != null) {
					Vec3 to = target.position().subtract(player.position()).multiply(1, 0, 1);
					way = to.length() < 0.1 ? Vec3.ZERO : to.normalize();
					// As long in the air as the height allows: land next to the opponent
					tempo = Math.min(speed.get(), Math.max(0, to.length() - 1.5) / (height.get() / 0.08 * 2 + 1));
				}
			}
			player.setDeltaMovement(mode.index() == 1 ? player.getDeltaMovement().x : way.x * tempo, mode.index() == 1 ? height.get() * 2 : height.get(),
					mode.index() == 1 ? player.getDeltaMovement().z : way.z * tempo);
			way = way.scale(tempo);
			flying = true;
			return;
		}
		if (soft.on() && player.getDeltaMovement().y < -0.5) {
			player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, player.horizontalCollision));
		}
		if (player.onGround() || player.isInWater() || player.horizontalCollision) {
			setEnabled(false);
			return;
		}
		if (hold.on() && mode.index() != 1) {
			player.setDeltaMovement(way.x, player.getDeltaMovement().y, way.z);
		}
	}
}
