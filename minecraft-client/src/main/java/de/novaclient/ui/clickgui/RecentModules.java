package de.novaclient.ui.clickgui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import de.novaclient.module.Module;

/** What was opened or switched last, for the start page. */
final class RecentModules {
	private static final Deque<Module> RECENT = new ArrayDeque<>();

	private RecentModules() {
	}

	static void used(Module module) {
		RECENT.remove(module);
		RECENT.addFirst(module);
		while (RECENT.size() > 12) {
			RECENT.removeLast();
		}
	}

	static List<Module> list() {
		return List.copyOf(RECENT);
	}
}
