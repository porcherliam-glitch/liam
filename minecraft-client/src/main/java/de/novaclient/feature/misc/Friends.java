package de.novaclient.feature.misc;

import java.util.Set;
import java.util.TreeSet;

/** Players the combat modules never touch. */
public final class Friends {
	private static final Set<String> NAMES = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

	private Friends() {
	}

	public static void add(String name) {
		NAMES.add(name);
	}

	public static boolean contains(String name) {
		return NAMES.contains(name);
	}

	/** Returns true if the player is a friend now. */
	public static boolean toggle(String name) {
		if (NAMES.remove(name)) {
			return false;
		}
		NAMES.add(name);
		return true;
	}

	public static Set<String> all() {
		return NAMES;
	}
}
