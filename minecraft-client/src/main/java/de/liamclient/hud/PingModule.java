package de.liamclient.hud;

import de.liamclient.module.TextHudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class PingModule extends TextHudModule {
	public PingModule() {
		super("ping", "Ping", true, 0.01, 0.23);
	}

	@Override
	protected String text(Minecraft client) {
		PlayerInfo info = client.player == null || client.getConnection() == null
				? null
				: client.getConnection().getPlayerInfo(client.player.getUUID());
		return "Ping: " + (info == null ? 0 : info.getLatency()) + " ms";
	}
}
