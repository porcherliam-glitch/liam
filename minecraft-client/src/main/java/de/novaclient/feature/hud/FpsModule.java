package de.novaclient.feature.hud;

import java.util.Arrays;
import java.util.Locale;

import de.novaclient.Modules;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;

public final class FpsModule extends TextHudModule {
	private static final int HISTORY = 400;

	private final ModeSetting show = mode("show", "Zeigen", "Nur FPS", "FPS und schlechteste 1 %", "FPS und Zeit pro Bild");
	private final float[] times = new float[HISTORY];
	private int position;
	private long last;
	private String low = "";
	private int wait;

	public FpsModule() {
		super("fps", "FPS", "Bilder pro Sekunde.", Icon.GAUGE, 0.008, 0.01, false);
	}

	@Override
	protected String text(Minecraft client) {
		String fps = Modules.FAKE_FPS.change(client.getFps()) + " FPS";
		if (show.index() == 0) {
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
		return fps + low;
	}
}
