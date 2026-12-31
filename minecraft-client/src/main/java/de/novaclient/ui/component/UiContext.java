package de.novaclient.ui.component;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import de.novaclient.ui.input.InputManager;
import de.novaclient.ui.render.Canvas;

/** Everything a component needs while drawing and reacting: canvas, mouse, focus and overlays. */
public final class UiContext {
	private static final double NOWHERE = -1.0E6;

	private final NovaScreen screen;
	private final Canvas canvas = new Canvas();
	private final InputManager input = new InputManager();
	private double mouseX;
	private double mouseY;
	private boolean mouseActive;
	private CursorType cursor = CursorType.DEFAULT;
	private String tooltip;

	UiContext(NovaScreen screen) {
		this.screen = screen;
	}

	public Canvas canvas() {
		return canvas;
	}

	public InputManager input() {
		return input;
	}

	public NovaScreen screen() {
		return screen;
	}

	void startFrame(double x, double y) {
		mouseX = x;
		mouseY = y;
		mouseActive = true;
		cursor = CursorType.DEFAULT;
		tooltip = null;
	}

	// Mouse

	public double mouseX() {
		return mouseActive ? mouseX : NOWHERE;
	}

	public double mouseY() {
		return mouseActive ? mouseY : NOWHERE;
	}

	public boolean isOver(float x, float y, float width, float height) {
		return mouseActive && mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	public boolean isOver(Component component) {
		return mouseActive && component.contains(mouseX, mouseY);
	}

	/** Components drawn afterwards only see the mouse inside this area. Returns the state for {@link #restoreMouse}. */
	public boolean limitMouse(float x, float y, float width, float height) {
		boolean before = mouseActive;
		mouseActive = isOver(x, y, width, height);
		return before;
	}

	/** Components drawn afterwards do not see the mouse at all. */
	public boolean hideMouse() {
		boolean before = mouseActive;
		mouseActive = false;
		return before;
	}

	public void restoreMouse(boolean before) {
		mouseActive = before;
	}

	/** Sends mouse movements to this component until the button is released. */
	public void capture(Component component) {
		input.capture(component);
	}

	public void hand() {
		cursor = CursorTypes.POINTING_HAND;
	}

	public void cursor(CursorType type) {
		cursor = type;
	}

	CursorType cursor() {
		return cursor;
	}

	/** Shows a hint next to the mouse after a short moment. */
	public void tooltip(String text) {
		tooltip = text;
	}

	String tooltip() {
		return tooltip;
	}
}
