package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ColorSetting;

/** The glowing mixin does the work. */
public final class ItemEspModule extends Module {
	private final ColorSetting color = color("color", "Farbe", 0xFFFFFFFF, false);

	public ItemEspModule() {
		super("item_esp", "ItemESP", Category.RENDER, "Umrisse von liegenden Gegenständen.");
	}

	/** Outline color without alpha. */
	public int color() {
		return color.argb() & 0xFFFFFF;
	}
}
