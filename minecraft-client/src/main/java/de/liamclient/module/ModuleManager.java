package de.liamclient.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
	private final List<Module> modules = new ArrayList<>();

	public void add(Module module) {
		modules.add(module);
	}

	public List<Module> all() {
		return Collections.unmodifiableList(modules);
	}

	public List<HudModule> hudModules() {
		return modules.stream()
				.filter(HudModule.class::isInstance)
				.map(HudModule.class::cast)
				.toList();
	}
}
