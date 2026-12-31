package de.novaclient.feature.hud;

import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;

/** Address, ping and number of players of the server. */
public final class ServerInfoModule extends TextHudModule {
	private final BoolSetting ping = bool("ping", "Ping", true);
	private final BoolSetting players = bool("players", "Spieler online", true);

	public ServerInfoModule() {
		super("server_info", "Server-Info", "Adresse, Ping und Spielerzahl des Servers.", Icon.SERVER, 0.008, 0.104, false);
	}

	static String address(Minecraft client) {
		ServerData server = client.getCurrentServer();
		return server == null ? "Einzelspieler" : server.ip;
	}

	/** Delay in milliseconds as the server measured it. */
	static int ping(Minecraft client) {
		PlayerInfo info = client.player == null || client.getConnection() == null ? null
				: client.getConnection().getPlayerInfo(client.player.getUUID());
		return info == null ? 0 : info.getLatency();
	}

	@Override
	protected String text(Minecraft client) {
		StringBuilder text = new StringBuilder(address(client));
		if (ping.on()) {
			text.append("  ·  ").append(ping(client)).append(" ms");
		}
		if (players.on() && client.getConnection() != null) {
			text.append("  ·  ").append(client.getConnection().getOnlinePlayers().size()).append(" online");
		}
		return text.toString();
	}
}
