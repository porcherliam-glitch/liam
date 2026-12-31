package de.liamclient.hud;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import de.liamclient.Modules;
import de.liamclient.module.Module;
import net.minecraft.client.Minecraft;

/** Modules that have a key, lit up while they are on. */
public final class KeybindListModule extends ListHudModule {
	public KeybindListModule() {
		super("keybind_list", "Tastenliste", "Module mit eigener Taste.", 0.01, 0.3);
	}

	@Override
	protected String title() {
		return "Keybinds";
	}

	@Override
	protected List<Row> rows(Minecraft client) {
		List<Row> rows = new ArrayList<>();
		for (Module module : Modules.all()) {
			if (module.key() != Module.NO_KEY) {
				String key = InputConstants.Type.KEYSYM.getOrCreate(module.key()).getDisplayName().getString();
				rows.add(new Row(module.name(), key, module.isEnabled()));
			}
		}
		return rows;
	}

	@Override
	protected List<Row> previewRows() {
		return List.of(new Row("Aura", "R", true));
	}
}
