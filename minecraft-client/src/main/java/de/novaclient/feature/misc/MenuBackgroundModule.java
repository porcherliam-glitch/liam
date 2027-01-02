package de.novaclient.feature.misc;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.SkyStyle;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;

/** The moving sky behind the title screen. */
public final class MenuBackgroundModule extends Module {
	private final ModeSetting style = mode("style", "Himmel", SkyStyle.titles());
	private final BoolSetting random = bool("random", "Jedes Mal ein anderer Himmel", false);
	private final NumberSetting speed = number("speed", "Drehung (%)", 100, 0, 400, 10);
	private final NumberSetting mouse = number("mouse", "Folgt der Maus (%)", 100, 0, 300, 10);
	private final NumberSetting light = number("light", "Helligkeit (%)", 100, 30, 150, 5);
	private SkyStyle drawn;
	private float lastSeen = -10;

	public MenuBackgroundModule() {
		super("menu_background", "Menu Background", Category.MISC, "Eigener bewegter Himmel im Hauptmenü, der der Maus folgt, auf Wunsch jedes Mal ein anderer (Sky Shader).");
		style.showIf(() -> !random.on());
		defaults(true, NO_KEY);
	}

	public SkyStyle style() {
		if (!random.on()) {
			return SkyStyle.of(style.get());
		}
		float now = AnimationManager.time();
		if (drawn == null || now - lastSeen > 1.5F) {
			SkyStyle[] all = SkyStyle.values();
			drawn = all[ThreadLocalRandom.current().nextInt(all.length)];
		}
		lastSeen = now;
		return drawn;
	}

	public float speed() {
		return speed.asFloat() / 100;
	}

	/** How far the view goes along with the mouse, in radians at the edge. */
	public float mouse() {
		return 0.10F * mouse.asFloat() / 100;
	}

	public float light() {
		return light.asFloat() / 100;
	}
}
