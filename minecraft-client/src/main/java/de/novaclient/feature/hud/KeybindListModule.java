package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.Modules;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.input.KeyState;
import de.novaclient.ui.render.ModuleIcons;
import net.minecraft.client.Minecraft;

/** Modules that have a key, lit up while they are on. */
public final class KeybindListModule extends ListHudModule {
	private final BoolSetting onlyOn = bool("only_on", "Nur zeigen, was gerade an ist", false);

	public KeybindListModule() {
		super("keybind_list", "Tastenliste", "Tasten", "Module mit eigener Taste, hell, solange sie an sind.", 0.008, 0.32);
	}

	@Override
	protected List<Row> rows(Minecraft client) {
		List<Row> rows = new ArrayList<>();
		for (Module module : Modules.all()) {
			if (module.key() != Module.NO_KEY && (!module.worksWhileHeld() || module.isEnabled())) {
				boolean active = module.worksWhileHeld() ? KeyState.isDown(module.key()) : module.isEnabled();
				if (active || !onlyOn.on()) {
					rows.add(new Row(module.name(), KeyState.name(module.key()), active, ModuleIcons.of(module), -1, 0));
				}
			}
		}
		return rows;
	}

	@Override
	protected List<Row> previewRows() {
		return List.of(new Row("Zoom", "C", true, "zoom-in", -1, 0));
	}
}
