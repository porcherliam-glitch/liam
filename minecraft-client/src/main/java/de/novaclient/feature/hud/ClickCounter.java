package de.novaclient.feature.hud;

import java.util.ArrayDeque;

/** Counts the clicks of the last second. */
final class ClickCounter {
	private static final long WINDOW_MILLIS = 1000;

	private final ArrayDeque<Long> clicks = new ArrayDeque<>();

	void click(long now) {
		clicks.addLast(now);
		count(now);
	}

	int count(long now) {
		while (!clicks.isEmpty() && now - clicks.peekFirst() >= WINDOW_MILLIS) {
			clicks.removeFirst();
		}
		return clicks.size();
	}
}
