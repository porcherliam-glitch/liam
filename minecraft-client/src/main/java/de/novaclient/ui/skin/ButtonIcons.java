package de.novaclient.ui.skin;

import java.util.Map;

import de.novaclient.Modules;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Little pictures on the buttons of the game, found by what the button says. */
public final class ButtonIcons {
	private static final Map<String, String> ICONS = Map.<String, String>ofEntries(
			Map.entry("menu.singleplayer", "user-round"), Map.entry("menu.multiplayer", "users-round"), Map.entry("menu.online", "globe"), Map.entry("menu.options", "settings"),
			Map.entry("menu.quit", "power"), Map.entry("menu.returnToGame", "play"), Map.entry("gui.advancements", "trophy"), Map.entry("gui.stats", "chart-column-increasing"),
			Map.entry("menu.sendFeedback", "message-square"), Map.entry("menu.reportBugs", "bug"), Map.entry("menu.feedback", "message-square"), Map.entry("menu.shareToLan", "globe"),
			Map.entry("menu.playerReporting", "users"), Map.entry("menu.returnToMenu", "log-out"), Map.entry("menu.disconnect", "log-out"), Map.entry("menu.server_links", "link"),
			Map.entry("options.skinCustomisation", "shirt"), Map.entry("options.sounds", "volume-2"), Map.entry("options.video", "monitor"), Map.entry("options.controls", "keyboard"),
			Map.entry("options.language", "languages"), Map.entry("options.chat", "message-square"), Map.entry("options.resourcepack", "package"),
			Map.entry("options.accessibility", "accessibility"), Map.entry("options.telemetry", "chart-line"), Map.entry("options.credits_and_attribution", "info"),
			Map.entry("options.online", "globe"), Map.entry("options.mouse_settings", "mouse"), Map.entry("controls.keybinds", "keyboard"),
			Map.entry("gui.done", "check"), Map.entry("gui.cancel", "close"), Map.entry("gui.back", "chevron_left"), Map.entry("gui.proceed", "chevron_right"), Map.entry("gui.yes", "check"),
			Map.entry("gui.no", "close"), Map.entry("selectWorld.create", "plus"), Map.entry("selectWorld.select", "play"), Map.entry("selectWorld.edit", "edit"),
			Map.entry("selectWorld.delete", "trash"), Map.entry("selectWorld.recreate", "copy"), Map.entry("selectServer.select", "play"), Map.entry("selectServer.direct", "link"),
			Map.entry("selectServer.add", "plus"), Map.entry("selectServer.edit", "edit"), Map.entry("selectServer.delete", "trash"), Map.entry("selectServer.refresh", "refresh-cw"),
			Map.entry("deathScreen.respawn", "refresh-ccw"), Map.entry("deathScreen.titleScreen", "log-out"), Map.entry("deathScreen.spectate", "eye"), Map.entry("controls.reset", "reset"),
			Map.entry("controls.resetAll", "reset"), Map.entry("pack.openFolder", "folder"), Map.entry("NOVA-Menü", "logo"), Map.entry("HUD-Editor", "hud"));

	private ButtonIcons() {
	}

	/** The translation key of a text, or the text itself. */
	static String key(Component message) {
		return message.getContents() instanceof TranslatableContents text ? text.getKey() : message.getString();
	}

	public static void draw(GuiGraphics graphics, AbstractWidget widget) {
		if (!Modules.GUI_THEME.windows() || widget.getWidth() < 90) {
			return;
		}
		String icon = ICONS.get(key(widget.getMessage()));
		if (icon == null) {
			return;
		}
		float half = Minecraft.getInstance().font.width(widget.getMessage()) / 2F;
		float x = widget.getX() + 12;
		if (widget.getWidth() / 2F - half < 20) {
			return; // No room beside the text
		}
		float alpha = widget.getAlpha() * (widget.isActive() ? 1 : 0.45F);
		Canvas canvas = Skin.begin(graphics);
		canvas.icon(icon, x, widget.getY() + widget.getHeight() / 2F, 11, Colors.fade(widget.isHoveredOrFocused() && widget.isActive() ? 0xFFFFFFFF : Colors.mix(Skin.accent(0), 0xFFFFFFFF, 0.45F), alpha));
		canvas.end();
	}
}
