package de.novaclient.feature.hud;

import java.util.Locale;

import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.ServerClock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;

/** Address, ping and number of players of the server. */
public final class ServerInfoModule extends TextHudModule {
	private final BoolSetting ping = bool("ping", "Ping", true);
	private final BoolSetting tps = bool("tps", "Tempo des Servers (TPS, 20 ist gut)", true);
	private final BoolSetting players = bool("players", "Spieler online", true);

	public ServerInfoModule() {
		super("server_info", "Server-Info", "Adresse, Ping, Tempo (TPS) und Spielerzahl des Servers.", 0.008, 0.104, false);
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
		if (tps.on()) {
			text.append("  ·  ").append(String.format(Locale.GERMANY, "%.1f", ServerClock.tps()).replace(",0", "")).append(" TPS");
		}
		if (players.on() && client.getConnection() != null) {
			text.append("  ·  ").append(client.getConnection().getOnlinePlayers().size()).append(" online");
		}
		return text.toString();
	}

	@Override
	protected boolean plain() {
		return true;
	}

	/** Green for a good connection, red for a bad one. */
	@Override
	protected int tint(Minecraft client) {
		int delay = ping(client);
		return ServerClock.silence() > 4 && client.getCurrentServer() != null || delay > 220 || ServerClock.tps() < 12 ? ThemeManager.ERROR
				: delay > 110 || ServerClock.tps() < 17 ? ThemeManager.WARNING : ThemeManager.SUCCESS;
	}
}
