package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;

/** A joke: the FPS display shows more than there is. */
public final class FakeFpsModule extends Module {
	private final NumberSetting factor = number("factor", "Mal so viele FPS", 3, 2, 20, 1);

	public FakeFpsModule() {
		super("fake_fps", "Fake FPS", Category.MISC, "Spaß-Modul: die FPS-Anzeige zeigt ein Vielfaches an.");
	}

	public int change(int fps) {
		return isEnabled() ? fps * factor.asInt() : fps;
	}
}
