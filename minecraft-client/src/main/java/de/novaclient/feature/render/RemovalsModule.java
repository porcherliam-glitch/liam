package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;

/** Switches off annoying screen effects. */
public final class RemovalsModule extends Module {
	private final BoolSetting hurtShake = bool("hurt_shake", "Wackeln bei Schaden", true);
	private final BoolSetting fire = bool("fire", "Feuer vor den Augen", true);
	private final BoolSetting water = bool("water", "Wasser-Schleier", true);
	private final BoolSetting pumpkin = bool("pumpkin", "Kürbis-Sicht", true);

	public RemovalsModule() {
		super("removals", "Removals", Category.RENDER, "Entfernt störende Bildschirm-Effekte.");
	}

	public boolean hurtShake() {
		return isEnabled() && hurtShake.on();
	}

	public boolean fire() {
		return isEnabled() && fire.on();
	}

	public boolean water() {
		return isEnabled() && water.on();
	}

	public boolean pumpkin() {
		return isEnabled() && pumpkin.on();
	}
}
