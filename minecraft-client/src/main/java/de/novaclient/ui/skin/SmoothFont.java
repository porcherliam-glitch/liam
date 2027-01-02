package de.novaclient.ui.skin;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.FontDescription;

/** The letters of the client for all texts of the game. */
public final class SmoothFont {
	/** One font for every size of the interface, so that each dot of a letter is exactly one dot on the screen. */
	private static final FontDescription[] FONTS = new FontDescription[9];

	private SmoothFont() {
	}

	public static FontDescription instead(FontDescription font) {
		if (Modules.GUI_THEME == null || !Modules.GUI_THEME.font() || !font.equals(FontDescription.DEFAULT)) {
			return font;
		}
		int scale = Math.max(1, Math.min(8, Minecraft.getInstance().getWindow().getGuiScale()));
		if (FONTS[scale] == null) {
			FONTS[scale] = new FontDescription.Resource(NovaClient.id("smooth_" + scale));
		}
		return FONTS[scale];
	}
}
