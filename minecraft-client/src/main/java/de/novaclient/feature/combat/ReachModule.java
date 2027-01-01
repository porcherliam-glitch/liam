package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;

/** The mixin of the player adds the distance. */
public final class ReachModule extends Module {
	private final NumberSetting attack = number("attack", "Angriff weiter um", 0.5, 0, 3, 0.1);
	private final NumberSetting blocks = number("blocks", "Blöcke weiter um", 0.5, 0, 3, 0.1);

	public ReachModule() {
		super("reach", "Reach", Category.COMBAT, "Du triffst Gegner und Blöcke aus größerer Entfernung.");
	}

	public double attack() {
		return isEnabled() ? attack.get() : 0;
	}

	public double blocks() {
		return isEnabled() ? blocks.get() : 0;
	}
}
