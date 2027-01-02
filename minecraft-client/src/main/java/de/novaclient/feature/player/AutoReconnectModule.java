package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.skin.Skin;
import de.novaclient.ui.theme.ThemeManager;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public final class AutoReconnectModule extends Module {
	private final NumberSetting delay = number("delay", "Warten (Sek.)", 5, 1, 60, 1);
	private final NumberSetting tries = number("tries", "Höchstens so oft (0 = immer)", 0, 0, 50, 1);
	private final BoolSetting longer = bool("longer", "Nach jedem Versuch länger warten", true);
	private ServerData lastServer;
	private int tried;
	private int waited;

	private final BoolSetting show = bool("show", "Restzeit auf dem Bildschirm zeigen", true);

	public AutoReconnectModule() {
		super("auto_reconnect", "AutoReconnect", Category.PLAYER, "Verbindet sich nach einem Rauswurf neu und zeigt, wie lange es noch dauert.");
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof DisconnectedScreen) {
				ScreenEvents.afterRender(screen).register((shown, graphics, mouseX, mouseY, delta) -> drawCountdown(client, graphics));
			}
		});
	}

	private int whole() {
		return Math.round(delay.asInt() * 20 * (longer.on() ? Math.min(6, 1 + tried) : 1));
	}

	private void drawCountdown(Minecraft client, GuiGraphics graphics) {
		if (!isEnabled() || !show.on() || lastServer == null || tries.asInt() > 0 && tried >= tries.asInt()) {
			return;
		}
		Canvas canvas = Skin.canvas(graphics);
		float x = graphics.guiWidth() / 2F;
		float y = 46;
		float share = Math.min(1, waited / (float) whole());
		canvas.circle(x, y, 20, 0xD80B0C14);
		canvas.arc(x, y, 20, 3, 0, 1, 0x30FFFFFF, 0x30FFFFFF);
		canvas.arc(x, y, 20, 3, 0, share, ThemeManager.primary(), ThemeManager.secondary());
		canvas.textMiddle(UiFont.SEMIBOLD, 13, String.valueOf(Math.max(1, (whole() - waited + 19) / 20)), x, y, 0xFFFFFFFF);
		canvas.textMiddle(UiFont.MEDIUM, 9, "Neu verbinden mit " + lastServer.name + (tried > 0 ? ", Versuch " + (tried + 1) : ""), x, y + 32, ThemeManager.MUTED);
		canvas.end();
	}

	@Override
	public void alwaysTick(Minecraft client) {
		if (client.getCurrentServer() != null && client.level != null) {
			lastServer = client.getCurrentServer();
			tried = 0;
		}
		if (!isEnabled() || lastServer == null || !(client.screen instanceof DisconnectedScreen)) {
			waited = 0;
			return;
		}
		if (tries.asInt() > 0 && tried >= tries.asInt()) {
			return;
		}
		if (++waited >= whole()) {
			waited = 0;
			tried++;
			ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()), client,
					ServerAddress.parseString(lastServer.ip), lastServer, false, null);
		}
	}
}
