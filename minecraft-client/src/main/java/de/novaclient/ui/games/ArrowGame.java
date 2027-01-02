package de.novaclient.ui.games;

import de.novaclient.fx.SoundFx;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

final class ArrowGame extends Game {
	private static final float ROUND = 20;

	private float targetX = 0.5F;
	private float targetY = 0.5F;
	private float left;
	private float age;
	private float areaWidth;
	private float areaHeight;

	ArrowGame() {
		super("Pfeil-Spiel", "target", "Triff in 20 Sekunden so viele Zielscheiben wie möglich.");
		button("Start", () -> {
			left = ROUND;
			streak = 0;
			message = "";
			next();
		});
	}

	private void next() {
		targetX = 0.08F + RANDOM.nextFloat() * 0.84F;
		targetY = 0.14F + RANDOM.nextFloat() * 0.72F;
		age = 0;
	}

	private float radius() {
		return 26 - Math.min(12, age * 9);
	}

	@Override
	void click(float x, float y) {
		if (left <= 0) {
			return;
		}
		float dx = x - targetX * areaWidth;
		float dy = y - targetY * areaHeight;
		if (dx * dx + dy * dy <= radius() * radius()) {
			streak++;
			result(streak);
			SoundFx.menu("select");
			next();
		}
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		areaWidth = width;
		areaHeight = height;
		Canvas canvas = ui.canvas();
		canvas.rect(x, y, width, height, 12, 0x14FFFFFF);
		if (left <= 0) {
			canvas.textMiddle(UiFont.MEDIUM, 12, "Drück auf Start", x + width / 2, y + height / 2, ThemeManager.MUTED);
			return;
		}
		left -= AnimationManager.delta();
		age += AnimationManager.delta();
		if (age > 2) {
			next();
		}
		if (left <= 0) {
			say(streak + " Treffer");
		}
		float radius = radius();
		int[] colors = {0xFFF4F4FA, 0xFFE2405E, 0xFFF4F4FA, 0xFFE2405E};
		for (int i = 0; i < 4; i++) {
			canvas.circle(x + targetX * width, y + targetY * height, radius * (4 - i) / 4, colors[i]);
		}
		canvas.rect(x, y + height - 4, width * left / ROUND, 4, 2, ThemeManager.accent(0));
	}

	@Override
	String counts() {
		return "Treffer";
	}
}
