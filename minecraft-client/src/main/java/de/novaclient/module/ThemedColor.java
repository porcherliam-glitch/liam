package de.novaclient.module;

import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.ui.theme.ThemeManager;

/** Either the accent color of the theme or a color of its own. */
public record ThemedColor(BoolSetting followsTheme, ColorSetting own) {
	public int argb() {
		return followsTheme.on() ? ThemeManager.accent(0) : own.argb();
	}
}
