package de.novaclient.ui.games;

import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import net.minecraft.util.Mth;

final class FishingGame extends Game {
	private float zone = 0.5F;
	private float zoneWidth = 0.22F;
	private float speed = 0.9F;
	private float time;

	FishingGame() {
		super("Angel-Spiel", "fish-symbol", "Zieh genau dann, wenn der Haken im hellen Feld ist.");
		button("Ziehen!", this::pull);
	}

	private float hook() {
		return 0.5F + 0.5F * Mth.sin(time * speed * 2.4F);
	}

	private void pull() {
		if (Math.abs(hook() - zone) <= zoneWidth / 2) {
			won("Ein Fisch!");
			speed = Math.min(2.6F, speed + 0.12F);
			zoneWidth = Math.max(0.08F, zoneWidth - 0.012F);
		} else {
			lost("Entwischt");
			speed = 0.9F;
			zoneWidth = 0.22F;
		}
		zone = 0.15F + RANDOM.nextFloat() * 0.7F;
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		time += AnimationManager.delta();
		Canvas canvas = ui.canvas();
		float bar = width - 40;
		float top = y + height / 2 - 14;
		canvas.rect(x + 20, top, bar, 28, 14, 0xFF11304A);
		canvas.gradientX(x + 20 + (zone - zoneWidth / 2) * bar, top, zoneWidth * bar, 28, 10, 0xFF3BFFB0, 0xFF3FC8E8);
		float spot = x + 20 + hook() * bar;
		canvas.shadow(spot - 3, top - 8, 6, 44, 3, 10, 0xA0FFFFFF);
		canvas.rect(spot - 2, top - 8, 4, 44, 2, 0xFFFFFFFF);
		canvas.line(spot, top - 8, x + width / 2, y + 6, 1, 0, 0x50FFFFFF);
	}
}
