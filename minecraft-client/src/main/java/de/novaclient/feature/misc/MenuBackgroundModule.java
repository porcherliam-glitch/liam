package de.novaclient.feature.misc;

import de.novaclient.fx.SkyStyle;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;

/** The moving sky behind the title screen. */
public final class MenuBackgroundModule extends Module {
	private final ModeSetting style = mode("style", "Himmel", SkyStyle.titles());
	private final NumberSetting speed = number("speed", "Drehung (%)", 100, 0, 400, 10);

	public MenuBackgroundModule() {
		super("menu_background", "Menu Background", Category.MISC, "Eigener bewegter Himmel im Hauptmenü (Sky Shader).");
		defaults(true, NO_KEY);
	}

	public SkyStyle style() {
		return SkyStyle.of(style.get());
	}

	public float speed() {
		return speed.asFloat() / 100;
	}
}
