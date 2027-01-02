package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.ModuleIcons;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.CostMeter;
import de.novaclient.util.ServerClock;
import net.minecraft.client.Minecraft;

/** Shows how evenly the game runs and which modules need the most time. */
public final class LagFinderModule extends HudModule {
	private static final int HISTORY = 120;
	private final NumberSetting rows = number("rows", "So viele Modules zeigen", 5, 1, 12, 1);
	private final BoolSetting curve = bool("curve", "Kurve der Bildzeiten", true);
	private final BoolSetting memory = bool("memory", "Speicher und Server-Tempo", true);
	private final NumberSetting limit = number("limit", "Warnen ab (ms pro Bild)", 25, 5, 100, 5);
	private final float[] times = new float[HISTORY];
	private final List<Map.Entry<Module, Double>> list = new ArrayList<>();
	private final Map<Module, Anim> shares = new IdentityHashMap<>();
	private int position;
	private int filled;
	private long last;
	private int ticks;

	public LagFinderModule() {
		super("lag_finder", "Lag Finder", "Zeigt, wie flüssig das Spiel läuft und welche Modules am meisten Leistung brauchen.", 0.76, 0.02, false);
	}

	private int lines(boolean preview) {
		return Math.max(1, Math.min(rows.asInt(), preview && list.isEmpty() ? 3 : list.size()));
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return 214;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 42 + (curve.on() ? 50 : 0) + (memory.on() ? 22 : 0) + lines(preview) * 20 + 6;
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
		boolean slow = average > 34;
		int mood = smooth && !slow ? ThemeManager.SUCCESS : ThemeManager.WARNING;
		plate(canvas, 0, 0, width, height, 14);
		tile(canvas, "activity", 10, 9, 24, mood);
		canvas.textCentered(UiFont.SEMIBOLD, 12.5F, !smooth ? "Ruckelt" : slow ? "Wenig FPS" : "Läuft flüssig", 42, 15, ThemeManager.TEXT);
		canvas.textCentered(UiFont.MEDIUM, 10, UiFont.MEDIUM.fit(String.format(Locale.GERMANY, "Schnitt %.0f ms  ·  bis %.0f ms", average, worst), 10, width - 54), 42, 28.5F, ThemeManager.MUTED);
		canvas.textRight(UiFont.SEMIBOLD, 15, String.valueOf(client.getFps()), width - 12, 16, Colors.mix(mood, 0xFFFFFFFF, 0.3F));
		float y = 42;
		if (curve.on()) {
			float top = Math.max(20, worst);
			float wide = width - 24;
			canvas.rect(12, y, wide, 42, 7, 0x40000000);
			float warning = y + 42 - limit.asFloat() / top * 40;
			if (warning > y) {
				for (float x = 14; x < 12 + wide - 4; x += 7) {
					canvas.rect(x, warning, 4, 0.8F, 0, Colors.fade(ThemeManager.WARNING, 0.5F));
				}
			}
			float lastX = 0;
			float lastY = 0;
			int points = HISTORY / 2;
			for (int i = 0; i < points; i++) {
				float time = Math.max(times[(position + i * 2) % HISTORY], times[(position + i * 2 + 1) % HISTORY]);
				float x = 14 + (wide - 4) * i / (points - 1);
				float at = y + 41 - Math.min(1, time / top) * 38;
				int color = time > limit.get() ? ThemeManager.WARNING : ThemeManager.accent((float) i / points);
				canvas.gradientY(x - 1.4F, at, 2.8F, y + 42 - at, 0, Colors.fade(color, 0.34F), Colors.fade(color, 0.02F));
				if (i > 0) {
					canvas.line(lastX, lastY, x, at, 1.3F, 0, color);
				}
				lastX = x;
				lastY = at;
			}
			y += 50;
		}
		if (memory.on()) {
			long most = Runtime.getRuntime().maxMemory();
			long used = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
			float share = (float) used / most;
			canvas.icon("server", 17, y + 6, 11, ThemeManager.MUTED);
			canvas.textCentered(UiFont.MEDIUM, 10, String.format(Locale.GERMANY, "%.1f von %.1f GB", used / 1.07e9, most / 1.07e9), 27, y + 6, ThemeManager.MUTED);
			canvas.rect(108, y + 4.5F, 42, 3, 1.5F, 0x24FFFFFF);
			canvas.rect(108, y + 4.5F, Math.max(3, 42 * share), 3, 1.5F, share > 0.9F ? ThemeManager.ERROR : ThemeManager.accent(0));
			canvas.textRight(UiFont.SEMIBOLD, 10, String.format(Locale.GERMANY, "%.1f TPS", ServerClock.tps()).replace(",0", ""), width - 12, y + 6, ServerClock.tps() < 15 ? ThemeManager.WARNING : 0xFFC3C6D8);
			y += 22;
		}
		if (list.isEmpty()) {
			canvas.textCentered(UiFont.MEDIUM, 10.5F, "Kein Module braucht viel Leistung", 12, y + 8, ThemeManager.FAINT);
			return;
		}
		double most = Math.max(20, list.getFirst().getValue());
		for (int i = 0; i < Math.min(rows.asInt(), list.size()); i++) {
			Module module = list.get(i).getKey();
			double share = list.get(i).getValue();
			float middle = y + 8 + i * 20;
			float bar = shares.computeIfAbsent(module, key -> new Anim(0)).glide((float) Math.min(1, share / most), Anim.SLOW);
			canvas.icon(ModuleIcons.of(module), 18, middle, 12, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F));
			canvas.rect(28, middle + 6.5F, width - 40, 2, 1, 0x16FFFFFF);
			canvas.gradientX(28, middle + 6.5F, Math.max(2, (width - 40) * bar), 2, 1, ThemeManager.accent(0), ThemeManager.accent(1));
			canvas.textCentered(UiFont.MEDIUM, 10.5F, module.name(), 28, middle - 1, ThemeManager.TEXT);
			canvas.textRight(UiFont.SEMIBOLD, 10.5F, String.format(Locale.GERMANY, "%.1f %%", share / 10), width - 12, middle - 1, ThemeManager.MUTED);
		}
	}
}
