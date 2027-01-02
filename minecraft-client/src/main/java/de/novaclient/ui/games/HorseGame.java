package de.novaclient.ui.games;

import java.util.Arrays;

import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.util.Mth;

final class HorseGame extends Game {
	private static final String[] NAMES = {"Blitz", "Nebel", "Komet", "Karotte", "Mond"};
	private static final int[] COLORS = {0xFFFFC04D, 0xFF8FD0FF, 0xFFFF6A5A, 0xFFFF9A3C, 0xFFB79CFF};

	private final float[] way = new float[5];
	private final float[] speed = new float[5];
	private int chosen = -1;
	private boolean running;

	HorseGame() {
		super("Pferderennen", "trophy", "Wähle ein Pferd. Alle haben genau die gleiche Chance.");
		for (int i = 0; i < 5; i++) {
			int horse = i;
			button(NAMES[i], () -> start(horse));
		}
	}

	private void start(int horse) {
		if (!running) {
			chosen = horse;
			running = true;
			message = "";
			Arrays.fill(way, 0);
		}
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		if (running) {
			float delta = Math.min(0.05F, AnimationManager.delta());
			int winner = -1;
			for (int i = 0; i < 5; i++) {
				speed[i] += (0.10F + RANDOM.nextFloat() * 0.34F - speed[i]) * delta * 3;
				way[i] += speed[i] * delta;
				if (way[i] >= 1 && (winner < 0 || way[i] > way[winner])) {
					winner = i;
				}
			}
			if (winner >= 0) {
				running = false;
				if (winner == chosen) {
					won(NAMES[winner] + " gewinnt, dein Pferd!");
				} else {
					lost(NAMES[winner] + " gewinnt");
				}
			}
		}
		Canvas canvas = ui.canvas();
		float row = height / 5;
		for (int i = 0; i < 5; i++) {
			float top = y + i * row;
			canvas.rect(x, top + 3, width, row - 6, 8, i == chosen ? Colors.fade(COLORS[i], 0.16F) : 0x10FFFFFF);
			canvas.textCentered(UiFont.MEDIUM, 11, NAMES[i], x + 10, top + row / 2, i == chosen ? ThemeManager.TEXT : ThemeManager.MUTED);
			float track = width - 110;
			float spot = x + 80 + Math.min(1, way[i]) * track;
			canvas.gradientX(x + 80, top + row / 2 - 1.5F, Math.max(1, spot - x - 80), 3, 1.5F, Colors.fade(COLORS[i], 0), COLORS[i]);
			float hop = running ? 3 * Math.abs(Mth.sin(way[i] * 60)) : 0;
			canvas.circle(spot + 6, top + row / 2 - hop, 9, COLORS[i]);
			canvas.textMiddle(UiFont.SEMIBOLD, 10, String.valueOf(i + 1), spot + 6, top + row / 2 - hop, 0xFF1A1626);
		}
		canvas.rect(x + width - 24, y, 2, height, 0, 0x60FFFFFF);
	}
}
