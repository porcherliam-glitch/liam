package de.novaclient.feature.hud;

import java.util.Locale;

import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** Horizontal speed in blocks per second, as a number or as a speedometer. */
public final class SpeedModule extends TextHudModule {
	private final ModeSetting unit = mode("unit", "Einheit", "Blöcke pro Sekunde", "km/h");
	private final NumberSetting most = number("most", "Ende der Skala (Blöcke/s)", 20, 5, 100, 5);
	private final BoolSetting upwards = bool("upwards", "Auch hoch und runter mitzählen", false);
	private final Anim needle = new Anim(0);
	private double speed;

	public SpeedModule() {
		super("speed_display", "Tempo", "Dein Tempo, auch als Tacho.", 0.992, 0.985, false, "Tacho");
		most.showIf(() -> form() == 2);
	}

	@Override
	public void onTick(Minecraft client) {
		double dx = client.player.getX() - client.player.xo;
		double dy = upwards.on() ? client.player.getY() - client.player.yo : 0;
		double dz = client.player.getZ() - client.player.zo;
		// A little smoothing keeps the last digit readable.
		speed += (Math.sqrt(dx * dx + dy * dy + dz * dz) * 20 - speed) * 0.4;
	}

	private double shown() {
		return unit.index() == 1 ? speed * 3.6 : speed;
	}

	@Override
	protected String text(Minecraft client) {
		return String.format(Locale.GERMANY, "%.1f %s", shown(), unit.index() == 1 ? "km/h" : "Blöcke/s");
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return form() == 2 ? 86 : super.width(client, preview);
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return form() == 2 ? 78 : super.height(client, preview);
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		if (form() != 2) {
			super.draw(canvas, client, width, height, preview);
			return;
		}
		plate(canvas, 0, 0, width, height, 16);
		float share = needle.glide((float) Math.min(1, (preview ? most.get() * 0.6 : speed) / most.get()), Anim.NORMAL);
		canvas.arc(width / 2, 44, 33, 5, 0.66F, 0.68F, 0x24FFFFFF, 0x24FFFFFF);
		canvas.arc(width / 2, 44, 33, 5, 0.66F, 0.68F * share, ThemeManager.accent(1), ThemeManager.accent(0));
		float angle = (float) ((0.66 + 0.68 * share) * 2 * Math.PI);
		float x = width / 2 + 30.5F * (float) Math.sin(angle);
		float y = 44 - 30.5F * (float) Math.cos(angle);
		canvas.shadow(x - 4, y - 4, 8, 8, 4, 7, Colors.fade(ThemeManager.accent(0), 0.9F));
		canvas.circle(x, y, 2.6F, 0xFFFFFFFF);
		canvas.textMiddle(UiFont.SEMIBOLD, 18, String.valueOf(Math.round(preview ? most.get() * 0.6 : shown())), width / 2, 42, ThemeManager.TEXT);
		canvas.textMiddle(UiFont.MEDIUM, 8.5F, unit.index() == 1 ? "km/h" : "Blöcke/s", width / 2, 57, ThemeManager.MUTED);
	}
}
