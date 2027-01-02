package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;

/** The weather mixin does the work. */
public final class NoWeatherModule extends Module {
	private final BoolSetting rain = bool("rain", "Regen und Schnee", true);
	private final BoolSetting thunder = bool("thunder", "Gewitter (dunkler Himmel)", true);

	public NoWeatherModule() {
		super("no_weather", "NoWeather", Category.WORLD, "Kein Regen und kein Gewitter (nur für dich).");
	}

	public boolean rain() {
		return isEnabled() && rain.on();
	}

	public boolean thunder() {
		return isEnabled() && thunder.on();
	}
}
