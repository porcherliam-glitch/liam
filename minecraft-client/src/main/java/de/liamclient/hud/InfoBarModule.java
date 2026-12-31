package de.liamclient.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import de.liamclient.LiamClient;
import de.liamclient.gui.Draw;
import de.liamclient.gui.Theme;
import de.liamclient.module.HudModule;
import de.liamclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;

/** The bar at the top: client name, ping, FPS, server, player and time. */
public final class InfoBarModule extends HudModule {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final int GAP = 9;

	private final BoolSetting ping = bool("ping", "Ping", true);
	private final BoolSetting fps = bool("fps", "FPS", true);
	private final BoolSetting server = bool("server", "Server", true);
	private final BoolSetting player = bool("player", "Spielername", true);
	private final BoolSetting time = bool("time", "Uhrzeit", true);

	public InfoBarModule() {
		super("info_bar", "Info-Leiste", "Ping, FPS, Server, Name und Uhrzeit.", 0.5, 0.01);
	}

	@Override
	public int width(Minecraft client, boolean preview) {
		int width = 16;
		for (String part : parts(client)) {
			width += client.font.width(part) + GAP;
		}
		return width + client.font.width("LC");
	}

	@Override
	public int height(Minecraft client, boolean preview) {
		return 16;
	}

	@Override
	public void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview) {
		Draw.pill(graphics, x, y, width(client, preview), 16);
		int textX = x + 8;
		graphics.drawString(client.font, "LC", textX, y + 4, Theme.accent());
		textX += client.font.width("LC") + GAP;
		for (String part : parts(client)) {
			graphics.drawString(client.font, part, textX, y + 4, Theme.TEXT);
			textX += client.font.width(part) + GAP;
		}
	}

	private List<String> parts(Minecraft client) {
		List<String> parts = new ArrayList<>();
		if (ping.on()) {
			PlayerInfo info = client.player == null || client.getConnection() == null
					? null
					: client.getConnection().getPlayerInfo(client.player.getUUID());
			parts.add((info == null ? 0 : info.getLatency()) + " ms");
		}
		if (fps.on()) {
			parts.add(client.getFps() + " FPS");
		}
		if (server.on()) {
			ServerData data = client.getCurrentServer();
			parts.add(data == null ? "Einzelspieler" : data.ip);
		}
		if (player.on()) {
			parts.add(client.getUser().getName());
		}
		if (time.on()) {
			parts.add(LocalTime.now().format(TIME));
		}
		if (parts.isEmpty()) {
			parts.add(LiamClient.NAME);
		}
		return parts;
	}
}
