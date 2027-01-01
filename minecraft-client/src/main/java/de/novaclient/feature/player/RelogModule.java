package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public final class RelogModule extends OneShotModule {
	public RelogModule() {
		super("relog", "Relog", Category.PLAYER, "Eigene Taste: verlässt den Server und verbindet sich sofort neu (Relog Method).");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		ServerData server = client.getCurrentServer();
		if (server == null) {
			return fail("Geht nur auf einem Server");
		}
		setEnabled(false);
		client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
		ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()),
				client, ServerAddress.parseString(server.ip), server, false, null);
		return false;
	}
}
