package de.novaclient.ui.skin;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import de.novaclient.ui.clickgui.ClickGuiScreen;
import de.novaclient.ui.hudeditor.HudEditorScreen;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

/** The pause menu: all buttons on one plate, with the world, the time and the way to the client. */
public final class PauseMenu {
	private static final int HEADER = 46;
	private static int left;
	private static int top;
	private static int width;
	private static int height;

	private PauseMenu() {
	}

	public static List<Button> buttons(Screen screen) {
		Minecraft client = Minecraft.getInstance();
		return List.of(Button.builder(Component.literal("NOVA-Menü"), button -> client.setScreen(new ClickGuiScreen(screen))).width(98).build(),
				Button.builder(Component.literal("HUD-Editor"), button -> client.setScreen(new HudEditorScreen(new ClickGuiScreen(screen)))).width(98).build());
	}

	/** Puts the buttons of the client above the last row and everything into the middle of the window. */
	public static void arrange(Screen screen, List<? extends GuiEventListener> widgets, List<Button> own) {
		List<AbstractWidget> buttons = new ArrayList<>();
		for (GuiEventListener listener : widgets) {
			if (listener instanceof StringWidget title) {
				title.visible = false;
			} else if (listener instanceof AbstractWidget widget && !own.contains(widget)) {
				buttons.add(widget);
			}
		}
		if (buttons.isEmpty()) {
			return;
		}
		int right = 0;
		int bottom = 0;
		left = Integer.MAX_VALUE;
		top = Integer.MAX_VALUE;
		for (AbstractWidget widget : buttons) {
			left = Math.min(left, widget.getX());
			top = Math.min(top, widget.getY());
			right = Math.max(right, widget.getRight());
			bottom = Math.max(bottom, widget.getY());
		}
		for (AbstractWidget widget : buttons) {
			if (widget.getY() == bottom) {
				widget.setY(bottom + 24);
			}
		}
		own.get(0).setRectangle(98, 20, left, bottom);
		own.get(1).setRectangle(98, 20, right - 98, bottom);
		buttons.addAll(own);
		// A little wider, so that there is room for icons.
		int middle = (left + right) / 2;
		int half = 121;
		for (AbstractWidget widget : buttons) {
			if (widget.getWidth() > 120) {
				widget.setRectangle(2 * half + 4, widget.getHeight(), middle - half - 2, widget.getY());
			} else {
				widget.setRectangle(half, widget.getHeight(), widget.getX() < middle - 20 ? middle - half - 2 : middle + 2, widget.getY());
			}
		}
		left = middle - half - 2;
		right = middle + half + 2;
		bottom += 44;
		int shift = (screen.height - (bottom - top) - HEADER - 12) / 2 + HEADER - top;
		buttons.forEach(widget -> widget.setY(widget.getY() + shift));
		top += shift - HEADER;
		bottom += shift + 12;
		left -= 14;
		width = right + 14 - left;
		height = bottom - top;
	}

	public static void backdrop(GuiGraphics graphics) {
		Minecraft client = Minecraft.getInstance();
		Canvas canvas = Skin.begin(graphics);
		Skin.window(canvas, left, top, width, height);
		float middle = top + 23;
		canvas.shadow(left + 17, middle - 7, 14, 14, 7, 13, Colors.fade(Skin.accent(0), 0.5F));
		canvas.iconGradient(Icon.LOGO, left + 25, middle, 22, Colors.mix(Skin.accent(0), 0xFFFFFFFF, 0.3F), Skin.accent(1));
		canvas.textCentered(UiFont.SEMIBOLD, 11.5F, "Pause", left + 42, middle - 5, 0xFFFFFFFF);
		ServerData server = client.getCurrentServer();
		String place = server != null ? server.name : client.getSingleplayerServer() != null ? client.getSingleplayerServer().getWorldData().getLevelName() : "Mehrspieler";
		long played = client.player == null ? 0 : client.player.tickCount / 20;
		canvas.textCentered(UiFont.MEDIUM, 7.5F, UiFont.MEDIUM.fit(place, 7.5F, width - 120), left + 42, middle + 7, ThemeManager.MUTED);
		canvas.textRight(UiFont.SEMIBOLD, 10, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), left + width - 16, middle - 5, 0xFFFFFFFF);
		canvas.textRight(UiFont.MEDIUM, 7.5F, played >= 3600 ? played / 3600 + " h " + played / 60 % 60 + " min" : played / 60 + " min dabei", left + width - 16, middle + 7, ThemeManager.MUTED);
		canvas.gradientX(left + 14, top + HEADER - 7, width - 28, canvas.hairline(), 0, Colors.fade(Skin.accent(0), 0.7F), 0x10FFFFFF);
		canvas.end();
	}
}
