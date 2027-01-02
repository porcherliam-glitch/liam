package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;

/** All blocks look the same way, so that nobody can read a place from a picture. */
public final class NoBlockRotationModule extends Module {
	private final BoolSetting plants = bool("plants", "Gras und Blumen nicht versetzen", true);

	public NoBlockRotationModule() {
		super("no_block_rotation", "No Block Rotation", Category.RENDER, "Blöcke sehen überall gleich aus: schützt vor Leuten, die aus Bildern deinen Ort berechnen.");
	}

	public boolean keepsPlants() {
		return isEnabled() && plants.on();
	}

	private boolean shown;

	@Override
	public void onTick(Minecraft client) {
		if (shown != plants.on()) {
			shown = plants.on();
			client.levelRenderer.allChanged();
		}
	}

	@Override
	protected void onEnable(Minecraft client) {
		shown = plants.on();
		if (client.level != null) {
			client.levelRenderer.allChanged();
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (client.level != null) {
			client.levelRenderer.allChanged();
		}
	}
}
