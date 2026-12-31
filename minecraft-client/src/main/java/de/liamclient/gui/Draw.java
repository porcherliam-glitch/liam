package de.liamclient.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

/** Rounded shapes and other small drawing helpers. */
public final class Draw {
	private Draw() {
	}

	/** A filled rectangle with rounded corners, drawn at half-pixel precision for smooth edges. */
	public static void round(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0) {
			return;
		}
		int w = width * 2;
		int h = height * 2;
		int r = Math.max(0, Math.min(radius * 2, Math.min(w, h) / 2));
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(0.5F, 0.5F);
		for (int row = 0; row < r; row++) {
			double distance = r - row - 0.5;
			int inset = (int) Math.round(r - Math.sqrt(r * r - distance * distance));
			graphics.fill(inset, row, w - inset, row + 1, color);
			graphics.fill(inset, h - row - 1, w - inset, h - row, color);
		}
		graphics.fill(0, r, w, h - r, color);
		pose.popMatrix();
	}

	/** The dark box behind every HUD element. */
	public static void pill(GuiGraphics graphics, int x, int y, int width, int height) {
		round(graphics, x, y, width, height, 6, Theme.PILL);
	}

	/** An on/off switch, 18 by 10 pixels. */
	public static void toggle(GuiGraphics graphics, int x, int y, boolean on) {
		round(graphics, x, y, 18, 10, 5, on ? Theme.accent() : Theme.SWITCH_OFF);
		round(graphics, on ? x + 9 : x + 1, y + 1, 8, 8, 4, 0xFFFFFFFF);
	}

	/** Cuts text that does not fit and adds "..". */
	public static String fit(Font font, String text, int maxWidth) {
		if (font.width(text) <= maxWidth) {
			return text;
		}
		return font.plainSubstrByWidth(text, maxWidth - font.width("..")) + "..";
	}
}
