package de.liamclient.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * A module that draws a box on the screen. The position is stored as a fraction of the free
 * space (0 = left/top edge, 1 = right/bottom edge), so it keeps its place when the window
 * or GUI scale changes.
 */
public abstract class HudModule extends Module {
	public static final int BACKGROUND = 0x80000000;
	public static final int TEXT = 0xFFFFFFFF;

	private double relativeX;
	private double relativeY;

	protected HudModule(String id, String name, boolean enabledByDefault, double defaultX, double defaultY) {
		super(id, name, enabledByDefault);
		setRelativePosition(defaultX, defaultY);
	}

	/** Width in GUI pixels. With {@code preview} true it must never be 0 (used by the editor). */
	public abstract int width(Minecraft client, boolean preview);

	public abstract int height(Minecraft client, boolean preview);

	public abstract void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview);

	public int x(int screenWidth, int width) {
		return (int) Math.round(relativeX * Math.max(0, screenWidth - width));
	}

	public int y(int screenHeight, int height) {
		return (int) Math.round(relativeY * Math.max(0, screenHeight - height));
	}

	public void moveTo(int x, int y, int screenWidth, int screenHeight, int width, int height) {
		int freeX = screenWidth - width;
		int freeY = screenHeight - height;
		setRelativePosition(freeX > 0 ? (double) x / freeX : 0, freeY > 0 ? (double) y / freeY : 0);
	}

	public double relativeX() {
		return relativeX;
	}

	public double relativeY() {
		return relativeY;
	}

	public void setRelativePosition(double x, double y) {
		relativeX = clamp(x);
		relativeY = clamp(y);
	}

	private static double clamp(double value) {
		return Double.isNaN(value) ? 0 : Math.max(0, Math.min(1, value));
	}
}
