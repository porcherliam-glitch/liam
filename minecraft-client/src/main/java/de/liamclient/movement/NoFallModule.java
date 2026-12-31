package de.liamclient.movement;

import de.liamclient.module.Category;
import de.liamclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

public final class NoFallModule extends Module {
	public NoFallModule() {
		super("no_fall", "NoFall", Category.MOVEMENT, "Kein Fallschaden.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.player.fallDistance > 2 && !client.player.isFallFlying()) {
			client.player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, client.player.horizontalCollision));
		}
	}
}
