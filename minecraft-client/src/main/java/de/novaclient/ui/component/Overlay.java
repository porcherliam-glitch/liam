package de.novaclient.ui.component;

import de.novaclient.ui.anim.Anim;

/** Something on top of the screen: a list, a dialog. The topmost overlay gets all input. */
public abstract class Overlay extends Component {
	protected final Anim open = new Anim(0);
	private boolean closing;

	/** Fades out; the screen removes it afterwards. */
	public void close(UiContext ui) {
		closing = true;
	}

	final boolean isClosing() {
		return closing;
	}

	final boolean isGone() {
		return closing && open.get() <= 0.01F;
	}

	/** Advances the fade; call at the start of render. */
	protected final float fade() {
		return open.to(!closing, Anim.FAST);
	}

	/** Click next to the overlay. */
	public void pressedOutside(UiContext ui) {
		close(ui);
	}
}
