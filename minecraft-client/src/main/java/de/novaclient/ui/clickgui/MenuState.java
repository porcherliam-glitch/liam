package de.novaclient.ui.clickgui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.novaclient.Modules;
import de.novaclient.config.ClientSettings;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;

/** What is currently shown in the menu. Category and filter are remembered while the game runs. */
final class MenuState {
	private static Category category = Category.COMBAT;
	private static ModuleFilter filter = ModuleFilter.ALL;
	/** The start page; where the first menu of a game begins. */
	private static Boolean home;

	private String query = "";
	/** While searching: only this category, or null for all. */
	private Category searchCategory;
	private Module opened;
	private int version;

	MenuState() {
		if (home == null) {
			home = ClientSettings.INSTANCE.startsAtHome();
		}
	}

	Category category() {
		return category;
	}

	boolean showsHome() {
		return home && !searching();
	}

	void openHome() {
		SoundFx.menu("select");
		home = true;
		opened = null;
		query = "";
		searchCategory = null;
	}

	/** Increases whenever another set of cards is shown. */
	int version() {
		return version;
	}

	ModuleFilter filter() {
		return filter;
	}

	void setFilter(ModuleFilter value) {
		filter = value;
		version++;
	}

	String query() {
		return query;
	}

	boolean searching() {
		return !query.isBlank();
	}

	Category searchCategory() {
		return searchCategory;
	}

	void setQuery(String value) {
		query = value;
		if (!searching()) {
			searchCategory = null;
		}
	}

	/** Click on a category: opens it, or narrows down a running search. */
	void select(Category value) {
		SoundFx.menu("select");
		if (searching() && value != Category.SETTINGS) {
			searchCategory = searchCategory == value ? null : value;
			return;
		}
		if (category != value || home) {
			version++;
			opened = null;
		}
		home = false;
		category = value;
		query = "";
	}

	boolean showsSettingsPage() {
		return category == Category.SETTINGS && !searching() && !home;
	}

	Module opened() {
		return opened;
	}

	void open(Module module) {
		opened = module;
		if (module != null) {
			RecentModules.used(module);
			SoundFx.menu("click");
		}
	}

	private boolean matches(Module module) {
		String needle = query.strip().toLowerCase(Locale.ROOT);
		return module.name().toLowerCase(Locale.ROOT).contains(needle)
				|| module.description().toLowerCase(Locale.ROOT).contains(needle)
				|| module.otherNames().stream().anyMatch(name -> name.toLowerCase(Locale.ROOT).contains(needle))
				|| module.category().title().toLowerCase(Locale.ROOT).startsWith(needle);
	}

	/** The cards to show. While searching, hits in the name come first. */
	List<Module> modules() {
		List<Module> result = new ArrayList<>();
		if (searching()) {
			String needle = query.strip().toLowerCase(Locale.ROOT);
			for (Module module : Modules.all()) {
				if (matches(module) && (searchCategory == null || module.category() == searchCategory)) {
					result.add(module);
				}
			}
			result.sort((a, b) -> Boolean.compare(b.name().toLowerCase(Locale.ROOT).contains(needle),
					a.name().toLowerCase(Locale.ROOT).contains(needle)));
			return result;
		}
		for (Module module : Modules.all()) {
			if (module.category() == category && filter.accepts(module)) {
				result.add(module);
			}
		}
		return result;
	}

	/** Number next to a category: its modules, or its hits while searching. */
	int count(Category value) {
		if (value == Category.SETTINGS) {
			return SettingsPageComponent.SECTIONS;
		}
		int count = 0;
		for (Module module : Modules.all()) {
			if (module.category() == value && (!searching() || matches(module))) {
				count++;
			}
		}
		return count;
	}
}
