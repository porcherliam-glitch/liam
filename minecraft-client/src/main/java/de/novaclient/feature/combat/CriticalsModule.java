package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Every hit from the ground becomes a critical one. */
public final class CriticalsModule extends Module {
	private final ModeSetting type = mode("type", "Art", "Unsichtbar", "Kleiner Sprung");

	public CriticalsModule() {
		super("criticals", "Criticals", Category.COMBAT, "Jeder Treffer wird ein kritischer Treffer.");
	}

	/** Called right before the attack is sent. */
	public void beforeAttack(Minecraft client, Entity target) {
		LocalPlayer player = client.player;
		if (!isEnabled() || !(target instanceof LivingEntity) || !player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger()) {
			return;
		}
		if (type.index() == 0) {
			// The server thinks you are falling for a moment.
			Vec3 at = player.position();
			player.connection.send(new ServerboundMovePlayerPacket.Pos(at.add(0, 0.0625, 0), false, player.horizontalCollision));
			player.connection.send(new ServerboundMovePlayerPacket.Pos(at, false, player.horizontalCollision));
		} else {
			player.setDeltaMovement(player.getDeltaMovement().x, 0.25, player.getDeltaMovement().z);
		}
	}
}
