package de.novaclient.ui.component;

import net.minecraft.client.input.KeyEvent;

/** A part of the interface with a position and size in menu units. */
public abstract class Component {
	protected float x;
	protected float y;
	protected float width;
	protected float height;

	public final void setBounds(float newX, float newY, float newWidth, float newHeight) {
		x = newX;
		y = newY;
		width = newWidth;
		height = newHeight;
	}

	public final float x() {
		return x;
	}

	public final float y() {
		return y;
	}

	public final float width() {
		return width;
	}

	public final float height() {
		return height;
	}

	/** Middle of the component (used by the in-game test). */
	public final float[] center() {
		return new float[] {x + width / 2, y + height / 2};
	}

	public final boolean contains(double mouseX, double mouseY) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	public abstract void render(UiContext ui);

	/** Returns true if the click was used. */
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		return false;
	}

	/** Only for components that called {@link UiContext#capture}. */
	public void mouseDragged(UiContext ui, double mouseX, double mouseY) {
	}

	public void mouseReleased(UiContext ui, double mouseX, double mouseY) {
	}

	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		return false;
	}

	public boolean keyPressed(UiContext ui, KeyEvent event) {
		return false;
	}
}
