package de.novaclient.ui.skin;

import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.mixin.PlayerSkinWidgetAccessor;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.clickgui.ClickGuiScreen;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerSkinWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The main menu: logo and buttons on the left, your figure on the right. */
public final class TitleMenu {
	private static final int WIDTH = 176;
	private static final int HEIGHT = 22;
	private static final int STEP = 27;
	private static final List<String> ORDER = List.of("menu.singleplayer", "menu.multiplayer", "menu.online", "NOVA-Menü", "menu.options", "menu.quit");
	private static PlayerSkinWidget figure;
	private static int left;
	private static int top;
	private static float figureX;
	private static float figureBottom;
	private static final Anim APPEAR = new Anim(0);

	private TitleMenu() {
	}

	/** The button that leads to the menu of the client. */
	public static Button clientButton(Screen screen) {
		return Button.builder(Component.literal("NOVA-Menü"), button -> Minecraft.getInstance().setScreen(new ClickGuiScreen(screen))).width(WIDTH).build();
	}

	/** Your figure; it looks at the mouse. */
	public static PlayerSkinWidget figure(Screen screen) {
		Minecraft client = Minecraft.getInstance();
		int height = Math.min(210, Math.round(screen.height * 0.64F));
		figure = new PlayerSkinWidget(Math.round(height * 0.7F), height, client.getEntityModels(), client.getSkinManager().createLookup(client.getGameProfile(), false));
		figure.active = false;
		return figure;
	}

	/** Moves the buttons of the game to their new places. Buttons of other mods stay where they are. */
	public static void arrange(Screen screen, List<? extends GuiEventListener> widgets) {
		left = Math.max(20, Math.round(screen.width * 0.075F));
		int buttons = ORDER.size() * STEP;
		top = Math.max(8, (screen.height - buttons - 52) / 2);
		int first = top + 56;
		int corner = screen.width - 30;
		for (GuiEventListener listener : widgets) {
			if (!(listener instanceof AbstractWidget widget)) {
				continue;
			}
			String key = ButtonIcons.key(widget.getMessage());
			int place = ORDER.indexOf(key);
			if (place >= 0) {
				widget.setRectangle(WIDTH, HEIGHT, left, first + place * STEP);
			} else if (key.equals("options.language") || key.equals("options.accessibility")) {
				widget.setPosition(corner, 10);
				corner -= 25;
			} else if (key.equals("Create Test World")) {
				widget.setRectangle(WIDTH, 14, left, first + ORDER.size() * STEP);
			}
		}
		if (figure != null) {
			figureX = screen.width * 0.74F;
			figureBottom = (screen.height + figure.getHeight()) / 2F - 8;
			figure.setPosition(Math.round(figureX - figure.getWidth() / 2F), Math.round(figureBottom - figure.getHeight()));
		}
		APPEAR.set(0);
	}

	/** Everything behind the buttons and the figure. */
	public static void backdrop(GuiGraphics graphics, int width, int height, int mouseX, int mouseY) {
		float appear = Anim.easeOut(APPEAR.to(1, 0.7F));
		Canvas canvas = Skin.begin(graphics);
		canvas.gradientX(0, 0, width * 0.62F, height, 0, 0xE8060710, 0x00060710);
		canvas.gradientY(0, height - 40, width, 40, 0, 0x00060710, 0xA0060710);
		canvas.opacity(appear);

		// Light under the feet and around the body
		canvas.shadow(figureX - 34, figureBottom - 130, 68, 118, 34, 44, Colors.fade(Skin.accent(0), 0.30F));
		float wide = figure == null ? 90 : figure.getWidth() * 0.86F;
		canvas.shadow(figureX - wide / 2, figureBottom - 8, wide, 10, 5, 17, Colors.fade(Skin.accent(1), 0.8F));
		canvas.shadow(figureX - wide * 0.34F, figureBottom - 6, wide * 0.68F, 7, 3.5F, 7, 0xC0000000);
		int bright = Colors.mix(Skin.accent(0), 0xFFFFFFFF, 0.4F);
		canvas.gradientX(figureX - wide * 0.62F, figureBottom - 1, wide * 0.62F, 0.9F, 0, Colors.fade(bright, 0), bright);
		canvas.gradientX(figureX, figureBottom - 1, wide * 0.62F, 0.9F, 0, bright, Colors.fade(bright, 0));

		float logoX = left + 17 - (1 - appear) * 12;
		float middle = top + 20;
		canvas.shadow(logoX - 11, middle - 11, 22, 22, 11, 20, Colors.fade(Skin.accent(0), 0.6F));
		canvas.iconGradient(Icon.LOGO, logoX, middle, 38, Colors.mix(Skin.accent(0), 0xFFFFFFFF, 0.3F), Skin.accent(1));
		canvas.textGradient(UiFont.SEMIBOLD, 31, "NOVA", logoX + 27, middle + 7, 3, 0xFFFFFFFF, Colors.mix(Skin.accent(0), 0xFFFFFFFF, 0.35F));
		canvas.text(UiFont.MEDIUM, 7.5F, "Client " + NovaClient.version() + "  ·  Minecraft " + SharedConstants.getCurrentVersion().name(), logoX + 28, middle + 19, 0xFFB9BBCD);

		Minecraft client = Minecraft.getInstance();
		String name = client.getUser().getName();
		float half = UiFont.SEMIBOLD.width(name, 10) / 2 + 12;
		float plate = figureBottom + 9;
		canvas.rect(figureX - half, plate, half * 2, 18, 9, 0xB00A0B12);
		canvas.outlineGradient(figureX - half, plate, half * 2, 18, 9, canvas.hairline(), Colors.fade(Skin.accent(0), 0.8F), 0x30FFFFFF);
		canvas.textMiddle(UiFont.SEMIBOLD, 10, name, figureX, plate + 9, 0xFFFFFFFF);
		canvas.end();

		if (figure != null) {
			PlayerSkinWidgetAccessor turning = (PlayerSkinWidgetAccessor) figure;
			float dx = (figureX - mouseX) / width;
			float dy = (figureBottom - figure.getHeight() * 0.8F - mouseY) / height;
			turning.nova$turn(Mth.clamp(dx * 70, -60, 60));
			turning.nova$tilt(Mth.clamp(dy * 24, -18, 18));
		}
	}
}
