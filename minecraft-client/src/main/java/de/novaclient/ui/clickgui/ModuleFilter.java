package de.novaclient.ui.clickgui;

import java.util.function.Predicate;

import de.novaclient.module.Module;

/** The three filter buttons above the module cards. */
enum ModuleFilter {
	ALL("Alle", module -> true),
	ACTIVE("Aktiv", Module::isEnabled),
	FAVORITES("Favoriten", Module::isFavorite);

	private final String title;
	private final Predicate<Module> condition;

	ModuleFilter(String title, Predicate<Module> condition) {
		this.title = title;
		this.condition = condition;
	}

	String title() {
		return title;
	}

	boolean accepts(Module module) {
		return condition.test(module);
	}
}
