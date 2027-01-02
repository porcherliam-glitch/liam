package de.novaclient.feature.hud;

import java.util.Arrays;
import java.util.Locale;

import de.novaclient.Modules;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

public final class FpsModule extends TextHudModule {
	private static final int HISTORY = 400;

	private final ModeSetting show = mode("show", "Zeigen", "Nur FPS", "FPS und schlechteste 1 %", "FPS und Zeit pro Bild");
	private final BoolSetting curve = bool("curve", "Kurve zeigen", true);
	private final float[] times = new float[HISTORY];
	private int position;
	private long last;
	private String low = "";
	private int wait;

	public FpsModule() {
		super("fps", "FPS", "Bilder pro Sekunde, mit Kurve.", 0.008, 0.01, false);
	}

	@Override
	protected String text(Minecraft client) {
		String fps = Modules.FAKE_FPS.change(client.getFps()) + " FPS";
		if (show.index() == 0 && !curve.on()) {
			return fps;
		}
		long now = System.nanoTime();
		if (now - last > 200_000L) {
			times[position] = last == 0 ? 0 : Math.min(500, (now - last) / 1_000_000F);
			position = (position + 1) % HISTORY;
			last = now;
			// The numbers change calmly, not in every picture.
			if (--wait <= 0) {
				wait = Math.max(5, client.getFps() / 3);
				float[] sorted = times.clone();
				Arrays.sort(sorted);
				float worst = Math.max(0.1F, sorted[HISTORY - 1 - HISTORY / 100]);
				float middle = sorted[HISTORY / 2];
				low = show.index() == 1 ? "   1 %: " + Math.round(1000 / worst) : String.format(Locale.GERMANY, "   %.1f ms", middle);
			}
		}
		return show.index() == 0 ? fps : fps + low;
	}

	@Override
	protected int tint(Minecraft client) {
		int fps = client.getFps();
		return fps < 30 ? ThemeManager.ERROR : fps < 60 ? ThemeManager.WARNING : ThemeManager.accent(0);
	}

	@Override
	protected float extraWidth() {
		return curve.on() ? 58 : 0;
	}

	/** The last pictures as a line; low is smooth. */
	@Override
	protected void drawExtra(Canvas canvas, Minecraft client, float x, float width, float height) {
		int points = 24;
		float top = 8;
		float high = height - 16;
		float worst = 12;
		for (int i = 1; i <= points * 2; i++) {
			worst = Math.max(worst, times[Math.floorMod(position - i, HISTORY)]);
		}
		float lastX = 0;
		float lastY = 0;
		for (int i = 0; i <= points; i++) {
			int at = Math.floorMod(position - 1 - (points - i) * 2, HISTORY);
			float time = Math.max(times[at], times[Math.floorMod(at - 1, HISTORY)]);
			float px = x + 2 + (width - 12) * i / points;
			float py = top + high * Math.min(1, time / worst);
			if (i > 0) {
				canvas.line(lastX, top + high - (lastY - top), px, top + high - (py - top), 1.4F, 0, Colors.fade(ThemeManager.accent((float) i / points), 0.3F + 0.7F * i / points));
			}
			lastX = px;
			lastY = py;
		}
		canvas.shadow(lastX - 2, top + high - (lastY - top) - 2, 4, 4, 2, 5, Colors.fade(ThemeManager.accent(1), 0.8F));
		canvas.circle(lastX, top + high - (lastY - top), 1.8F, 0xFFFFFFFF);
	}
}
