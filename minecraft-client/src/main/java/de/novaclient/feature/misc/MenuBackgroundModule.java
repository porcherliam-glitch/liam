package de.novaclient.feature.misc;

import java.util.Arrays;

import de.novaclient.fx.SkyStyle;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;

/** The moving sky behind the title screen. */
public final class MenuBackgroundModule extends Module {
	private final ModeSetting style = mode("style", "Himmel", Arrays.stream(SkyStyle.values()).map(SkyStyle::title).toArray(String[]::new));
	private final NumberSetting speed = number("speed", "Drehung (%)", 100, 0, 400, 10);

	public MenuBackgroundModule() {
		super("menu_background", "Menu Background", Category.MISC, "Eigener bewegter Himmel im Hauptmenü (Sky Shader).");
		style.set(SkyStyle.NEBULA.title());
		defaults(true, NO_KEY);
	}

	public SkyStyle style() {
		return SkyStyle.values()[style.index()];
	}

	public float speed() {
		return speed.asFloat() / 100;
	}
}
