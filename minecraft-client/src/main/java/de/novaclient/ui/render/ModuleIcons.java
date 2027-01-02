package de.novaclient.ui.render;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

import de.novaclient.Modules;
import de.novaclient.module.Module;

/** Every module has its own icon. They are listed in tools/ui-atlas/modules.txt by the field in {@link Modules}. */
public final class ModuleIcons {
	private static final Map<Module, String> ICONS = new IdentityHashMap<>();

	private ModuleIcons() {
	}

	/** Name of the icon, for {@link Canvas#icon(String, float, float, float, int)}. */
	public static String of(Module module) {
		if (ICONS.isEmpty()) {
			for (Field field : Modules.class.getFields()) {
				try {
					if (Modifier.isStatic(field.getModifiers()) && field.get(null) instanceof Module value) {
						ICONS.put(value, Atlas.ofModule(field.getName().toLowerCase(Locale.ROOT)));
					}
				} catch (IllegalAccessException exception) {
					throw new IllegalStateException(exception);
				}
			}
		}
		return ICONS.getOrDefault(module, "misc");
	}
}
