package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;

/** Two mixins of the trident ask this module. */
public final class TridentBoostModule extends Module {
	private final BoolSetting dry = bool("dry", "Auch ohne Wasser und Regen", true);
	private final NumberSetting strength = number("strength", "Stärke (%)", 150, 50, 400, 10);

	public TridentBoostModule() {
		super("trident_boost", "Trident Boost", Category.MOVEMENT, "Dreizack mit Sog schleudert dich weiter, auch ohne Wasser.");
	}

	public boolean worksDry() {
		return isEnabled() && dry.on();
	}

	public double strength() {
		return isEnabled() ? strength.get() / 100 : 1;
	}
}
