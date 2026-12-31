package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.Modules;
import de.novaclient.module.Module;
import de.novaclient.ui.input.KeyState;
import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;

/** Modules that have a key, lit up while they are on. */
public final class KeybindListModule extends ListHudModule {
	public KeybindListModule() {
		super("keybind_list", "Tastenliste", "Tasten", "Module mit eigener Taste.", Icon.KEYBOARD, 0.008, 0.32);
	}

	@Override
	protected List<Row> rows(Minecraft client) {
		List<Row> rows = new ArrayList<>();
		for (Module module : Modules.all()) {
			if (module.key() != Module.NO_KEY && (!module.worksWhileHeld() || module.isEnabled())) {
				boolean active = module.worksWhileHeld() ? KeyState.isDown(module.key()) : module.isEnabled();
				rows.add(new Row(module.name(), KeyState.name(module.key()), active));
			}
		}
		return rows;
	}

	@Override
	protected List<Row> previewRows() {
		return List.of(new Row("Zoom", "C", true));
	}
}
