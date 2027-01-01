package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;

/** The menu gets depth: its background moves against the mouse. */
public final class MenuDepthModule extends Module {
	private final NumberSetting strength = number("strength", "Tiefe (%)", 100, 20, 200, 10);

	public MenuDepthModule() {
		super("menu_depth", "3D UI", Category.MISC, "Das Menü schwebt räumlich und folgt der Maus (World Menu).");
		defaults(true, NO_KEY);
	}

	/** Units the background moves at the edge of the screen. */
	public float shift() {
		return isEnabled() ? 9 * strength.asFloat() / 100 : 0;
	}
}
