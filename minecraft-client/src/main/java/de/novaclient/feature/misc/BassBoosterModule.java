package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;

public final class BassBoosterModule extends Module {
	private final NumberSetting strength = number("strength", "Stärke (%)", 50, 5, 100, 5);

	public BassBoosterModule() {
		super("bass_booster", "Bass Booster", Category.MISC, "Mehr Bass für alle Geräusche und die Musik.");
	}

	/** Amplification of low tones, at most what OpenAL allows. */
	public float gain() {
		return 1 + 6.9F * strength.asFloat() / 100;
	}
}
