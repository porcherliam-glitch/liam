package de.novaclient.ui.games;

import org.lwjgl.glfw.GLFW;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** Click as soon as the color changes. */
final class ReactionGame extends Game {
	private float wait;
	private float green;
	private int last = -1;
	private int record;

	ReactionGame() {
		super("Reaktion", "zap", "Klick in das Feld, sobald es grün wird. Zu früh zählt nicht.");
		record = Records.get("Reaktion ms");
		button("Start", this::begin);
	}

	@Override
	String counts() {
		return "Unter 250 ms";
	}

	private void begin() {
		wait = 1.2F + RANDOM.nextFloat() * 2.8F;
		green = 0;
		message = "";
	}

	@Override
	void click(float x, float y) {
		if (wait > 0) {
			wait = 0;
			lost("Zu früh!");
		} else if (green > 0) {
			last = Math.round(green * 1000);
			green = 0;
			if (record == 0 || last < record) {
				record = last;
				Records.set("Reaktion ms", record);
			}
			if (last < 250) {
				won(last + " ms, sehr schnell!");
			} else {
				lost(last + " ms");
			}
		} else {
			begin();
		}
	}

	@Override
	boolean key(int key) {
		if (key == GLFW.GLFW_KEY_SPACE) {
			click(0, 0);
			return true;
		}
		return false;
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		Canvas canvas = ui.canvas();
		if (wait > 0) {
			wait -= AnimationManager.delta();
			if (wait <= 0) {
				green = 1.0E-4F;
			}
		} else if (green > 0) {
			green += AnimationManager.delta();
			if (green > 3) {
				green = 0;
				lost("Eingeschlafen?");
			}
		}
		int tint = wait > 0 ? 0xFFE0455F : green > 0 ? 0xFF35D07F : ThemeManager.accent(0);
		canvas.shadow(x + 20, y + 10, width - 40, height - 20, 18, green > 0 ? 40 : 18, Colors.fade(tint, green > 0 ? 0.7F : 0.3F));
		canvas.gradientDiagonal(x, y, width, height, 18, Colors.mix(tint, 0xFF0C0D15, 0.35F), Colors.mix(tint, 0xFF0C0D15, 0.62F));
		canvas.outline(x, y, width, height, 18, 1.4F, Colors.fade(Colors.mix(tint, 0xFFFFFFFF, 0.3F), 0.9F));
		canvas.textMiddle(UiFont.SEMIBOLD, 24, wait > 0 ? "Warte ..." : green > 0 ? "JETZT!" : last < 0 ? "Klick zum Start" : last + " ms", x + width / 2, y + height / 2 - 6, 0xFFFFFFFF);
		canvas.textMiddle(UiFont.MEDIUM, 11, record > 0 ? "Deine beste Zeit: " + record + " ms" : "Die meisten schaffen etwa 250 ms", x + width / 2, y + height / 2 + 22, 0xC8FFFFFF);
	}
}
