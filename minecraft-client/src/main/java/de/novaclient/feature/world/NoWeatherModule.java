package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;

/** The weather mixin does the work. */
public final class NoWeatherModule extends Module {
	public NoWeatherModule() {
		super("no_weather", "NoWeather", Category.WORLD, "Kein Regen und kein Gewitter (nur für dich).");
	}
}
