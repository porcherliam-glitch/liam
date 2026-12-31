package de.novaclient.ui.component;

/** Something that can be selected with the arrow keys. */
public interface KeyTarget {
	Component area();

	/** Enter or space. */
	void activate(UiContext ui);

	/** Left (-1) or right (1). Returns false if there is nothing to adjust. */
	default boolean adjust(UiContext ui, int direction) {
		return false;
	}
}
