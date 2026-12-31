package de.liamclient.visual;

import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.setting.BoolSetting;

/** Switches off annoying screen effects. */
public final class RemovalsModule extends Module {
	private final BoolSetting hurtShake = bool("hurt_shake", "Wackeln bei Schaden", true);
	private final BoolSetting fire = bool("fire", "Feuer vor den Augen", true);
	private final BoolSetting water = bool("water", "Wasser-Schleier", true);
	private final BoolSetting pumpkin = bool("pumpkin", "Kürbis-Sicht", true);

	public RemovalsModule() {
		super("removals", "Removals", Category.VISUAL, "Entfernt störende Bildschirm-Effekte.");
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
