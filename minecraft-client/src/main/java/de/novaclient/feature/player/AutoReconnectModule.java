package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public final class AutoReconnectModule extends Module {
	private final NumberSetting delay = number("delay", "Warten (Sek.)", 5, 1, 60, 1);
	private ServerData lastServer;
	private int waited;

	public AutoReconnectModule() {
		super("auto_reconnect", "AutoReconnect", Category.PLAYER, "Verbindet sich nach einem Rauswurf neu.");
	}

	@Override
	public void alwaysTick(Minecraft client) {
		if (client.getCurrentServer() != null && client.level != null) {
			lastServer = client.getCurrentServer();
		}
		if (!isEnabled() || lastServer == null || !(client.screen instanceof DisconnectedScreen)) {
			waited = 0;
			return;
		}
		if (++waited >= delay.asInt() * 20) {
			waited = 0;
			ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()), client,
					ServerAddress.parseString(lastServer.ip), lastServer, false, null);
		}
	}
}
