package de.novaclient.ui.games;

import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

final class HigherLowerGame extends Game {
	private static final String[] NAMES = {"", "A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "B", "D", "K"};

	private int card = 1 + RANDOM.nextInt(13);
	private int last;
	private float turned = 1;

	HigherLowerGame() {
		super("Höher oder Tiefer", "arrow-up-down", "Ist die nächste Karte höher oder tiefer? Gleich zählt als richtig.");
		button("Höher", () -> guess(1));
		button("Tiefer", () -> guess(-1));
	}

	private void guess(int way) {
		last = card;
		card = 1 + RANDOM.nextInt(13);
		turned = 0;
		if ((card - last) * way >= 0) {
			won("Richtig!");
		} else {
			lost("Leider falsch");
		}
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		turned = Math.min(1, turned + AnimationManager.delta() * 4);
		if (last > 0) {
			card(ui.canvas(), last, x + width / 2 - 112, y + height / 2 - 62, 84, 124, 0.45F, 1);
		}
		card(ui.canvas(), card, x + width / 2 - 42, y + height / 2 - 70, 100, 146, 1, turned);
	}

	private static void card(Canvas canvas, int value, float x, float y, float width, float height, float strength, float turned) {
		float shown = width * Math.abs(turned * 2 - 1);
		x += (width - shown) / 2;
		canvas.shadow(x, y + 6, shown, height, 10, 16, Colors.fade(0xA0000000, strength));
		if (turned < 0.5F) {
			canvas.gradientDiagonal(x, y, shown, height, 10, ThemeManager.accent(0), ThemeManager.accent(1));
			return;
		}
		canvas.rect(x, y, shown, height, 10, Colors.fade(0xFFF4F4FA, strength));
		if (shown > width * 0.6F) {
			int ink = Colors.fade(value % 2 == 0 ? 0xFFD63A5E : 0xFF232538, strength);
			canvas.textMiddle(UiFont.SEMIBOLD, height * 0.34F, NAMES[value], x + shown / 2, y + height / 2, ink);
			canvas.textCentered(UiFont.SEMIBOLD, height * 0.11F, NAMES[value], x + 8, y + 14, ink);
		}
	}
}
