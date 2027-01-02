package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public final class RelogModule extends OneShotModule {
	private static ServerData planned;
	private static long plannedAt;
	private final NumberSetting seconds = number("seconds", "Dazwischen warten (Sek.)", 0, 0, 30, 1);

	public RelogModule() {
		super("relog", "Relog", Category.PLAYER, "Eigene Taste: verlässt den Server und verbindet sich sofort oder nach ein paar Sekunden neu (Relog Method).");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		ServerData server = client.getCurrentServer();
		if (server == null) {
			return fail("Geht nur auf einem Server");
		}
		setEnabled(false);
		client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
		if (seconds.get() > 0) {
			planned = server;
			plannedAt = System.currentTimeMillis() + seconds.asInt() * 1000L;
			client.setScreen(new JoinMultiplayerScreen(new TitleScreen()));
			return false;
		}
		connect(client, server);
		return false;
	}

	/** Comes back when the time is over. */
	@Override
	public void alwaysTick(Minecraft client) {
		if (planned != null && System.currentTimeMillis() > plannedAt) {
			ServerData server = planned;
			planned = null;
			if (client.level == null) {
				connect(client, server);
			}
		}
	}

	private static void connect(Minecraft client, ServerData server) {
		ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()),
				client, ServerAddress.parseString(server.ip), server, false, null);
	}
}
