package de.novaclient.ui.games;

import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import net.minecraft.util.Mth;

final class EvenOddGame extends Game {
	private int dice = 1 + RANDOM.nextInt(6);
	private int shown = dice;
	private float rolling;
	private int guess;

	EvenOddGame() {
		super("Gerade oder Ungerade", "dices", "Rate, was der Würfel zeigt.");
		button("Gerade", () -> roll(0));
		button("Ungerade", () -> roll(1));
	}

	private void roll(int wanted) {
		if (rolling <= 0) {
			guess = wanted;
			dice = 1 + RANDOM.nextInt(6);
			rolling = 0.8F;
			message = "";
		}
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		if (rolling > 0) {
			rolling -= AnimationManager.delta();
			shown = 1 + (int) (AnimationManager.time() * 14) % 6;
			if (rolling <= 0) {
				shown = dice;
				if (dice % 2 == guess) {
					won("Richtig, eine " + dice);
				} else {
					lost("Leider eine " + dice);
				}
			}
		}
		Canvas canvas = ui.canvas();
		float size = 112;
		float left = x + (width - size) / 2;
		float top = y + (height - size) / 2 - (rolling > 0 ? 14 * Math.abs(Mth.sin(rolling * 12)) : 0);
		canvas.shadow(left, top + 8, size, size, 22, 20, 0xA0000000);
		canvas.gradientDiagonal(left, top, size, size, 22, 0xFFFDFDFF, 0xFFD9DBEA);
		float[][] dots = {{}, {0, 0}, {-1, -1, 1, 1}, {-1, -1, 0, 0, 1, 1}, {-1, -1, 1, -1, -1, 1, 1, 1}, {-1, -1, 1, -1, 0, 0, -1, 1, 1, 1}, {-1, -1, 1, -1, -1, 0, 1, 0, -1, 1, 1, 1}};
		for (int i = 0; i < dots[shown].length; i += 2) {
			canvas.circle(left + size / 2 + dots[shown][i] * 29, top + size / 2 + dots[shown][i + 1] * 29, 9.5F, 0xFF2A2547);
		}
	}
}
