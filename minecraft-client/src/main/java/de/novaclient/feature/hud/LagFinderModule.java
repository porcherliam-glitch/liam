package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.CostMeter;
import net.minecraft.client.Minecraft;

/** Shows how evenly the game runs and which modules need the most time. */
public final class LagFinderModule extends HudModule {
	private static final int HISTORY = 120;

	private final NumberSetting rows = number("rows", "So viele Modules zeigen", 5, 1, 12, 1);
	private final BoolSetting curve = bool("curve", "Kurve der Bildzeiten", true);
	private final NumberSetting limit = number("limit", "Warnen ab (ms pro Bild)", 25, 5, 100, 5);
	private final float[] times = new float[HISTORY];
	private final List<Map.Entry<Module, Double>> list = new ArrayList<>();
	private int position;
	private int filled;
	private long last;
	private int ticks;

	public LagFinderModule() {
		super("lag_finder", "Lag Finder", "Zeigt, wie flüssig das Spiel läuft und welche Modules am meisten Leistung brauchen.", 0.76, 0.02, false);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return 190;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 38 + (curve.on() ? 40 : 0) + Math.max(1, Math.min(rows.asInt(), preview && list.isEmpty() ? 3 : list.size())) * 17 + 6;
	}

	@Override
	public void onTick(Minecraft client) {
		if (ticks++ % 10 != 0) {
			return;
		}
		// Milliseconds per second of playing
		int pictures = Math.max(1, client.getFps());
		list.clear();
		CostMeter.costs().forEach((module, cost) -> {
			double share = cost.tick() * 20 + cost.frame() * pictures;
			if (module.isEnabled() && module != this && share > 0.05) {
				list.add(Map.entry(module, share));
			}
		});
		list.sort(Map.Entry.<Module, Double>comparingByValue().reversed());
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		long now = System.nanoTime();
		times[position] = last == 0 ? 0 : Math.min(200, (now - last) / 1_000_000F);
		position = (position + 1) % HISTORY;
		last = now;
		float sum = 0;
		float worst = 0;
		for (float time : times) {
			sum += time;
			worst = Math.max(worst, time);
		}
		filled = Math.min(HISTORY, filled + 1);
		float average = sum / filled;
		boolean smooth = worst < Math.max(average * 2.5F, limit.asFloat());
		plate(canvas, 0, 0, width, height, 11);
		canvas.textCentered(UiFont.SEMIBOLD, 12, smooth ? "Läuft flüssig" : "Ruckelt", 12, 13, smooth ? ThemeManager.SUCCESS : ThemeManager.WARNING);
		canvas.textCentered(UiFont.MEDIUM, 10.5F, String.format(Locale.GERMANY, "Schnitt %.1f ms, höchstens %.0f ms", average, worst), 12, 28, ThemeManager.MUTED);
		float y = 40;
		if (curve.on()) {
			float top = Math.max(20, worst);
			float step = (width - 24) / HISTORY;
			for (int i = 0; i < HISTORY; i++) {
				float time = times[(position + i) % HISTORY];
				float bar = Math.max(1, time / top * 32);
				int color = time > limit.get() ? ThemeManager.WARNING : ThemeManager.accent(i / (float) HISTORY);
				canvas.rect(12 + i * step, y + 33 - bar, Math.max(0.8F, step - 0.25F), bar, 0, Colors.fade(color, 0.35F + 0.65F * i / HISTORY));
			}
			y += 40;
		}
		if (list.isEmpty()) {
			canvas.textCentered(UiFont.MEDIUM, 10.5F, "Kein Module braucht viel Leistung", 12, y + 8, ThemeManager.FAINT);
			return;
		}
		double most = Math.max(20, list.getFirst().getValue());
		for (int i = 0; i < Math.min(rows.asInt(), list.size()); i++) {
			double share = list.get(i).getValue();
			float middle = y + 8 + i * 17;
			canvas.rect(12, middle + 6, width - 24, 1.6F, 0.8F, 0x14FFFFFF);
			canvas.rect(12, middle + 6, (float) ((width - 24) * Math.min(1, share / most)), 1.6F, 0.8F, ThemeManager.accent(0));
			canvas.textCentered(UiFont.MEDIUM, 10.5F, list.get(i).getKey().name(), 12, middle, ThemeManager.TEXT);
			String text = String.format(Locale.GERMANY, "%.1f %%", share / 10);
			canvas.textCentered(UiFont.SEMIBOLD, 10.5F, text, width - 12 - UiFont.SEMIBOLD.width(text, 10.5F), middle, ThemeManager.MUTED);
		}
	}
}
