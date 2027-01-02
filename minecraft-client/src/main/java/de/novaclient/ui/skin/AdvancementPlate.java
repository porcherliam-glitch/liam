package de.novaclient.ui.skin;

import de.novaclient.Modules;
import de.novaclient.ui.render.Canvas;
import net.minecraft.client.gui.GuiGraphics;

/** The window of the advancements stands on a plate like all others. */
public final class AdvancementPlate {
	private AdvancementPlate() {
	}

	public static void draw(GuiGraphics graphics, int left, int top) {
		if (Modules.GUI_THEME.containers()) {
			Canvas canvas = Skin.begin(graphics);
			Skin.window(canvas, left, top, 252, 140);
			canvas.end();
		}
	}
}
