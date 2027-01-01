package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;

/** Makes everything wider, as with a stretched resolution. The projection mixin asks for the factor. */
public final class StretchedResModule extends Module {
	private final NumberSetting stretch = number("stretch", "Breite (%)", 130, 60, 200, 5);

	public StretchedResModule() {
		super("stretched_res", "Stretched Res", Category.RENDER, "Gestrecktes Bild: Gegner wirken breiter.");
	}

	public float factor() {
		return isEnabled() ? stretch.asFloat() / 100 : 1;
	}
}
