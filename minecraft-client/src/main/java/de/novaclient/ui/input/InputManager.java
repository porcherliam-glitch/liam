package de.novaclient.ui.input;

import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Component;
import net.minecraft.client.input.KeyEvent;

/** Knows who gets the keyboard and who follows the mouse. */
public final class InputManager {
	/** Takes keyboard input while focused, for example a text field. */
	public interface Receiver {
		boolean receiveKey(KeyEvent event);

		default void receiveText(String text) {
		}

		default void focusLost() {
		}
	}

	private Receiver focused;
	private Component captured;
	private long usedKeyFrame = -1;

	public void focus(Receiver receiver) {
		if (focused == receiver) {
			return;
		}
		Receiver before = focused;
		focused = receiver;
		if (before != null) {
			before.focusLost();
		}
	}

	public void release(Receiver receiver) {
		if (focused == receiver) {
			focus(null);
		}
	}

	public boolean isFocused(Receiver receiver) {
		return focused == receiver;
	}

	public Receiver focused() {
		return focused;
	}

	public void capture(Component component) {
		captured = component;
	}

	public Component captured() {
		return captured;
	}

	/** A key that did something must not also type its letter. */
	public void keyWasUsed() {
		usedKeyFrame = AnimationManager.frame();
	}

	public boolean mayType() {
		return usedKeyFrame != AnimationManager.frame();
	}
}
