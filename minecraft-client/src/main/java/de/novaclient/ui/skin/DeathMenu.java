package de.novaclient.ui.skin;

import java.util.List;

import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.gui.components.Button;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The window after a death. */
public final class DeathMenu {
	private static final int WIDTH = 262;
	private static final int HEIGHT = 168;
	private static final float[][] EMBERS = new float[46][];
	private static float began;

	private DeathMenu() {
	}

	private static String place(LocalPlayer player) {
		return player.getBlockX() + " " + player.getBlockY() + " " + player.getBlockZ();
	}

	/** One more button, and all of them in a row below the text. */
	public static Button arrange(Screen screen, List<? extends GuiEventListener> widgets, LocalPlayer player) {
		began = AnimationManager.time();
		int left = (screen.width - WIDTH) / 2;
		int top = (screen.height - HEIGHT) / 2;
		int row = 0;
		for (GuiEventListener listener : widgets) {
			if (listener instanceof AbstractWidget widget) {
				// The first one leads back into the game and gets the whole width
				if (row == 0) {
					widget.setRectangle(WIDTH - 28, 22, left + 14, top + HEIGHT - 60);
				} else {
					widget.setRectangle((WIDTH - 32) / 2, 20, left + 14 + (row - 1) * ((WIDTH - 32) / 2 + 4), top + HEIGHT - 33);
				}
				row++;
			}
		}
		Button copy = Button.builder(Component.literal("Todesort kopieren"), button -> {
			Minecraft.getInstance().keyboardHandler.setClipboard(place(player));
			Toasts.success("Todesort kopiert", place(player));
		}).build();
		copy.setRectangle((WIDTH - 32) / 2, 20, left + 14 + (row - 1) * ((WIDTH - 32) / 2 + 4), top + HEIGHT - 33);
		return copy;
	}

	public static void backdrop(GuiGraphics graphics, Screen screen, Component cause, boolean hardcore, LocalPlayer player) {
		Canvas canvas = Skin.begin(graphics);
		float time = AnimationManager.time() - began;
		float come = Anim.easeOut(Mth.clamp(time * 1.6F, 0, 1));
		canvas.gradientY(0, 0, screen.width, screen.height, 0, Colors.fade(0xFF2A0008, 0.55F * come), Colors.fade(0xFF5A0010, 0.80F * come));
		canvas.spot(0, 0, screen.width, screen.height, 0, 0, screen.width / 2F, screen.height * 0.45F, screen.width * 0.42F, Colors.fade(0xFF000000, 0.55F * come));
		// Embers rise slowly behind the window
		for (int i = 0; i < EMBERS.length; i++) {
			if (EMBERS[i] == null) {
				EMBERS[i] = new float[] {(float) Math.random(), (float) Math.random(), 0.03F + 0.06F * (float) Math.random(), 0.6F + 1.2F * (float) Math.random()};
			}
			float[] ember = EMBERS[i];
			float up = 1 - (ember[1] + time * ember[2]) % 1;
			float x = (ember[0] + 0.012F * Mth.sin(time * 1.3F + i)) * screen.width;
			canvas.shadow(x, up * screen.height, ember[3], ember[3], ember[3] / 2, 4, Colors.fade(0xFFFF6A2A, 0.8F * up * come));
			canvas.circle(x + ember[3] / 2, up * screen.height + ember[3] / 2, ember[3] / 2, Colors.fade(0xFFFFB05A, up * come));
		}
		float left = (screen.width - WIDTH) / 2F;
		float top = (screen.height - HEIGHT) / 2F;
		canvas.save();
		canvas.opacity(come);
		float beat = 0.5F + 0.5F * Mth.sin(time * 2.4F);
		canvas.shadow(left, top, WIDTH, HEIGHT, 8, 26, Colors.fade(0xFFFF2A3C, 0.30F + 0.14F * beat));
		Skin.window(canvas, left, top, WIDTH, HEIGHT);
		canvas.spot(left, top, WIDTH, HEIGHT, 7, 0, screen.width / 2F, top, 130, 0x40FF2A3C);
		canvas.outlineGradient(left, top, WIDTH, HEIGHT, 7, canvas.hairline() * 2, Colors.fade(0xFFFF4D5E, 0.9F), Colors.fade(0xFFFF4D5E, 0.15F));
		float middle = screen.width / 2F;
		float pop = 1 + 0.5F * (1 - Mth.clamp(time * 3, 0, 1));
		canvas.shadow(middle - 9, top + 12, 18, 18, 9, 14, Colors.fade(0xFFFF2A3C, 0.6F));
		canvas.iconGradient("skull", middle, top + 21, 24 * pop, 0xFFFF8A94, 0xFFFF2A3C);
		canvas.textMiddle(UiFont.SEMIBOLD, 16, hardcore ? "Spiel vorbei" : "Du bist gestorben", middle, top + 44, 0xFFFFFFFF);
		if (cause != null) {
			canvas.textMiddle(UiFont.MEDIUM, 8.5F, UiFont.MEDIUM.fit(cause.getString(), 8.5F, WIDTH - 30), middle, top + 59, 0xFFFFC3C8);
		}
		int minutes = player.tickCount / 1200;
		String[][] facts = {{"map-pin", place(player), "Ort"}, {"hourglass", minutes < 1 ? player.tickCount / 20 + " Sek." : minutes + " Min.", "Gelebt"}, {"trophy", String.valueOf(player.getScore()), "Punkte"}};
		float wide = (WIDTH - 36) / 3F;
		for (int i = 0; i < 3; i++) {
			float x = left + 14 + i * (wide + 4);
			canvas.rect(x, top + 70, wide, 30, 6, 0x14FFFFFF);
			canvas.outline(x, top + 70, wide, 30, 6, canvas.hairline(), 0x1CFFFFFF);
			canvas.icon(facts[i][0], x + 11, top + 85, 10, 0xFFFF8A94);
			canvas.textCentered(UiFont.SEMIBOLD, 8, UiFont.SEMIBOLD.fit(facts[i][1], 8, wide - 22), x + 20, top + 80.5F, 0xFFFFFFFF);
			canvas.textCentered(UiFont.MEDIUM, 6.5F, facts[i][2], x + 20, top + 90, ThemeManager.MUTED);
		}
		canvas.restore();
		canvas.end();
	}
}
