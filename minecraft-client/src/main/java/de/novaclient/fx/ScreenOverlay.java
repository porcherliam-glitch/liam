package de.novaclient.fx;

import de.novaclient.ui.render.Canvas;
import net.minecraft.client.Minecraft;

/** Modules that draw on the screen without being a display that can be moved. */
public interface ScreenOverlay {
	/** @param width of the screen in the units of the displays */
	void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick);
}
