package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;

/** The menu gets depth: its background moves against the mouse. */
public final class MenuDepthModule extends Module {
	private final NumberSetting strength = number("strength", "Tiefe (%)", 100, 0, 200, 10);
	private final BoolSetting floats = bool("floats", "Fenster schwebt ganz leicht", true);
	private final BoolSetting runner = bool("runner", "Licht läuft um den Rand", true);
	private final NumberSetting speed = number("speed", "Tempo vom Licht (%)", 100, 20, 300, 10);

	public MenuDepthModule() {
		super("menu_depth", "3D UI", Category.MISC, "Das Menü schwebt räumlich, folgt der Maus, und ein Licht läuft um den Rand (World Menu).");
		speed.showIf(runner::on);
		defaults(true, NO_KEY);
	}

	/** Units the background moves at the edge of the screen. */
	public float shift() {
		return isEnabled() ? 9 * strength.asFloat() / 100 : 0;
	}

	/** Units the whole window floats up and down at this moment. */
	public float floating() {
		return isEnabled() && floats.on() && AnimationManager.enabled() ? (float) Math.sin(AnimationManager.time() * 1.1F) * 1.6F : 0;
	}

	/** A small light that runs around the edge of a window. */
	public void runner(Canvas canvas, float x, float y, float width, float height, float radius) {
		if (!isEnabled() || !runner.on() || !AnimationManager.enabled()) {
			return;
		}
		float around = 2 * (width + height);
		for (int i = 0; i < 2; i++) {
			float way = (AnimationManager.time() * 90 * speed.asFloat() / 100 + i * around / 2) % around;
			float px = way < width ? x + way : way < width + height ? x + width : way < 2 * width + height ? x + 2 * width + height - way : x;
			float py = way < width ? y : way < width + height ? y + way - width : way < 2 * width + height ? y + height : y + around - way;
			canvas.spot(x, y, width, height, radius, 1.8F, px, py, 120, Colors.fade(Colors.mix(ThemeManager.accent(i), 0xFFFFFFFF, 0.35F), 0.95F));
		}
	}
}
